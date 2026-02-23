package ape.chamber.memory;

import ape.chamber.util.JsonUtil;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.LongField;
import org.apache.lucene.document.LongPoint;
import org.apache.lucene.document.StringField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.StoredFields;
import org.apache.lucene.index.Term;
import org.apache.lucene.queryparser.classic.ParseException;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.BooleanClause;
import org.apache.lucene.search.BooleanQuery;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.MatchAllDocsQuery;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.Sort;
import org.apache.lucene.search.SortField;
import org.apache.lucene.search.SortedNumericSortField;
import org.apache.lucene.search.TermQuery;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class LuceneMemoryStore implements MemoryStore, AutoCloseable {

    private static final Logger logger = LoggerFactory.getLogger(LuceneMemoryStore.class);

    private final Directory directory;
    private final IndexWriter indexWriter;
    private final StandardAnalyzer analyzer;
    private final Path factsLogPath;

    public LuceneMemoryStore(Path indexDir, Path factsLogPath) throws IOException {
        this.factsLogPath = factsLogPath;
        this.analyzer = new StandardAnalyzer();
        Files.createDirectories(indexDir);
        Files.createDirectories(factsLogPath.getParent());
        this.directory = FSDirectory.open(indexDir);
        IndexWriterConfig config = new IndexWriterConfig(analyzer);
        this.indexWriter = new IndexWriter(directory, config);
        logger.info("Opened Lucene index at {}", indexDir);
    }

    @Override
    public String store(Fact fact) throws IOException {
        Document doc = factToDocument(fact);
        indexWriter.addDocument(doc);
        indexWriter.commit();

        String jsonLine = JsonUtil.toJson(fact).replace("\n", " ").replace("\r", "") + "\n";
        Files.writeString(factsLogPath, jsonLine, StandardOpenOption.CREATE, StandardOpenOption.APPEND);

        logger.debug("Stored fact id={} content-length={}", fact.getId(), fact.getContent().length());
        return fact.getId();
    }

    @Override
    public List<FactResult> search(FactQuery query) throws IOException {
        try (DirectoryReader reader = DirectoryReader.open(indexWriter)) {
            IndexSearcher searcher = new IndexSearcher(reader);

            BooleanQuery.Builder builder = new BooleanQuery.Builder();

            if (query.queryText() != null && !query.queryText().isBlank()) {
                QueryParser parser = new QueryParser("content", analyzer);
                try {
                    Query textQuery = parser.parse(query.queryText());
                    builder.add(textQuery, BooleanClause.Occur.MUST);
                } catch (ParseException e) {
                    logger.warn("Failed to parse query text '{}', falling back to term query", query.queryText());
                    builder.add(new TermQuery(new Term("content", query.queryText())),
                            BooleanClause.Occur.MUST);
                }
            }

            if (query.tags() != null && !query.tags().isEmpty()) {
                for (String tag : query.tags()) {
                    builder.add(new TermQuery(new Term("tag", tag)), BooleanClause.Occur.MUST);
                }
            }

            if (query.shareableOnly()) {
                builder.add(new TermQuery(new Term("shareable", "true")), BooleanClause.Occur.FILTER);
            }

            BooleanQuery booleanQuery = builder.build();
            Query finalQuery = booleanQuery.clauses().isEmpty()
                    ? new MatchAllDocsQuery()
                    : booleanQuery;

            TopDocs topDocs = searcher.search(finalQuery, query.maxResults());
            StoredFields storedFields = reader.storedFields();

            List<FactResult> results = new ArrayList<>();
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document doc = storedFields.document(scoreDoc.doc);
                Fact fact = documentToFact(doc);
                results.add(new FactResult(fact, scoreDoc.score));
            }

            logger.debug("Search query='{}' returned {} results", query.queryText(), results.size());
            return results;
        }
    }

    @Override
    public Optional<Fact> get(String factId) throws IOException {
        try (DirectoryReader reader = DirectoryReader.open(indexWriter)) {
            IndexSearcher searcher = new IndexSearcher(reader);
            TopDocs topDocs = searcher.search(new TermQuery(new Term("id", factId)), 1);
            if (topDocs.scoreDocs.length == 0) {
                return Optional.empty();
            }
            StoredFields storedFields = reader.storedFields();
            Document doc = storedFields.document(topDocs.scoreDocs[0].doc);
            return Optional.of(documentToFact(doc));
        }
    }

    @Override
    public boolean delete(String factId) throws IOException {
        long seqNo = indexWriter.deleteDocuments(new Term("id", factId));
        indexWriter.commit();
        logger.debug("Deleted fact id={} seqNo={}", factId, seqNo);
        return seqNo >= 0;
    }

    @Override
    public void markShareable(String factId, boolean shareable) throws IOException {
        Optional<Fact> existing = get(factId);
        if (existing.isEmpty()) {
            throw new IOException("Fact not found: " + factId);
        }
        Fact fact = existing.get();
        fact.setShareable(shareable);
        indexWriter.deleteDocuments(new Term("id", factId));
        indexWriter.addDocument(factToDocument(fact));
        indexWriter.commit();
        logger.debug("Marked fact id={} shareable={}", factId, shareable);
    }

    @Override
    public List<Fact> list(int offset, int limit) throws IOException {
        try (DirectoryReader reader = DirectoryReader.open(indexWriter)) {
            IndexSearcher searcher = new IndexSearcher(reader);
            Sort sort = new Sort(new SortedNumericSortField("timestamp", SortField.Type.LONG, true));
            TopDocs topDocs = searcher.search(new MatchAllDocsQuery(), offset + limit, sort);
            StoredFields storedFields = reader.storedFields();

            List<Fact> results = new ArrayList<>();
            ScoreDoc[] scoreDocs = topDocs.scoreDocs;
            for (int i = offset; i < scoreDocs.length && i < offset + limit; i++) {
                Document doc = storedFields.document(scoreDocs[i].doc);
                results.add(documentToFact(doc));
            }
            return results;
        }
    }

    @Override
    public void close() throws IOException {
        indexWriter.close();
        directory.close();
        logger.info("Closed Lucene memory store");
    }

    private Document factToDocument(Fact fact) {
        Document doc = new Document();
        doc.add(new StringField("id", fact.getId(), Field.Store.YES));
        doc.add(new TextField("content", fact.getContent(), Field.Store.YES));
        if (fact.getTags() != null) {
            for (String tag : fact.getTags()) {
                doc.add(new StringField("tag", tag, Field.Store.YES));
            }
        }
        if (fact.getSource() != null) {
            doc.add(new StringField("source", fact.getSource(), Field.Store.YES));
        }
        if (fact.getAgentId() != null) {
            doc.add(new StringField("agentId", fact.getAgentId(), Field.Store.YES));
        }
        long epochMillis = fact.getTimestamp().toEpochMilli();
        doc.add(new LongField("timestamp", epochMillis, Field.Store.YES));
        doc.add(new StringField("shareable", String.valueOf(fact.isShareable()), Field.Store.YES));
        return doc;
    }

    private Fact documentToFact(Document doc) {
        String id = doc.get("id");
        String agentId = doc.get("agentId");
        String content = doc.get("content");
        String source = doc.get("source");
        String shareableStr = doc.get("shareable");
        long epochMillis = doc.getField("timestamp").numericValue().longValue();
        Instant timestamp = Instant.ofEpochMilli(epochMillis);
        boolean shareable = "true".equals(shareableStr);

        String[] tagValues = doc.getValues("tag");
        List<String> tags = tagValues != null ? Arrays.asList(tagValues) : List.of();

        return new Fact(id, agentId, content, tags, source, timestamp, shareable);
    }
}

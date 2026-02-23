package ape.chamber.memory;

import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.StoredFields;
import org.apache.lucene.index.Term;
import org.apache.lucene.queryparser.classic.ParseException;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.BooleanClause;
import org.apache.lucene.search.BooleanQuery;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.TermQuery;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public class SharedMemoryBridge {

    private static final Logger logger = LoggerFactory.getLogger(SharedMemoryBridge.class);

    private final Path memoryBaseDir;

    public SharedMemoryBridge(Path memoryBaseDir) {
        this.memoryBaseDir = memoryBaseDir;
    }

    public List<FactResult> searchAcrossAgents(String queryText, int maxResults,
                                                String... excludeAgentIds) throws IOException {
        Set<String> excluded = Set.of(excludeAgentIds);
        List<FactResult> allResults = new ArrayList<>();
        StandardAnalyzer analyzer = new StandardAnalyzer();

        if (!Files.isDirectory(memoryBaseDir)) {
            logger.debug("Memory base directory does not exist: {}", memoryBaseDir);
            return allResults;
        }

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(memoryBaseDir)) {
            for (Path agentDir : stream) {
                if (!Files.isDirectory(agentDir)) {
                    continue;
                }
                String agentId = agentDir.getFileName().toString();
                if (excluded.contains(agentId)) {
                    continue;
                }

                Path indexDir = agentDir.resolve("index");
                if (!Files.isDirectory(indexDir)) {
                    continue;
                }

                try {
                    Directory directory = FSDirectory.open(indexDir);
                    if (!DirectoryReader.indexExists(directory)) {
                        directory.close();
                        continue;
                    }

                    try (DirectoryReader reader = DirectoryReader.open(directory)) {
                        IndexSearcher searcher = new IndexSearcher(reader);

                        BooleanQuery.Builder builder = new BooleanQuery.Builder();
                        builder.add(new TermQuery(new Term("shareable", "true")),
                                BooleanClause.Occur.FILTER);

                        if (queryText != null && !queryText.isBlank()) {
                            QueryParser parser = new QueryParser("content", analyzer);
                            try {
                                Query textQuery = parser.parse(queryText);
                                builder.add(textQuery, BooleanClause.Occur.MUST);
                            } catch (ParseException e) {
                                logger.warn("Failed to parse query '{}' for agent {}", queryText, agentId);
                                builder.add(new TermQuery(new Term("content", queryText)),
                                        BooleanClause.Occur.MUST);
                            }
                        }

                        TopDocs topDocs = searcher.search(builder.build(), maxResults);
                        StoredFields storedFields = reader.storedFields();

                        for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                            Document doc = storedFields.document(scoreDoc.doc);
                            Fact fact = documentToFact(doc);
                            allResults.add(new FactResult(fact, scoreDoc.score));
                        }

                        logger.debug("Agent {} contributed {} shareable results", agentId, topDocs.scoreDocs.length);
                    }
                    directory.close();
                } catch (IOException e) {
                    logger.warn("Failed to search agent {} index at {}: {}", agentId, indexDir, e.getMessage());
                }
            }
        }

        allResults.sort(Comparator.comparingDouble(FactResult::score).reversed());

        if (allResults.size() > maxResults) {
            allResults = new ArrayList<>(allResults.subList(0, maxResults));
        }

        logger.debug("Cross-agent search for '{}' returned {} results", queryText, allResults.size());
        return allResults;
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

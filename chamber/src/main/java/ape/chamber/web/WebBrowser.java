package ape.chamber.web;

import io.github.furstenheim.CopyDown;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class WebBrowser {

    private static final Logger logger = LoggerFactory.getLogger(WebBrowser.class);

    private static final String USER_AGENT =
            "Mozilla/5.0 (compatible; ChamberBot/1.0; +https://github.com/ape/chamber)";

    private static final int TIMEOUT_MS = 15_000;

    private final CopyDown copyDown = new CopyDown();

    public String browse(String url) throws IOException {
        logger.debug("Fetching URL: {}", url);
        Document doc = Jsoup.connect(url)
                .userAgent(USER_AGENT)
                .timeout(TIMEOUT_MS)
                .get();
        String html = doc.body().html();
        String markdown = copyDown.convert(html);
        logger.debug("Converted {} chars of HTML to {} chars of Markdown", html.length(), markdown.length());
        return markdown;
    }

    public String browse(String url, int maxLength) throws IOException {
        String markdown = browse(url);
        if (markdown.length() > maxLength) {
            logger.debug("Truncating markdown from {} to {} chars", markdown.length(), maxLength);
            return markdown.substring(0, maxLength);
        }
        return markdown;
    }
}

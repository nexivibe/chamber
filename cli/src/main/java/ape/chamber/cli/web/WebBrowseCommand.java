package ape.chamber.cli.web;

import ape.chamber.web.WebBrowser;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

@Command(name = "browse", description = "Browse a URL and print as markdown", mixinStandardHelpOptions = true)
public class WebBrowseCommand implements Runnable {

    @ParentCommand
    private WebCommand parent;

    @Parameters(index = "0", description = "URL to browse")
    private String url;

    @Override
    public void run() {
        try {
            WebBrowser browser = new WebBrowser();
            String markdown = browser.browse(url);
            System.out.println(markdown);
        } catch (Exception e) {
            System.err.println("Error browsing URL: " + e.getMessage());
        }
    }
}

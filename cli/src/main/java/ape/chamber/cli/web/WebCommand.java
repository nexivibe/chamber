package ape.chamber.cli.web;

import ape.chamber.cli.ChamberCli;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.ParentCommand;

@Command(name = "web", description = "Web search and browsing operations",
         mixinStandardHelpOptions = true,
         subcommands = {WebSearchCommand.class, WebBrowseCommand.class, WebCacheCommand.class})
public class WebCommand implements Runnable {

    @ParentCommand
    ChamberCli parent;

    @Override
    public void run() {
        new CommandLine(this).usage(System.out);
    }
}

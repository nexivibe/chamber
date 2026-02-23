package ape.chamber.cli.mcp;

import ape.chamber.cli.ChamberCli;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.ParentCommand;

@Command(name = "mcp", description = "MCP tool operations",
         mixinStandardHelpOptions = true,
         subcommands = {McpListToolsCommand.class, McpCallCommand.class})
public class McpCommand implements Runnable {

    @ParentCommand
    ChamberCli parent;

    @Override
    public void run() {
        new CommandLine(this).usage(System.out);
    }
}

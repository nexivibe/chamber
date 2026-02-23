package ape.chamber.cli;

import ape.chamber.cli.agent.AgentCommand;
import ape.chamber.cli.conversation.ConversationCommand;
import ape.chamber.cli.mcp.McpCommand;
import ape.chamber.cli.memory.MemoryCommand;
import ape.chamber.cli.vault.VaultCommand;
import ape.chamber.cli.web.WebCommand;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "chamber", mixinStandardHelpOptions = true, version = "chamber 0.1.0",
         description = "Agentic orchestration framework",
         subcommands = {InitCommand.class, AgentCommand.class, VaultCommand.class,
                        MemoryCommand.class, ConversationCommand.class, McpCommand.class, WebCommand.class})
public class ChamberCli implements Runnable {

    @Option(names = {"--home"}, description = "Chamber home directory")
    public String chamberHome;

    @Option(names = {"--output", "-o"}, description = "Output format")
    public String outputFormat = "table";

    public static void main(String[] args) {
        int exitCode = new CommandLine(new ChamberCli()).execute(args);
        System.exit(exitCode);
    }

    @Override
    public void run() {
        new CommandLine(this).usage(System.out);
    }
}

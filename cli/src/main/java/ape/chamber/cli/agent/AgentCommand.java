package ape.chamber.cli.agent;

import ape.chamber.cli.ChamberCli;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.ParentCommand;

@Command(name = "agent", description = "Manage agents",
         mixinStandardHelpOptions = true,
         subcommands = {AgentListCommand.class, AgentShowCommand.class, AgentCreateCommand.class,
                        AgentEditCommand.class, AgentDeleteCommand.class, AgentRunCommand.class,
                        AgentStatusCommand.class})
public class AgentCommand implements Runnable {

    @ParentCommand
    ChamberCli parent;

    @Override
    public void run() {
        new CommandLine(this).usage(System.out);
    }
}

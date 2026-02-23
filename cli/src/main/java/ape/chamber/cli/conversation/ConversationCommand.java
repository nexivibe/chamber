package ape.chamber.cli.conversation;

import ape.chamber.cli.ChamberCli;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.ParentCommand;

@Command(name = "conversation", description = "Conversation polling utilities",
         mixinStandardHelpOptions = true,
         subcommands = {ConvoPollCommand.class, ConvoHashCommand.class})
public class ConversationCommand implements Runnable {

    @ParentCommand
    ChamberCli parent;

    @Override
    public void run() {
        new CommandLine(this).usage(System.out);
    }
}

package ape.chamber.cli.memory;

import ape.chamber.cli.ChamberCli;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.ParentCommand;

@Command(name = "memory", description = "Manage agent memory",
         mixinStandardHelpOptions = true,
         subcommands = {MemoryListCommand.class, MemorySearchCommand.class, MemoryAddCommand.class,
                        MemoryDeleteCommand.class, MemoryShareCommand.class})
public class MemoryCommand implements Runnable {

    @ParentCommand
    ChamberCli parent;

    @Override
    public void run() {
        new CommandLine(this).usage(System.out);
    }
}

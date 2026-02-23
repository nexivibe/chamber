package ape.chamber.cli.vault;

import ape.chamber.cli.ChamberCli;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.ParentCommand;

@Command(name = "vault", description = "Manage API key vault",
         mixinStandardHelpOptions = true,
         subcommands = {VaultListCommand.class, VaultShowCommand.class,
                        VaultSetCommand.class, VaultRemoveCommand.class})
public class VaultCommand implements Runnable {

    @ParentCommand
    ChamberCli parent;

    @Override
    public void run() {
        new CommandLine(this).usage(System.out);
    }
}

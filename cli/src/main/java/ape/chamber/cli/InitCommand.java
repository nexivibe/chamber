package ape.chamber.cli;

import ape.chamber.config.ChamberHome;
import picocli.CommandLine.Command;
import picocli.CommandLine.ParentCommand;

import java.nio.file.Files;
import java.nio.file.Path;

@Command(name = "init", description = "Initialize Chamber home directory", mixinStandardHelpOptions = true)
public class InitCommand implements Runnable {

    @ParentCommand
    private ChamberCli parent;

    @Override
    public void run() {
        try {
            ChamberHome home = new ChamberHome(parent.chamberHome);
            home.init();

            Path vaultFile = home.vaultFile();
            if (!Files.exists(vaultFile)) {
                Files.createDirectories(vaultFile.getParent());
                Files.writeString(vaultFile, "{}");
            }

            System.out.println("Chamber initialized at " + home.root());
            System.out.println("  agents/   - agent configuration files");
            System.out.println("  memory/   - agent memory stores");
            System.out.println("  cache/web - web search cache");
            System.out.println("  logs/     - log files");
            System.out.println("  vault.json - API key vault");
        } catch (Exception e) {
            System.err.println("Error initializing Chamber: " + e.getMessage());
        }
    }
}

package ape.chamber.cli.vault;

import ape.chamber.cli.util.OutputFormatter;
import ape.chamber.config.ChamberHome;
import ape.chamber.config.KeyVault;
import ape.chamber.config.KeyVaultLoader;
import picocli.CommandLine.Command;
import picocli.CommandLine.ParentCommand;

import java.util.ArrayList;
import java.util.List;

@Command(name = "list", description = "List all key aliases and their key counts", mixinStandardHelpOptions = true)
public class VaultListCommand implements Runnable {

    @ParentCommand
    private VaultCommand parent;

    @Override
    public void run() {
        try {
            ChamberHome home = new ChamberHome(parent.parent.chamberHome);
            KeyVaultLoader loader = new KeyVaultLoader(home);
            KeyVault vault = loader.load();

            if (vault.aliases().isEmpty()) {
                System.out.println("No keys configured. Use 'chamber vault set <alias> <key>' to add one.");
                return;
            }

            List<String[]> rows = new ArrayList<>();
            for (String alias : vault.aliases()) {
                rows.add(new String[]{alias, String.valueOf(vault.keyCount(alias))});
            }

            OutputFormatter.printTable(rows, "ALIAS", "KEYS");
        } catch (Exception e) {
            System.err.println("Error listing vault: " + e.getMessage());
        }
    }
}

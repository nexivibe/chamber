package ape.chamber.cli.vault;

import ape.chamber.config.ChamberHome;
import ape.chamber.config.KeyVault;
import ape.chamber.config.KeyVaultLoader;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

import java.util.List;
import java.util.Map;

@Command(name = "show", description = "Show masked keys for a specific alias", mixinStandardHelpOptions = true)
public class VaultShowCommand implements Runnable {

    @ParentCommand
    private VaultCommand parent;

    @Parameters(index = "0", description = "Key alias to show")
    private String alias;

    @Override
    public void run() {
        try {
            ChamberHome home = new ChamberHome(parent.parent.chamberHome);
            KeyVaultLoader loader = new KeyVaultLoader(home);
            KeyVault vault = loader.load();

            Map<String, List<String>> keys = vault.getKeys();
            List<String> aliasKeys = keys.get(alias);

            if (aliasKeys == null || aliasKeys.isEmpty()) {
                System.err.println("No keys found for alias: " + alias);
                return;
            }

            System.out.println("Alias: " + alias);
            System.out.println("Keys (" + aliasKeys.size() + "):");
            for (int i = 0; i < aliasKeys.size(); i++) {
                String key = aliasKeys.get(i);
                String masked = mask(key);
                System.out.println("  [" + i + "] " + masked);
            }
        } catch (Exception e) {
            System.err.println("Error showing vault alias: " + e.getMessage());
        }
    }

    private static String mask(String key) {
        if (key.length() <= 8) {
            return "***";
        }
        return key.substring(0, 8) + "...";
    }
}

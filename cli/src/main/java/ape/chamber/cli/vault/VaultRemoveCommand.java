package ape.chamber.cli.vault;

import ape.chamber.config.ChamberHome;
import ape.chamber.config.KeyVault;
import ape.chamber.config.KeyVaultLoader;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

@Command(name = "remove", description = "Remove a key or entire alias from the vault", mixinStandardHelpOptions = true)
public class VaultRemoveCommand implements Runnable {

    @ParentCommand
    private VaultCommand parent;

    @Parameters(index = "0", description = "Key alias to remove")
    private String alias;

    @Option(names = "--key", description = "Specific key to remove (removes entire alias if not specified)")
    private String key;

    @Override
    public void run() {
        try {
            ChamberHome home = new ChamberHome(parent.parent.chamberHome);
            KeyVaultLoader loader = new KeyVaultLoader(home);
            KeyVault vault = loader.load();

            if (key != null) {
                boolean removed = vault.removeKey(alias, key);
                if (removed) {
                    loader.save(vault);
                    System.out.println("Key removed from alias '" + alias + "'");
                } else {
                    System.err.println("Key not found under alias '" + alias + "'");
                }
            } else {
                boolean removed = vault.removeAlias(alias);
                if (removed) {
                    loader.save(vault);
                    System.out.println("Alias '" + alias + "' removed");
                } else {
                    System.err.println("Alias '" + alias + "' not found");
                }
            }
        } catch (Exception e) {
            System.err.println("Error removing from vault: " + e.getMessage());
        }
    }
}

package ape.chamber.cli.vault;

import ape.chamber.config.ChamberHome;
import ape.chamber.config.KeyVault;
import ape.chamber.config.KeyVaultLoader;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

@Command(name = "set", description = "Add a key to the vault", mixinStandardHelpOptions = true)
public class VaultSetCommand implements Runnable {

    @ParentCommand
    private VaultCommand parent;

    @Parameters(index = "0", description = "Key alias (e.g. openai, anthropic, brave)")
    private String alias;

    @Parameters(index = "1", description = "API key value")
    private String key;

    @Override
    public void run() {
        try {
            ChamberHome home = new ChamberHome(parent.parent.chamberHome);
            KeyVaultLoader loader = new KeyVaultLoader(home);
            KeyVault vault = loader.load();

            vault.addKey(alias, key);
            loader.save(vault);

            System.out.println("Key added to alias '" + alias + "' (total keys: " + vault.keyCount(alias) + ")");
        } catch (Exception e) {
            System.err.println("Error setting vault key: " + e.getMessage());
        }
    }
}

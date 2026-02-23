package ape.chamber.config;

import ape.chamber.util.FileUtil;
import ape.chamber.util.JsonUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class KeyVaultLoader {

    private final Path vaultFile;

    public KeyVaultLoader(ChamberHome home) {
        this.vaultFile = home.vaultFile();
    }

    public KeyVault load() throws IOException {
        if (!Files.exists(vaultFile)) {
            return new KeyVault();
        }
        return JsonUtil.fromJson(vaultFile, KeyVault.class);
    }

    public void save(KeyVault vault) throws IOException {
        JsonUtil.writeToFile(vaultFile, vault);
        FileUtil.setOwnerOnly(vaultFile);
    }
}

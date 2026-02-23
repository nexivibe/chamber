package ape.chamber.config;

import ape.chamber.util.FileUtil;

import java.io.IOException;
import java.nio.file.Path;

public class ChamberHome {

    private final Path root;

    public ChamberHome(String overridePath) {
        if (overridePath != null && !overridePath.isBlank()) {
            this.root = Path.of(overridePath);
        } else {
            String env = System.getenv("CHAMBER_HOME");
            if (env != null && !env.isBlank()) {
                this.root = Path.of(env);
            } else {
                this.root = Path.of(System.getProperty("user.home"), ".chamber");
            }
        }
    }

    public ChamberHome() {
        this(null);
    }

    public Path root() { return root; }
    public Path vaultFile() { return root.resolve("vault.json"); }
    public Path agentsDir() { return root.resolve("agents"); }
    public Path agentFile(String agentId) { return agentsDir().resolve(agentId + ".json"); }
    public Path memoryDir() { return root.resolve("memory"); }
    public Path agentMemoryDir(String agentId) { return memoryDir().resolve(agentId); }
    public Path agentIndexDir(String agentId) { return agentMemoryDir(agentId).resolve("index"); }
    public Path agentFactsLog(String agentId) { return agentMemoryDir(agentId).resolve("facts.jsonl"); }
    public Path sharedIndexDir() { return memoryDir().resolve("shared").resolve("index"); }
    public Path webCacheDir() { return root.resolve("cache").resolve("web"); }
    public Path logsDir() { return root.resolve("logs"); }

    public void init() throws IOException {
        FileUtil.ensureDirectory(root);
        FileUtil.ensureDirectory(agentsDir());
        FileUtil.ensureDirectory(memoryDir());
        FileUtil.ensureDirectory(webCacheDir());
        FileUtil.ensureDirectory(logsDir());
    }
}

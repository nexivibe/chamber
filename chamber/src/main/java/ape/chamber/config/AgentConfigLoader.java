package ape.chamber.config;

import ape.chamber.util.JsonUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public class AgentConfigLoader {

    private final Path agentsDir;

    public AgentConfigLoader(ChamberHome home) {
        this.agentsDir = home.agentsDir();
    }

    public List<AgentConfig> loadAll() throws IOException {
        if (!Files.exists(agentsDir)) {
            return List.of();
        }
        List<AgentConfig> configs = new ArrayList<>();
        try (Stream<Path> files = Files.list(agentsDir)) {
            files.filter(p -> p.toString().endsWith(".json"))
                    .sorted()
                    .forEach(p -> {
                        try {
                            configs.add(JsonUtil.fromJson(p, AgentConfig.class));
                        } catch (IOException e) {
                            throw new RuntimeException("Failed to load agent config: " + p, e);
                        }
                    });
        }
        return configs;
    }

    public Optional<AgentConfig> load(String agentId) throws IOException {
        Path file = agentsDir.resolve(agentId + ".json");
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        return Optional.of(JsonUtil.fromJson(file, AgentConfig.class));
    }

    public void save(AgentConfig config) throws IOException {
        Files.createDirectories(agentsDir);
        Path file = agentsDir.resolve(config.getId() + ".json");
        JsonUtil.writeToFile(file, config);
    }

    public boolean delete(String agentId) throws IOException {
        Path file = agentsDir.resolve(agentId + ".json");
        return Files.deleteIfExists(file);
    }
}

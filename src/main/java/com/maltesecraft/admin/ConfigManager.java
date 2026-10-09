package com.maltesecraft.admin;

import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.maltesecraft.admin.server.ServerConfig;

public class ConfigManager {

    private final Path dataDirectory;
    private ConfigurationNode config;

    public ConfigManager(Path dataDirectory) {
        this.dataDirectory = dataDirectory;
    }

    public void load() {
        try {
            Files.createDirectories(dataDirectory);

            Path configFile = dataDirectory.resolve("config.yml");

            if (!Files.exists(configFile)) {
                try (var input = ConfigManager.class.getClassLoader()
                        .getResourceAsStream("config.yml")) {

                    if (input != null) {
                        Files.copy(input, configFile);
                    }
                }
            }

            YamlConfigurationLoader loader = YamlConfigurationLoader.builder()
                    .path(configFile)
                    .build();

            config = loader.load();

        } catch (IOException exception) {
            throw new RuntimeException("Could not load config.yml", exception);
        }
    }

    public String getMessage(String key) {
        return config.node("messages", key).getString(key);
    }

    public String getPermission(String key) {
        return config.node("permissions", key).getString(key);
    }

    public boolean isCrateKeyEnabled() {
        return config.node("crate-keys", "enabled").getBoolean(false);
    }
    public List<ServerConfig> getServers() {
        List<ServerConfig> servers = new ArrayList<>();

        ConfigurationNode serversNode = config.node("servers");

        for (var entry : serversNode.childrenMap().entrySet()) {
            String name = String.valueOf(entry.getKey());
            ConfigurationNode serverNode = entry.getValue();

            String address = serverNode.node("address").getString("");
            boolean enabled = serverNode.node("enabled").getBoolean(true);

            servers.add(new ServerConfig(name, address, enabled));
        }

        return servers;
    }

    public boolean isDiscordEnabled() {
        return config.node("discord", "enabled").getBoolean(false);
    }

    public String getDiscordWebhookUrl() {
        return config.node("discord", "webhook-url").getString("");
    }
}
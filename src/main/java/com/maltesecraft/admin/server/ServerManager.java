package com.maltesecraft.admin.server;

import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ServerManager {

    private final ProxyServer proxy;

    public ServerManager(ProxyServer proxy) {
        this.proxy = proxy;
    }

    public List<RegisteredServer> getConfiguredServers(
            List<ServerConfig> configuredServers
    ) {
        List<RegisteredServer> servers = new ArrayList<>();

        for (ServerConfig configured : configuredServers) {
            if (!configured.isEnabled()) {
                continue;
            }

            proxy.getServer(configured.getName()).ifPresent(servers::add);
        }

        return servers;
    }

    public CompletableFuture<Boolean> isOnline(RegisteredServer server) {
        return server.ping()
                .thenApply(ping -> true)
                .exceptionally(exception -> false);
    }
}
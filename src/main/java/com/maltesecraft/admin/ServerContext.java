package com.maltesecraft.admin;

import com.velocitypowered.api.proxy.Player;

public final class ServerContext {

    private ServerContext() {
    }

    public static String getServerName(Player player) {
        return player.getCurrentServer()
                .map(serverConnection -> serverConnection.getServerInfo().getName())
                .orElse("Proxy");
    }
}

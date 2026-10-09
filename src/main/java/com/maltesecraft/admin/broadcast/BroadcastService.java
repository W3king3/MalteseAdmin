package com.maltesecraft.admin.broadcast;

import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Collection;

public class BroadcastService {

    private static final MinecraftChannelIdentifier CHANNEL =
            MinecraftChannelIdentifier.create("malteseadmin", "main");

    private final ProxyServer proxy;

    public BroadcastService(ProxyServer proxy) {
        this.proxy = proxy;
    }

    public void broadcastGlobal(String message) {
        for (RegisteredServer server : proxy.getAllServers()) {
            send(server, message);
        }
    }

    public void broadcastToServers(
            Collection<RegisteredServer> servers,
            String message
    ) {
        for (RegisteredServer server : servers) {
            send(server, message);
        }
    }

    private void send(RegisteredServer server, String message) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(bytes);

            output.writeUTF("BROADCAST");
            output.writeUTF(message);

            server.sendPluginMessage(
                    CHANNEL,
                    bytes.toByteArray()
            );

        } catch (IOException exception) {
            proxy.getConsoleCommandSource().sendMessage(
                    net.kyori.adventure.text.Component.text(
                            "MalteseAdmin broadcast failed for "
                                    + server.getServerInfo().getName()
                    )
            );
        }
    }
}
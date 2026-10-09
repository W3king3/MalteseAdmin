package com.maltesecraft.admin;

import com.maltesecraft.admin.data.MuteService;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;

import java.time.Instant;
import java.util.Arrays;

public class MuteCommand implements SimpleCommand {

    private final ConfigManager config;
    private final ProxyServer proxy;
    private final MuteService muteService;

    public MuteCommand(
            ConfigManager config,
            ProxyServer proxy,
            MuteService muteService
    ) {
        this.config = config;
        this.proxy = proxy;
        this.muteService = muteService;
    }

    @Override
    public void execute(Invocation invocation) {
        if (!(invocation.source() instanceof Player staff)) {
            invocation.source().sendPlainMessage(
                    config.getMessage("player-only")
            );
            return;
        }

        if (!staff.hasPermission(config.getPermission("admin"))) {
            staff.sendPlainMessage(config.getMessage("no-permission"));
            return;
        }

        String[] args = invocation.arguments();

        if (args.length < 2) {
            staff.sendPlainMessage("Usage: /mute <player> <reason>");
            return;
        }

        Player target = proxy.getPlayer(args[0]).orElse(null);

        if (target == null) {
            staff.sendPlainMessage(
                    "That player must be online for this version of /mute."
            );
            return;
        }

        String reason = String.join(
                " ",
                Arrays.copyOfRange(args, 1, args.length)
        );

        String serverName = staff.getCurrentServer()
                .map(server -> server.getServerInfo().getName())
                .orElse("Velocity");

        muteService.mute(
                target.getUniqueId().toString(),
                target.getUsername(),
                reason,
                staff.getUniqueId().toString(),
                staff.getUsername(),
                serverName,
                Instant.now(),
                null
        );

        staff.sendPlainMessage(
                "Muted " + target.getUsername() + ". Reason: " + reason
        );

        target.sendMessage(
                net.kyori.adventure.text.Component.text(
                        "You have been muted."
                                + "\nReason: " + reason
                                + "\nStaff: " + staff.getUsername()
                                + "\nServer: " + serverName
                )
        );
    }
}

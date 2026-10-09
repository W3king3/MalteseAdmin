package com.maltesecraft.admin;

import com.maltesecraft.admin.data.BanService;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;

import java.time.Instant;
import java.util.Arrays;

public class BanCommand implements SimpleCommand {

    private final ConfigManager config;
    private final ProxyServer proxy;
    private final BanService banService;

    public BanCommand(
            ConfigManager config,
            ProxyServer proxy,
            BanService banService
    ) {
        this.config = config;
        this.proxy = proxy;
        this.banService = banService;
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
            staff.sendPlainMessage("Usage: /ban <player> <reason>");
            return;
        }

        Player target = proxy.getPlayer(args[0]).orElse(null);

        if (target == null) {
            staff.sendPlainMessage(
                    "That player must be online for this version of /ban."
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

        try {
            banService.ban(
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
                    "Permanently banned " + target.getUsername()
                            + ". Reason: " + reason
            );

            target.disconnect(
                    net.kyori.adventure.text.Component.text(
                            "You are banned from this network."
                                    + "\nReason: " + reason
                                    + "\nStaff: " + staff.getUsername()
                                    + "\nServer: " + serverName
                                    + "\nDuration: Permanent"
                    )
            );

        } catch (RuntimeException exception) {
            staff.sendPlainMessage(
                    "The ban could not be saved. Check the server console."
            );
            throw exception;
        }
    }
}

package com.maltesecraft.admin;

import com.maltesecraft.admin.data.RevocationService;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;

public class UnblacklistCommand implements SimpleCommand {

    private final ConfigManager config;
    private final ProxyServer proxy;
    private final RevocationService revocationService;

    public UnblacklistCommand(
            ConfigManager config,
            ProxyServer proxy,
            RevocationService revocationService
    ) {
        this.config = config;
        this.proxy = proxy;
        this.revocationService = revocationService;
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

        if (args.length < 1) {
            staff.sendPlainMessage("Usage: /unblacklist <player>");
            return;
        }

        Player target = proxy.getPlayer(args[0]).orElse(null);

        if (target == null) {
            staff.sendPlainMessage(
                    "That player must be online for this version of /unblacklist."
            );
            return;
        }

        String serverName = staff.getCurrentServer()
                .map(server -> server.getServerInfo().getName())
                .orElse("Velocity");

        revocationService.revoke(
                target.getUniqueId().toString(),
                target.getUsername(),
                "BLACKLIST",
                staff.getUniqueId().toString(),
                staff.getUsername(),
                serverName,
                "Blacklist revoked"
        );

        staff.sendPlainMessage(
                "Unblacklisted " + target.getUsername() + "."
        );
    }
}

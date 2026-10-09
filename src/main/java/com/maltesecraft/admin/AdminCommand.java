package com.maltesecraft.admin;

import com.maltesecraft.admin.bridge.AdminBridge;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public class AdminCommand implements SimpleCommand {
    private final ConfigManager config;
    private final ProxyServer proxy;

    public AdminCommand(ConfigManager config, ProxyServer proxy) {
        this.config = config;
        this.proxy = proxy;
    }

    @Override
    public void execute(Invocation invocation) {
        if (!(invocation.source() instanceof Player player)) {
            invocation.source().sendPlainMessage(
                    config.getMessage("player-only"));
            return;
        }

        String[] args = invocation.arguments();

        if (args.length > 0 && args[0].equalsIgnoreCase("cratekey")) {
            handleCrateKey(player, args);
            return;
        }

        if (args.length > 0) {
            player.sendPlainMessage(
                    "Usage: /admin [cratekey give|keyall|help]");
            return;
        }

        var connection = player.getCurrentServer().orElse(null);
        if (connection == null) {
            player.sendPlainMessage(
                    "You are not connected to a game server.");
            return;
        }

        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(bytes);
            output.writeUTF("OPEN_ADMIN");
            output.flush();

            boolean sent = connection.sendPluginMessage(
                    AdminBridge.CHANNEL, bytes.toByteArray());

            if (!sent) {
                player.sendPlainMessage(
                        "Admin menu request failed: plugin message was not sent.");
            }
        } catch (IOException exception) {
            player.sendPlainMessage(
                    "Could not open the admin menu: "
                            + exception.getMessage());
        }
    }

    private void handleCrateKey(Player staff, String[] args) {
        String permission = config.getPermission("admin");
        if (permission == null || permission.isBlank()) {
            permission = "malteseadmin.admin";
        }

        if (!staff.hasPermission(permission)) {
            staff.sendPlainMessage(
                    config.getMessage("no-permission"));
            return;
        }

        if (args.length == 2 && args[1].equalsIgnoreCase("help")) {
            staff.sendPlainMessage("Crate-key commands:");
            staff.sendPlainMessage(
                    "/admin cratekey give <player> <key_name> [amount]");
            staff.sendPlainMessage(
                    "/admin cratekey keyall <key_name> [amount]");
            return;
        }

        if (!config.isCrateKeyEnabled()) {
            staff.sendPlainMessage(
                    "Crate-key commands are disabled in MalteseAdmin config.yml.");
            return;
        }

        if (args.length >= 2 && args[1].equalsIgnoreCase("give")) {
            if (args.length < 4 || args.length > 5) {
                staff.sendPlainMessage(
                        "Usage: /admin cratekey give <player> <key_name> [amount]");
                return;
            }

            Player target = proxy.getPlayer(args[2]).orElse(null);
            if (target == null) {
                staff.sendPlainMessage(
                        "That player is not online on the network.");
                return;
            }

            int amount = parseAmount(staff, args, 4);
            if (amount < 1) {
                return;
            }

            if (sendGrant(target, args[3], amount)) {
                staff.sendPlainMessage(
                        "Crate-key grant request sent for "
                                + target.getUsername() + ".");
            } else {
                staff.sendPlainMessage(
                        "Could not send the crate-key request.");
            }
            return;
        }

        if (args.length >= 2 && args[1].equalsIgnoreCase("keyall")) {
            if (args.length < 3 || args.length > 4) {
                staff.sendPlainMessage(
                        "Usage: /admin cratekey keyall <key_name> [amount]");
                return;
            }

            int amount = parseAmount(staff, args, 3);
            if (amount < 1) {
                return;
            }

            int sent = 0;
            for (Player target : proxy.getAllPlayers()) {
                if (sendGrant(target, args[2], amount)) {
                    sent++;
                }
            }

            staff.sendPlainMessage(
                    "Crate-key grant requests sent to " + sent
                            + " online player(s). Amount per player: "
                            + amount + ".");
            return;
        }

        staff.sendPlainMessage(
                "Use /admin cratekey help for crate-key commands.");
    }

    private int parseAmount(Player staff, String[] args, int index) {
        if (args.length <= index) {
            return 1;
        }

        try {
            int amount = Integer.parseInt(args[index]);
            if (amount < 1 || amount > 100000) {
                staff.sendPlainMessage(
                        "Amount must be between 1 and 100000.");
                return -1;
            }
            return amount;
        } catch (NumberFormatException exception) {
            staff.sendPlainMessage("Amount must be a whole number.");
            return -1;
        }
    }

    private boolean sendGrant(Player target, String key, int amount) {
        if (!key.matches("[A-Za-z0-9_.-]{1,64}")) {
            return false;
        }

        var connection = target.getCurrentServer().orElse(null);
        if (connection == null) {
            return false;
        }

        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(bytes);
            output.writeUTF("CRATE_KEY_GIVE");
            output.writeUTF(target.getUsername());
            output.writeUTF(key);
            output.writeInt(amount);
            output.flush();

            return connection.sendPluginMessage(
                    AdminBridge.CHANNEL, bytes.toByteArray());
        } catch (IOException exception) {
            return false;
        }
    }
}
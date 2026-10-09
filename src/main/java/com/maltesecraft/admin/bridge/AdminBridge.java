package com.maltesecraft.admin.bridge;

import com.maltesecraft.admin.data.BanService;
import com.maltesecraft.admin.data.BlacklistService;
import com.maltesecraft.admin.data.MuteService;
import com.maltesecraft.admin.data.RevocationService;
import com.maltesecraft.admin.broadcast.BroadcastService;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import org.slf4j.Logger;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.time.Instant;

public class AdminBridge {

    public static final MinecraftChannelIdentifier CHANNEL =
            MinecraftChannelIdentifier.create("malteseadmin", "main");

    private final Logger logger;
    private final ProxyServer proxy;
    private final BanService banService;
    private final MuteService muteService;
    private final BlacklistService blacklistService;
    private final RevocationService revocationService;
    private final BroadcastService broadcastService;

    public AdminBridge(
            Logger logger,
            ProxyServer proxy,
            BanService banService,
            MuteService muteService,
            BlacklistService blacklistService,
            RevocationService revocationService,
            BroadcastService broadcastService
    ) {
        this.logger = logger;
        this.proxy = proxy;
        this.banService = banService;
        this.muteService = muteService;
        this.blacklistService = blacklistService;
        this.revocationService = revocationService;
        this.broadcastService = broadcastService;
    }

    public void register(ProxyServer proxy) {
        proxy.getChannelRegistrar().register(CHANNEL);
        logger.info("MalteseAdmin bridge channel registered: {}", CHANNEL);
    }

    @Subscribe
    public void onPluginMessage(PluginMessageEvent event) {
        if (!CHANNEL.equals(event.getIdentifier())) {
            return;
        }

        try {
            DataInputStream input = new DataInputStream(
                    new ByteArrayInputStream(event.getData())
            );

            String messageType = input.readUTF();
            boolean backendOp = input.readBoolean();
            logger.info("MalteseAdmin received message: {}", messageType);

            if (!"ACTION".equals(messageType)) {
                handleNonActionMessage(messageType, input, event, backendOp);
                return;
            }

            String action = input.readUTF();
            String targetUuid = input.readUTF();
            String targetName = input.readUTF();
            String reason = input.readUTF();
            String duration = input.readUTF();

            Player staff = null;

            if (event.getSource() instanceof Player player) {
                staff = player;
            } else if (event.getSource() instanceof ServerConnection connection) {
                staff = connection.getPlayer();
            }

            if (staff == null) {
                logger.warn("Rejected GUI action without a valid staff player.");
                event.setResult(
                        PluginMessageEvent.ForwardResult.handled()
                );
                return;
            }

            if (!(staff.hasPermission("malteseadmin.admin") || (event.getSource() instanceof ServerConnection && backendOp))) {
                logger.warn(
                        "Rejected GUI action from {} without permission.",
                        staff.getUsername()
                );
                staff.sendPlainMessage("You do not have permission to perform this action.");
                event.setResult(
                        PluginMessageEvent.ForwardResult.handled()
                );
                return;
            }

            boolean revocationAction =
                    action.equalsIgnoreCase("UNBAN")
                            || action.equalsIgnoreCase("UNMUTE")
                            || action.equalsIgnoreCase("UNBLACKLIST");

            Player target = null;

            if (!revocationAction) {
                try {
                    target = proxy.getPlayer(
                            java.util.UUID.fromString(targetUuid)
                    ).orElse(null);
                } catch (IllegalArgumentException exception) {
                    staff.sendPlainMessage(
                            "Invalid target UUID. Please reopen the admin menu and try again."
                    );
                    event.setResult(
                            PluginMessageEvent.ForwardResult.handled()
                    );
                    return;
                }
            }

            if (target == null && !revocationAction) {
                staff.sendPlainMessage(
                        "Target player is no longer online."
                );
                event.setResult(
                        PluginMessageEvent.ForwardResult.handled()
                );
                return;
            }

            String serverName = staff.getCurrentServer()
                    .map(server -> server.getServerInfo().getName())
                    .orElse("Velocity");

            switch (action.toUpperCase()) {

                case "BAN": {
                    Instant startTime = Instant.now();
                    Instant endTime = calculateEndTime(duration, startTime);

                    banService.ban(
                            target.getUniqueId().toString(),
                            target.getUsername(),
                            reason,
                            staff.getUniqueId().toString(),
                            staff.getUsername(),
                            serverName,
                            startTime,
                            endTime
                    );

                    staff.sendPlainMessage(
                            "Banned " + target.getUsername()
                                    + " for " + formatDuration(duration)
                                    + ". Reason: " + reason
                    );

                    target.disconnect(
                            net.kyori.adventure.text.Component.text(
                                    "You are banned from this network."
                                            + "\nReason: " + reason
                                            + "\nStaff: " + staff.getUsername()
                                            + "\nServer: " + serverName
                                            + "\nDuration: " + formatDuration(duration)
                            )
                    );
                    break;
                }

                case "MUTE": {
                    Instant startTime = Instant.now();
                    Instant endTime = calculateEndTime(duration, startTime);

                    muteService.mute(
                            target.getUniqueId().toString(),
                            target.getUsername(),
                            reason,
                            staff.getUniqueId().toString(),
                            staff.getUsername(),
                            serverName,
                            startTime,
                            endTime
                    );

                    staff.sendPlainMessage(
                            "Muted " + target.getUsername()
                                    + " for " + formatDuration(duration)
                                    + ". Reason: " + reason
                    );

                    target.sendMessage(
                            net.kyori.adventure.text.Component.text(
                                    "You have been muted."
                                            + "\nReason: " + reason
                                            + "\nStaff: " + staff.getUsername()
                                            + "\nServer: " + serverName
                                            + "\nDuration: " + formatDuration(duration)
                            )
                    );
                    break;
                }

                case "BLACKLIST": {
                    Instant startTime = Instant.now();
                    Instant endTime = calculateEndTime(duration, startTime);

                    blacklistService.blacklist(
                            target.getUniqueId().toString(),
                            target.getUsername(),
                            reason,
                            staff.getUniqueId().toString(),
                            staff.getUsername(),
                            serverName,
                            startTime,
                            endTime
                    );

                    staff.sendPlainMessage(
                            "Blacklisted " + target.getUsername()
                                    + " for " + formatDuration(duration)
                                    + ". Reason: " + reason
                    );

                    target.disconnect(
                            net.kyori.adventure.text.Component.text(
                                    "You are blacklisted from this network."
                                            + "\nReason: " + reason
                                            + "\nStaff: " + staff.getUsername()
                                            + "\nServer: " + serverName
                                            + "\nDuration: " + formatDuration(duration)
                            )
                    );
                    break;
                }

                case "UNBAN":
                    revocationService.revokeByName(
                            targetName,
                            "BAN",
                            staff.getUniqueId().toString(),
                            staff.getUsername(),
                            serverName,
                            reason.isBlank() ? "Ban revoked" : reason
                    );

                    staff.sendPlainMessage(
                            "Unbanned " + targetName + "."
                    );
                    break;

                case "UNMUTE":
                    revocationService.revokeByName(
                            targetName,
                            "MUTE",
                            staff.getUniqueId().toString(),
                            staff.getUsername(),
                            serverName,
                            reason.isBlank() ? "Mute revoked" : reason
                    );

                    staff.sendPlainMessage(
                            "Unmuted " + targetName + "."
                    );
                    break;

                case "UNBLACKLIST":
                    revocationService.revokeByName(
                            targetName,
                            "BLACKLIST",
                            staff.getUniqueId().toString(),
                            staff.getUsername(),
                            serverName,
                            reason.isBlank() ? "Blacklist revoked" : reason
                    );

                    staff.sendPlainMessage(
                            "Removed blacklist from " + targetName + "."
                    );
                    break;

                case "KICK":
                    target.disconnect(
                            net.kyori.adventure.text.Component.text(
                                    "You have been kicked from the network."
                                            + "\nReason: " + reason
                                            + "\nStaff: " + staff.getUsername()
                            )
                    );

                    staff.sendPlainMessage(
                            "Kicked " + target.getUsername() + "."
                    );
                    break;

                default:
                    logger.warn(
                            "Unknown MalteseAdmin action: {}",
                            action
                    );
                    staff.sendPlainMessage(
                            "Unknown admin action."
                    );
                    break;
            }
            sendSoundFeedback(staff, action);

            event.setResult(
                    PluginMessageEvent.ForwardResult.handled()
            );

        } catch (IllegalArgumentException exception) {
            logger.error("Invalid UUID, duration, or action data in MalteseAdmin bridge.", exception);
            sendFailure(event, exception.getMessage());
            event.setResult(PluginMessageEvent.ForwardResult.handled());
        } catch (IOException exception) {
            logger.error("Could not read MalteseAdmin bridge message.", exception);
            sendFailure(event, "Could not read the action request. Check the Velocity console.");
            event.setResult(PluginMessageEvent.ForwardResult.handled());
        } catch (RuntimeException exception) {
            logger.error("MalteseAdmin GUI action failed.", exception);
            sendFailure(event, "The action failed. Check the Velocity console.");
            event.setResult(PluginMessageEvent.ForwardResult.handled());
        }
    }

    private void sendSoundFeedback(Player staff, String action) {
        var backend = staff.getCurrentServer()
                .map(ServerConnection::getServer)
                .orElse(null);
        if (backend == null) {
            return;
        }

        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(bytes);
            output.writeUTF("SOUND_FEEDBACK");
            output.writeUTF(action.toUpperCase(java.util.Locale.ROOT));
            backend.sendPluginMessage(CHANNEL, bytes.toByteArray());
        } catch (IOException exception) {
            logger.warn("Could not send sound feedback for action {}.", action, exception);
        }
    }
    private void handleNonActionMessage(
            String messageType,
            DataInputStream input,
            PluginMessageEvent event,
            boolean backendOp
    ) throws IOException {
        Player staff = null;

        if (event.getSource() instanceof Player player) {
            staff = player;
        } else if (event.getSource() instanceof ServerConnection connection) {
            staff = connection.getPlayer();
        }

        if (staff == null || !(staff.hasPermission("malteseadmin.admin") || (event.getSource() instanceof ServerConnection && backendOp))) {
            logger.warn("Rejected bridge message {}: no authorized staff player.", messageType);
            event.setResult(PluginMessageEvent.ForwardResult.handled());
            return;
        }

        switch (messageType) {
            case "BROADCAST_GLOBAL" -> {
                String message = input.readUTF();
                broadcastService.broadcastGlobal(message);
                sendSoundFeedback(staff, "BROADCAST_GLOBAL");
                staff.sendPlainMessage("Global broadcast submitted.");
                logger.info("Global broadcast requested by {}", staff.getUsername());
            }

            case "BROADCAST_SERVERS" -> {
                int count = input.readInt();

                if (count < 1 || count > 100) {
                    staff.sendPlainMessage("Invalid server selection.");
                    event.setResult(PluginMessageEvent.ForwardResult.handled());
                    return;
                }

                java.util.List<com.velocitypowered.api.proxy.server.RegisteredServer> selected =
                        new java.util.ArrayList<>();

                for (int i = 0; i < count; i++) {
                    String name = input.readUTF();
                    proxy.getServer(name).ifPresentOrElse(
                            selected::add,
                            () -> logger.warn("Broadcast requested for unknown server: {}", name)
                    );
                }

                String message = input.readUTF();

                if (selected.isEmpty()) {
                    staff.sendPlainMessage("No valid servers were selected.");
                } else {
                    broadcastService.broadcastToServers(selected, message);
                    sendSoundFeedback(staff, "BROADCAST_SERVERS");
                    staff.sendPlainMessage(
                            "Broadcast submitted to " + selected.size() + " server(s)."
                    );
                    logger.info(
                            "Server broadcast requested by {} for {} server(s)",
                            staff.getUsername(),
                            selected.size()
                    );
                }
            }

            case "SERVER_REQUEST" -> sendServerList(staff);

            default -> logger.warn("Unknown MalteseAdmin bridge message: {}", messageType);
        }

        event.setResult(PluginMessageEvent.ForwardResult.handled());
    }

    private void sendServerList(Player staff) {
        var replyServer = staff.getCurrentServer()
                .map(ServerConnection::getServer)
                .orElse(null);

        if (replyServer == null) {
            staff.sendPlainMessage("Could not determine your current server.");
            return;
        }

        java.util.List<java.util.concurrent.CompletableFuture<java.util.Map.Entry<String, Boolean>>> checks =
                new java.util.ArrayList<>();

        for (var server : proxy.getAllServers()) {
            String name = server.getServerInfo().getName();

            checks.add(server.ping().<java.util.Map.Entry<String, Boolean>>handle(
                    (ping, error) ->
                            new java.util.AbstractMap.SimpleImmutableEntry<>(name, error == null)
            ));
        }

        java.util.concurrent.CompletableFuture
                .allOf(checks.toArray(new java.util.concurrent.CompletableFuture<?>[0]))
                .whenComplete((ignored, error) -> {
                    try {
                        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
                        java.io.DataOutputStream output = new java.io.DataOutputStream(bytes);

                        output.writeUTF("SERVER_LIST");
                        output.writeInt(checks.size());

                        for (var check : checks) {
                            var entry = check.join();
                            output.writeUTF(entry.getKey());
                            output.writeBoolean(entry.getValue());
                        }

                        replyServer.sendPluginMessage(CHANNEL, bytes.toByteArray());
                        logger.info("Sent server list to {}", staff.getUsername());
                    } catch (Exception exception) {
                        logger.error("Failed to send server list to the GUI.", exception);
                        staff.sendPlainMessage("Could not load the server list. Check the proxy console.");
                    }
                });
    }
    private void sendFailure(PluginMessageEvent event, String message) {
        Player staff = null;
        if (event.getSource() instanceof Player player) {
            staff = player;
        } else if (event.getSource() instanceof ServerConnection connection) {
            staff = connection.getPlayer();
        }
        if (staff != null) {
            String detail = message == null || message.isBlank()
                    ? "Action failed. Check the Velocity console."
                    : message;
            staff.sendPlainMessage("MalteseAdmin: " + detail);
        }
    }
    private Instant calculateEndTime(String duration, Instant startTime) {
        return switch (duration.toLowerCase()) {
            case "10m" -> startTime.plusSeconds(10 * 60L);
            case "1h" -> startTime.plusSeconds(60 * 60L);
            case "6h" -> startTime.plusSeconds(6 * 60 * 60L);
            case "1d" -> startTime.plusSeconds(24 * 60 * 60L);
            case "7d" -> startTime.plusSeconds(7 * 24 * 60 * 60L);
            case "30d" -> startTime.plusSeconds(30 * 24 * 60 * 60L);
            case "permanent" -> null;
            default -> throw new IllegalArgumentException(
                    "Invalid punishment duration: " + duration
            );
        };
    }

    private String formatDuration(String duration) {
        return switch (duration.toLowerCase()) {
            case "10m" -> "10 Minutes";
            case "1h" -> "1 Hour";
            case "6h" -> "6 Hours";
            case "1d" -> "1 Day";
            case "7d" -> "7 Days";
            case "30d" -> "30 Days";
            case "permanent" -> "Permanent";
            default -> duration;
        };
    }
}
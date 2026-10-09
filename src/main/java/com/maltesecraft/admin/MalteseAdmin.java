package com.maltesecraft.admin;

import com.google.inject.Inject;
import com.maltesecraft.admin.server.ServerManager;
import com.maltesecraft.admin.broadcast.BroadcastService;
import com.maltesecraft.admin.bridge.AdminBridge;
import com.maltesecraft.admin.data.AuditRepository;
import com.maltesecraft.admin.discord.DiscordWebhookService;
import com.maltesecraft.admin.data.BanService;
import com.maltesecraft.admin.data.BlacklistService;
import com.maltesecraft.admin.data.DatabaseManager;
import com.maltesecraft.admin.data.PunishmentRepository;
import com.maltesecraft.admin.data.PunishmentService;
import com.maltesecraft.admin.data.MuteService;
import com.maltesecraft.admin.data.RevocationService;
import com.maltesecraft.admin.listener.MuteListener;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.connection.PreLoginEvent;
import net.kyori.adventure.text.Component;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import org.slf4j.Logger;

import java.nio.file.Path;

@Plugin(
    id = "malteseadmin",
    name = "MalteseAdmin",
    version = "1.0.1",
    description = "Professional network administration system",
    authors = {"MalteseCraft"}
)
public class MalteseAdmin {

    private final Logger logger;
    private final CommandManager commandManager;
    private final ProxyServer proxy;
    private final Path dataDirectory;

    private DatabaseManager databaseManager;
    private PunishmentRepository punishmentRepository;
    private AuditRepository auditRepository;
    private DiscordWebhookService discordWebhookService;
    private PunishmentService punishmentService;
    private BanService banService;
    private BlacklistService blacklistService;
    private MuteService muteService;
    private RevocationService revocationService;
    private ServerManager serverManager;
    private BroadcastService broadcastService;

    @Inject
    public MalteseAdmin(
            Logger logger,
            CommandManager commandManager,
            ProxyServer proxy,
            @DataDirectory Path dataDirectory
    ) {
        this.logger = logger;
        this.commandManager = commandManager;
        this.proxy = proxy;
        this.dataDirectory = dataDirectory;
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        serverManager = new ServerManager(proxy);
        broadcastService = new BroadcastService(proxy);

        ConfigManager configManager = new ConfigManager(dataDirectory);
        configManager.load();

        discordWebhookService = new DiscordWebhookService(
                logger,
                configManager.isDiscordEnabled(),
                configManager.getDiscordWebhookUrl()
        );

        databaseManager = new DatabaseManager(dataDirectory);
        databaseManager.connect();

        punishmentRepository = new PunishmentRepository(
                databaseManager.getConnection()
        );

        proxy.getEventManager().register(
                this,
                new MuteListener(punishmentRepository)
        );

        auditRepository = new AuditRepository(
                databaseManager.getConnection(),
                dataDirectory,
                discordWebhookService
        );

        punishmentService = new PunishmentService(
                punishmentRepository,
                auditRepository
        );

        banService = new BanService(punishmentService);
        blacklistService = new BlacklistService(punishmentService);
        muteService = new MuteService(punishmentService);
        revocationService = new RevocationService(
                databaseManager.getConnection(),
                auditRepository
        );

        AdminBridge adminBridge = new AdminBridge(
                logger,
                proxy,
                banService,
                muteService,
                blacklistService,
                revocationService,
                broadcastService
        );

        proxy.getEventManager().register(this, adminBridge);
        adminBridge.register(proxy);

        commandManager.register(
            commandManager.metaBuilder("admin").build(),
            new AdminCommand(configManager, proxy)
        );

        commandManager.register(
            commandManager.metaBuilder("ban").build(),
            new BanCommand(configManager, proxy, banService)
        );

        commandManager.register(
            commandManager.metaBuilder("unban").build(),
            new UnbanCommand(configManager, proxy, revocationService)
        );
        commandManager.register(
            commandManager.metaBuilder("mute").build(),
            new MuteCommand(configManager, proxy, muteService)
        );

        commandManager.register(
            commandManager.metaBuilder("unmute").build(),
            new UnmuteCommand(configManager, proxy, revocationService)
        );
        commandManager.register(
            commandManager.metaBuilder("blacklist").build(),
            new BlacklistCommand(configManager, proxy, blacklistService)
        );
        commandManager.register(
            commandManager.metaBuilder("unblacklist").build(),
            new UnblacklistCommand(configManager, proxy, revocationService)
        );

        logger.info("MalteseAdmin has been enabled.");
        logger.info("MalteseAdmin database connected.");
        logger.info("Punishment and audit systems loaded.");
        logger.info("Ban system loaded.");
    }

    @Subscribe
    public void onPlayerPreLogin(PreLoginEvent event) {
        if (punishmentRepository == null) {
            logger.warn(
                    "Punishment system is not ready; temporarily rejecting login for "
                            + event.getUsername()
            );

            event.setResult(
                    PreLoginEvent.PreLoginComponentResult.denied(
                            Component.text(
                                    "Network moderation is starting. Please reconnect in a few seconds."
                            )
                    )
            );
            return;
        }

        try {
            com.maltesecraft.admin.data.Punishment punishment = null;

            if (event.getUniqueId() != null) {
                punishment = punishmentRepository.findActiveBan(
                        event.getUniqueId().toString()
                );

                if (punishment == null) {
                    punishment = punishmentRepository.findActiveBlacklist(
                            event.getUniqueId().toString()
                    );
                }
            }

            if (punishment == null) {
                punishment = punishmentRepository.findActiveBanByName(
                        event.getUsername()
                );

                if (punishment == null) {
                    punishment = punishmentRepository.findActiveBlacklistByName(
                            event.getUsername()
                    );
                }
            }

            if (punishment != null) {
                String message;

                if ("BLACKLIST".equals(punishment.getType())) {
                    message = "You are blacklisted from this network.";
                } else {
                    message = "You are banned from this network.";
                }

                message += "\nReason: " + punishment.getReason()
                        + "\nStaff: " + punishment.getStaffName()
                        + "\nServer: " + punishment.getServerName();

                if (punishment.getEndTime() != null) {
                    message += "\nExpires: " + punishment.getEndTime();
                } else {
                    message += "\nDuration: Permanent";
                }

                event.setResult(
                        PreLoginEvent.PreLoginComponentResult.denied(
                                Component.text(message)
                        )
                );
            }
        } catch (RuntimeException exception) {
            logger.error(
                    "Could not check punishment for player "
                            + event.getUsername(),
                    exception
            );

            event.setResult(
                    PreLoginEvent.PreLoginComponentResult.denied(
                            Component.text(
                                    "Unable to verify your network access. Please try again later."
                            )
                    )
            );
        }
    }
}







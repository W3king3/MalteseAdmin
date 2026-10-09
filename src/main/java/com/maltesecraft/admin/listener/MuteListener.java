package com.maltesecraft.admin.listener;

import com.maltesecraft.admin.data.Punishment;
import com.maltesecraft.admin.data.PunishmentRepository;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.PlayerChatEvent;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;

public class MuteListener {

    private final PunishmentRepository punishmentRepository;

    public MuteListener(PunishmentRepository punishmentRepository) {
        this.punishmentRepository = punishmentRepository;
    }

    @Subscribe
    public void onPlayerChat(PlayerChatEvent event) {

        Player player = event.getPlayer();

        Punishment punishment =
                punishmentRepository.findActiveMute(
                        player.getUniqueId().toString()
                );

        if (punishment == null) {
            return;
        }

        event.setResult(
                PlayerChatEvent.ChatResult.message("")
        );

        player.sendMessage(
                Component.text(
                        "You are muted."
                                + "\nReason: " + punishment.getReason()
                                + "\nStaff: " + punishment.getStaffName()
                )
        );
    }
}

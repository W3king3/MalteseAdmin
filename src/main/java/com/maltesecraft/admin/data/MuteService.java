package com.maltesecraft.admin.data;

import java.time.Instant;

public class MuteService {

    private final PunishmentService punishmentService;

    public MuteService(PunishmentService punishmentService) {
        this.punishmentService = punishmentService;
    }

    public void mute(
            String playerUuid,
            String playerName,
            String reason,
            String staffUuid,
            String staffName,
            String serverName,
            Instant startTime,
            Instant endTime
    ) {
        punishmentService.punish(
                playerUuid,
                playerName,
                "MUTE",
                reason,
                staffUuid,
                staffName,
                serverName,
                startTime,
                endTime
        );
    }
}

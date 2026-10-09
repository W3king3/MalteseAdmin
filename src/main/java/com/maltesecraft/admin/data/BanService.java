package com.maltesecraft.admin.data;

import java.time.Instant;

public class BanService {

    private final PunishmentService punishmentService;

    public BanService(PunishmentService punishmentService) {
        this.punishmentService = punishmentService;
    }

    public void ban(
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
                "BAN",
                reason,
                staffUuid,
                staffName,
                serverName,
                startTime,
                endTime
        );
    }
}

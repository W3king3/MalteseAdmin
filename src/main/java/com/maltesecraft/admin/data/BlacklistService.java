package com.maltesecraft.admin.data;

import java.time.Instant;

public class BlacklistService {

    private final PunishmentService punishmentService;

    public BlacklistService(PunishmentService punishmentService) {
        this.punishmentService = punishmentService;
    }

    public void blacklist(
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
                "BLACKLIST",
                reason,
                staffUuid,
                staffName,
                serverName,
                startTime,
                endTime
        );
    }
}

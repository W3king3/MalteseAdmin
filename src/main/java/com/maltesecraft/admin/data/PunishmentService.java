package com.maltesecraft.admin.data;

import java.time.Instant;

public class PunishmentService {

    private final PunishmentRepository punishmentRepository;
    private final AuditRepository auditRepository;

    public PunishmentService(
            PunishmentRepository punishmentRepository,
            AuditRepository auditRepository
    ) {
        this.punishmentRepository = punishmentRepository;
        this.auditRepository = auditRepository;
    }

    public void punish(
            String playerUuid,
            String playerName,
            String type,
            String reason,
            String staffUuid,
            String staffName,
            String serverName,
            Instant startTime,
            Instant endTime
    ) {
        Punishment punishment = new Punishment(
                playerUuid,
                playerName,
                type,
                reason,
                staffName,
                serverName,
                startTime,
                endTime,
                true
        );

        punishmentRepository.save(punishment);

        AuditEntry auditEntry = new AuditEntry(
                staffUuid,
                staffName,
                type,
                playerName,
                reason,
                serverName,
                startTime
        );

        auditRepository.save(auditEntry);
    }
}

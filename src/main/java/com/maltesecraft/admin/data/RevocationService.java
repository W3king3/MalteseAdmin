package com.maltesecraft.admin.data;

import java.sql.Connection;
import java.time.Instant;

public class RevocationService {

    private final Connection connection;
    private final AuditRepository auditRepository;

    public RevocationService(
            Connection connection,
            AuditRepository auditRepository
    ) {
        this.connection = connection;
        this.auditRepository = auditRepository;
    }

    public void revoke(
            String playerUuid,
            String playerName,
            String type,
            String staffUuid,
            String staffName,
            String serverName,
            String reason
    ) {
        int changed = PunishmentRepositoryUpdater.deactivate(
                connection,
                playerUuid,
                type
        );

        if (changed == 0) {
            throw new IllegalArgumentException(
                    "No active " + type + " punishment found for " + playerName
            );
        }

        auditRepository.save(new AuditEntry(
                staffUuid,
                staffName,
                "REVOKE_" + type,
                playerName,
                reason,
                serverName,
                Instant.now()
        ));
    }
    public void revokeByName(
            String playerName,
            String type,
            String staffUuid,
            String staffName,
            String serverName,
            String reason
    ) {
        String playerUuid = null;

        String sql = """
                SELECT player_uuid
                FROM punishments
                WHERE LOWER(player_name) = LOWER(?)
                  AND type = ?
                  AND active = 1
                ORDER BY id DESC
                LIMIT 1
                """;

        try (var statement = connection.prepareStatement(sql)) {
            statement.setString(1, playerName);
            statement.setString(2, type);

            try (var result = statement.executeQuery()) {
                if (result.next()) {
                    playerUuid = result.getString("player_uuid");
                }
            }
        } catch (java.sql.SQLException exception) {
            throw new RuntimeException(
                    "Could not find player for revocation",
                    exception
            );
        }

        if (playerUuid == null || playerUuid.isBlank()) {
            throw new IllegalArgumentException(
                    "No " + type + " punishment was found for " + playerName
            );
        }

        revoke(
                playerUuid,
                playerName,
                type,
                staffUuid,
                staffName,
                serverName,
                reason
        );
    }
}


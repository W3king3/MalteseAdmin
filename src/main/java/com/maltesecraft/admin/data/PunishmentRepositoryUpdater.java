package com.maltesecraft.admin.data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class PunishmentRepositoryUpdater {

    public static int deactivate(
            Connection connection,
            String playerUuid,
            String type
    ) {
        String sql = """
                UPDATE punishments
                SET active = 0
                WHERE player_uuid = ?
                  AND type = ?
                  AND active = 1
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, playerUuid);
            statement.setString(2, type);
            return statement.executeUpdate();
        } catch (SQLException exception) {
            throw new RuntimeException("Could not deactivate punishment", exception);
        }
    }
}

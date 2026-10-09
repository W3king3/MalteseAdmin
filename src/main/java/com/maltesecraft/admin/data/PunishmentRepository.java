package com.maltesecraft.admin.data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class PunishmentRepository {

    private final Connection connection;

    public PunishmentRepository(Connection connection) {
        this.connection = connection;
    }

    public void save(Punishment punishment) {
        String sql = """
                INSERT INTO punishments (
                    player_uuid,
                    player_name,
                    type,
                    reason,
                    staff_name,
                    server_name,
                    start_time,
                    end_time,
                    active
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, punishment.getPlayerUuid());
            statement.setString(2, punishment.getPlayerName());
            statement.setString(3, punishment.getType());
            statement.setString(4, punishment.getReason());
            statement.setString(5, punishment.getStaffName());
            statement.setString(6, punishment.getServerName());
            statement.setString(7, punishment.getStartTime().toString());

            if (punishment.getEndTime() != null) {
                statement.setString(8, punishment.getEndTime().toString());
            } else {
                statement.setNull(8, java.sql.Types.VARCHAR);
            }

            statement.setInt(9, punishment.isActive() ? 1 : 0);

            statement.executeUpdate();

        } catch (SQLException exception) {
            throw new RuntimeException(
                    "Could not save punishment",
                    exception
            );
        }
    }

    public List<Punishment> findByPlayer(String playerUuid) {
        String sql = """
                SELECT *
                FROM punishments
                WHERE player_uuid = ?
                ORDER BY id DESC
                """;

        List<Punishment> punishments = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, playerUuid);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    String endTime = result.getString("end_time");

                    punishments.add(new Punishment(
                            result.getString("player_uuid"),
                            result.getString("player_name"),
                            result.getString("type"),
                            result.getString("reason"),
                            result.getString("staff_name"),
                            result.getString("server_name"),
                            Instant.parse(result.getString("start_time")),
                            endTime == null ? null : Instant.parse(endTime),
                            result.getInt("active") == 1
                    ));
                }
            }

        } catch (SQLException exception) {
            throw new RuntimeException(
                    "Could not load player punishments",
                    exception
            );
        }

        return punishments;
    }

    public Punishment findActiveBan(String playerUuid) {
        String sql = """
                SELECT *
                FROM punishments
                WHERE player_uuid = ?
                  AND type = 'BAN'
                  AND active = 1
                ORDER BY id DESC
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, playerUuid);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String endTime = result.getString("end_time");
                    Instant start = Instant.parse(result.getString("start_time"));
                    Instant end = endTime == null ? null : Instant.parse(endTime);

                    if (end == null || end.isAfter(Instant.now())) {
                        return new Punishment(
                                result.getString("player_uuid"),
                                result.getString("player_name"),
                                result.getString("type"),
                                result.getString("reason"),
                                result.getString("staff_name"),
                                result.getString("server_name"),
                                start,
                                end,
                                true
                        );
                    }
                }
            }
        } catch (SQLException exception) {
            throw new RuntimeException("Could not check active ban", exception);
        }

        return null;
    }

    public Punishment findActiveBanByName(String playerName) {
        String sql = """
                SELECT *
                FROM punishments
                WHERE LOWER(player_name) = LOWER(?)
                  AND type = 'BAN'
                  AND active = 1
                ORDER BY id DESC
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, playerName);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String endTime = result.getString("end_time");
                    Instant start = Instant.parse(result.getString("start_time"));
                    Instant end = endTime == null ? null : Instant.parse(endTime);

                    if (end == null || end.isAfter(Instant.now())) {
                        return new Punishment(
                                result.getString("player_uuid"),
                                result.getString("player_name"),
                                result.getString("type"),
                                result.getString("reason"),
                                result.getString("staff_name"),
                                result.getString("server_name"),
                                start,
                                end,
                                true
                        );
                    }
                }
            }
        } catch (SQLException exception) {
            throw new RuntimeException(
                    "Could not check ban by player name",
                    exception
            );
        }

        return null;
    }
    public Punishment findActiveBlacklist(String playerUuid) {
        String sql = """
                SELECT *
                FROM punishments
                WHERE player_uuid = ?
                  AND type = 'BLACKLIST'
                  AND active = 1
                ORDER BY id DESC
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, playerUuid);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String endTime = result.getString("end_time");
                    Instant start = Instant.parse(result.getString("start_time"));
                    Instant end = endTime == null ? null : Instant.parse(endTime);

                    if (end == null || end.isAfter(Instant.now())) {
                        return new Punishment(
                                result.getString("player_uuid"),
                                result.getString("player_name"),
                                result.getString("type"),
                                result.getString("reason"),
                                result.getString("staff_name"),
                                result.getString("server_name"),
                                start,
                                end,
                                true
                        );
                    }
                }
            }
        } catch (SQLException exception) {
            throw new RuntimeException(
                    "Could not check active blacklist",
                    exception
            );
        }

        return null;
    }

    public Punishment findActiveBlacklistByName(String playerName) {
        String sql = """
                SELECT *
                FROM punishments
                WHERE LOWER(player_name) = LOWER(?)
                  AND type = 'BLACKLIST'
                  AND active = 1
                ORDER BY id DESC
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, playerName);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String endTime = result.getString("end_time");
                    Instant start = Instant.parse(result.getString("start_time"));
                    Instant end = endTime == null ? null : Instant.parse(endTime);

                    if (end == null || end.isAfter(Instant.now())) {
                        return new Punishment(
                                result.getString("player_uuid"),
                                result.getString("player_name"),
                                result.getString("type"),
                                result.getString("reason"),
                                result.getString("staff_name"),
                                result.getString("server_name"),
                                start,
                                end,
                                true
                        );
                    }
                }
            }
        } catch (SQLException exception) {
            throw new RuntimeException(
                    "Could not check blacklist by player name",
                    exception
            );
        }

        return null;
    }

    public Punishment findActiveMute(String playerUuid) {
        String sql = """
                SELECT *
                FROM punishments
                WHERE player_uuid = ?
                  AND type = 'MUTE'
                  AND active = 1
                ORDER BY id DESC
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, playerUuid);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String endTime = result.getString("end_time");

                    Instant start =
                            Instant.parse(result.getString("start_time"));

                    Instant end =
                            endTime == null
                                    ? null
                                    : Instant.parse(endTime);

                    if (end == null || end.isAfter(Instant.now())) {
                        return new Punishment(
                                result.getString("player_uuid"),
                                result.getString("player_name"),
                                result.getString("type"),
                                result.getString("reason"),
                                result.getString("staff_name"),
                                result.getString("server_name"),
                                start,
                                end,
                                true
                        );
                    }
                }
            }

        } catch (SQLException exception) {
            throw new RuntimeException(
                    "Could not check active mute",
                    exception
            );
        }

        return null;
    }
}


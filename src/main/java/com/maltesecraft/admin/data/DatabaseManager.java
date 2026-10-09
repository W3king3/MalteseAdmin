package com.maltesecraft.admin.data;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {

    private final Path databasePath;
    private Connection connection;

    public DatabaseManager(Path dataDirectory) {
        this.databasePath = dataDirectory.resolve("malteseadmin.db");
    }

    public void connect() {
        try {
            String url = "jdbc:sqlite:" + databasePath.toAbsolutePath();

            org.sqlite.JDBC driver = new org.sqlite.JDBC();
            connection = driver.connect(url, new java.util.Properties());

            if (connection == null) {
                throw new SQLException("SQLite JDBC driver rejected the database URL");
            }

            createTables();

        } catch (SQLException exception) {
            throw new RuntimeException(
                    "Could not connect to MalteseAdmin database",
                    exception
            );
        }
    }

    private void createTables() {
        String punishmentTable = """
                CREATE TABLE IF NOT EXISTS punishments (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    player_uuid TEXT NOT NULL,
                    player_name TEXT NOT NULL,
                    type TEXT NOT NULL,
                    reason TEXT NOT NULL,
                    staff_name TEXT NOT NULL,
                    server_name TEXT NOT NULL,
                    start_time TEXT NOT NULL,
                    end_time TEXT,
                    active INTEGER NOT NULL
                )
                """;

        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(punishmentTable);

            addColumnIfMissing(
                    statement,
                    "punishments",
                    "staff_uuid",
                    "TEXT"
            );

            addColumnIfMissing(
                    statement,
                    "punishments",
                    "revoked_by_uuid",
                    "TEXT"
            );

            addColumnIfMissing(
                    statement,
                    "punishments",
                    "revoked_by_name",
                    "TEXT"
            );

            addColumnIfMissing(
                    statement,
                    "punishments",
                    "revoked_at",
                    "TEXT"
            );

            addColumnIfMissing(
                    statement,
                    "punishments",
                    "revocation_reason",
                    "TEXT"
            );

        } catch (SQLException exception) {
            throw new RuntimeException(
                    "Could not create MalteseAdmin tables",
                    exception
            );
        }
    }

    private void addColumnIfMissing(
            Statement statement,
            String table,
            String column,
            String definition
    ) throws SQLException {

        String checkSql = "PRAGMA table_info(" + table + ")";

        try (var result = statement.executeQuery(checkSql)) {

            while (result.next()) {

                if (column.equalsIgnoreCase(
                        result.getString("name")
                )) {
                    return;
                }
            }
        }

        statement.executeUpdate(
                "ALTER TABLE "
                        + table
                        + " ADD COLUMN "
                        + column
                        + " "
                        + definition
        );
    }

    public Connection getConnection() {
        return connection;
    }

    public void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException exception) {
                exception.printStackTrace();
            }
        }
    }
}

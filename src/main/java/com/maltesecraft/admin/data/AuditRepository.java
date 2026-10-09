package com.maltesecraft.admin.data;

import com.maltesecraft.admin.discord.DiscordWebhookService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AuditRepository {

    private final Connection connection;
    private final Path textLogPath;
    private final DiscordWebhookService discordWebhookService;

    public AuditRepository(Connection connection, Path dataDirectory) {
        this(connection, dataDirectory, null);
    }

    public AuditRepository(
            Connection connection,
            Path dataDirectory,
            DiscordWebhookService discordWebhookService
    ) {
        this.connection = connection;
        this.textLogPath = dataDirectory.resolve("punishment-logs.txt");
        this.discordWebhookService = discordWebhookService;
        createTable();
        exportAuditHistory();
    }
    private void createTable() {
        String sql = """
                CREATE TABLE IF NOT EXISTS audit_log (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    staff_uuid TEXT NOT NULL,
                    staff_name TEXT NOT NULL,
                    action TEXT NOT NULL,
                    target_name TEXT,
                    reason TEXT,
                    server_name TEXT NOT NULL,
                    timestamp TEXT NOT NULL
                )
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new RuntimeException(
                    "Could not create audit log table",
                    exception
            );
        }
    }

    public void save(AuditEntry entry) {
        String sql = """
                INSERT INTO audit_log (
                    staff_uuid,
                    staff_name,
                    action,
                    target_name,
                    reason,
                    server_name,
                    timestamp
                ) VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, entry.getStaffUuid());
            statement.setString(2, entry.getStaffName());
            statement.setString(3, entry.getAction());
            statement.setString(4, entry.getTargetName());
            statement.setString(5, entry.getReason());
            statement.setString(6, entry.getServerName());
            statement.setString(7, entry.getTimestamp().toString());

            statement.executeUpdate();

        } catch (SQLException exception) {
            throw new RuntimeException(
                    "Could not save audit entry",
                    exception
            );
        }

        appendReadableLog(entry);
        exportAuditHistory();

        if (discordWebhookService != null) {
            discordWebhookService.send(entry);
        }
    }

    private void appendReadableLog(AuditEntry entry) {
        String logEntry = """
                ========================================
                Time: %s
                Action: %s
                Staff: %s
                Target: %s
                Reason: %s
                Server: %s
                ========================================

                """.formatted(
                entry.getTimestamp(),
                entry.getAction(),
                entry.getStaffName(),
                entry.getTargetName() == null ? "N/A" : entry.getTargetName(),
                entry.getReason() == null ? "N/A" : entry.getReason(),
                entry.getServerName()
        );

        try {
            Files.writeString(
                    textLogPath,
                    logEntry,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        } catch (IOException exception) {
            System.err.println(
                    "MalteseAdmin could not write punishment-logs.txt"
            );
            exception.printStackTrace();
        }
    }

    public Path exportAuditHistory() {
        Path csvPath = textLogPath.getParent().resolve("audit-history.csv");

        String sql = """
                SELECT id, staff_uuid, staff_name, action,
                       target_name, reason, server_name, timestamp
                FROM audit_log
                ORDER BY id ASC
                """;

        try {
            Files.createDirectories(csvPath.getParent());

            try (
                    PreparedStatement statement = connection.prepareStatement(sql);
                    ResultSet results = statement.executeQuery();
                    var writer = Files.newBufferedWriter(
                            csvPath,
                            StandardCharsets.UTF_8,
                            StandardOpenOption.CREATE,
                            StandardOpenOption.TRUNCATE_EXISTING,
                            StandardOpenOption.WRITE
                    )
            ) {
                writer.write(
                        "id,staff_uuid,staff_name,action,target_name,reason,server_name,timestamp"
                );
                writer.newLine();

                while (results.next()) {
                    writer.write(String.join(",",
                            csv(results.getString("id")),
                            csv(results.getString("staff_uuid")),
                            csv(results.getString("staff_name")),
                            csv(results.getString("action")),
                            csv(results.getString("target_name")),
                            csv(results.getString("reason")),
                            csv(results.getString("server_name")),
                            csv(results.getString("timestamp"))
                    ));
                    writer.newLine();
                }
            }

            return csvPath;

        } catch (IOException | SQLException exception) {
            System.err.println("MalteseAdmin could not export audit history.");
            exception.printStackTrace();
            return null;
        }
    }

    private String csv(String value) {
        if (value == null) {
            return "\"\"";
        }

        return "\"" + value.replace("\"", "\"\"") + "\"";
    }}
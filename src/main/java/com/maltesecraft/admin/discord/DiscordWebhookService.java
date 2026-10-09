package com.maltesecraft.admin.discord;

import com.maltesecraft.admin.data.AuditEntry;
import org.slf4j.Logger;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

public class DiscordWebhookService {

    private final Logger logger;
    private final String webhookUrl;
    private final boolean enabled;
    private final HttpClient httpClient;

    public DiscordWebhookService(
            Logger logger,
            boolean enabled,
            String webhookUrl
    ) {
        this.logger = logger;
        this.enabled = enabled;
        this.webhookUrl = webhookUrl == null ? "" : webhookUrl.trim();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public void send(AuditEntry entry) {
        if (!enabled || webhookUrl.isBlank()) {
            return;
        }

        if (!webhookUrl.startsWith("https://discord.com/api/webhooks/")
                && !webhookUrl.startsWith("https://discordapp.com/api/webhooks/")) {
            logger.warn("MalteseAdmin Discord logging is enabled, but the webhook URL is invalid.");
            return;
        }

        String message = """
                **MalteseAdmin Audit Log**
                **Action:** %s
                **Staff:** %s
                **Target:** %s
                **Reason:** %s
                **Server:** %s
                **Time:** %s
                """.formatted(
                safe(entry.getAction()),
                safe(entry.getStaffName()),
                safe(entry.getTargetName()),
                safe(entry.getReason()),
                safe(entry.getServerName()),
                safe(entry.getTimestamp())
        );

        String body = "{\"content\":\"" + jsonEscape(message)
                + "\",\"allowed_mentions\":{\"parse\":[]}}";

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(webhookUrl))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            CompletableFuture<HttpResponse<Void>> future = httpClient.sendAsync(
                    request,
                    HttpResponse.BodyHandlers.discarding()
            );

            future.thenAccept(response -> {
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    logger.warn(
                            "MalteseAdmin Discord webhook returned HTTP status {}.",
                            response.statusCode()
                    );
                }
            }).exceptionally(error -> {
                logger.warn("MalteseAdmin could not send a Discord audit log: {}",
                        error.getMessage());
                return null;
            });

        } catch (IllegalArgumentException exception) {
            logger.warn("MalteseAdmin could not create the Discord webhook request.");
        }
    }

    private String safe(Object value) {
        if (value == null) {
            return "N/A";
        }

        String text = value.toString()
                .replace("@", "@\u200B")
                .replace("\r", " ")
                .replace("\n", " ");

        return text.length() > 500 ? text.substring(0, 500) : text;
    }

    private String jsonEscape(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
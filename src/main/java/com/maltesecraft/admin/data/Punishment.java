package com.maltesecraft.admin.data;

import java.time.Instant;

public class Punishment {

    private final String playerUuid;
    private final String playerName;
    private final String type;
    private final String reason;
    private final String staffName;
    private final String serverName;
    private final Instant startTime;
    private final Instant endTime;
    private boolean active;

    public Punishment(
            String playerUuid,
            String playerName,
            String type,
            String reason,
            String staffName,
            String serverName,
            Instant startTime,
            Instant endTime,
            boolean active
    ) {
        this.playerUuid = playerUuid;
        this.playerName = playerName;
        this.type = type;
        this.reason = reason;
        this.staffName = staffName;
        this.serverName = serverName;
        this.startTime = startTime;
        this.endTime = endTime;
        this.active = active;
    }

    public String getPlayerUuid() {
        return playerUuid;
    }

    public String getPlayerName() {
        return playerName;
    }

    public String getType() {
        return type;
    }

    public String getReason() {
        return reason;
    }

    public String getStaffName() {
        return staffName;
    }

    public String getServerName() {
        return serverName;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}

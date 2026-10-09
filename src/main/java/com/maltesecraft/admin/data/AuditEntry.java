package com.maltesecraft.admin.data;

import java.time.Instant;

public class AuditEntry {

    private final String staffUuid;
    private final String staffName;
    private final String action;
    private final String targetName;
    private final String reason;
    private final String serverName;
    private final Instant timestamp;

    public AuditEntry(
            String staffUuid,
            String staffName,
            String action,
            String targetName,
            String reason,
            String serverName,
            Instant timestamp
    ) {
        this.staffUuid = staffUuid;
        this.staffName = staffName;
        this.action = action;
        this.targetName = targetName;
        this.reason = reason;
        this.serverName = serverName;
        this.timestamp = timestamp;
    }

    public String getStaffUuid() {
        return staffUuid;
    }

    public String getStaffName() {
        return staffName;
    }

    public String getAction() {
        return action;
    }

    public String getTargetName() {
        return targetName;
    }

    public String getReason() {
        return reason;
    }

    public String getServerName() {
        return serverName;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}

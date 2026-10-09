package com.maltesecraft.admin.server;

public class ServerConfig {

    private final String name;
    private final String address;
    private final boolean enabled;

    public ServerConfig(String name, String address, boolean enabled) {
        this.name = name;
        this.address = address;
        this.enabled = enabled;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public boolean isEnabled() {
        return enabled;
    }
}
package com.kiro.hardcore.model;

import java.util.UUID;

public final class DeathbanRecord {

    private final UUID uuid;
    private final String playerName;
    private final long bannedAt;
    private final long expiresAt;

    public DeathbanRecord(UUID uuid, String playerName, long bannedAt, long expiresAt) {
        this.uuid = uuid;
        this.playerName = playerName;
        this.bannedAt = bannedAt;
        this.expiresAt = expiresAt;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getPlayerName() {
        return playerName;
    }

    public long getBannedAt() {
        return bannedAt;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

    public long getRemainingMillis() {
        return Math.max(0L, expiresAt - System.currentTimeMillis());
    }

    public boolean isExpired() {
        return System.currentTimeMillis() >= expiresAt;
    }
}

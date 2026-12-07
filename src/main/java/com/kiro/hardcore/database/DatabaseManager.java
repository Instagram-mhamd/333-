package com.kiro.hardcore.database;

import com.kiro.hardcore.KiroHardcoreCore;
import com.kiro.hardcore.model.DeathbanRecord;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class DatabaseManager {

    private final KiroHardcoreCore plugin;
    private Connection connection;

    public DatabaseManager(KiroHardcoreCore plugin) {
        this.plugin = plugin;
    }

    public void initialize() {
        try {
            if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
                plugin.getLogger().warning("Could not create plugin data folder.");
            }
            Class.forName("org.sqlite.JDBC");
            File dbFile = new File(plugin.getDataFolder(), "deathbans.db");
            connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());

            try (Statement stmt = connection.createStatement()) {
                stmt.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS deathbans (
                            uuid TEXT PRIMARY KEY,
                            player_name TEXT NOT NULL,
                            banned_at INTEGER NOT NULL,
                            expires_at INTEGER NOT NULL
                        );
                        """);
            }
        } catch (ClassNotFoundException | SQLException ex) {
            plugin.getLogger().severe("Failed to initialize SQLite database: " + ex.getMessage());
        }
    }

    public synchronized void upsertDeathban(DeathbanRecord record) {
        if (connection == null) {
            return;
        }
        String sql = """
                INSERT INTO deathbans (uuid, player_name, banned_at, expires_at)
                VALUES (?, ?, ?, ?)
                ON CONFLICT(uuid) DO UPDATE SET
                    player_name = excluded.player_name,
                    banned_at = excluded.banned_at,
                    expires_at = excluded.expires_at;
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, record.getUuid().toString());
            ps.setString(2, record.getPlayerName());
            ps.setLong(3, record.getBannedAt());
            ps.setLong(4, record.getExpiresAt());
            ps.executeUpdate();
        } catch (SQLException ex) {
            plugin.getLogger().severe("Failed to save deathban for " + record.getPlayerName() + ": " + ex.getMessage());
        }
    }

    public synchronized void removeDeathban(UUID uuid) {
        if (connection == null) {
            return;
        }
        String sql = "DELETE FROM deathbans WHERE uuid = ?;";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.executeUpdate();
        } catch (SQLException ex) {
            plugin.getLogger().severe("Failed to remove deathban for " + uuid + ": " + ex.getMessage());
        }
    }

    public synchronized void purgeExpired(long currentTimeMillis) {
        if (connection == null) {
            return;
        }
        String sql = "DELETE FROM deathbans WHERE expires_at <= ?;";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, currentTimeMillis);
            ps.executeUpdate();
        } catch (SQLException ex) {
            plugin.getLogger().severe("Failed to purge expired deathbans: " + ex.getMessage());
        }
    }

    public synchronized List<DeathbanRecord> loadActiveDeathbans() {
        List<DeathbanRecord> list = new ArrayList<>();
        if (connection == null) {
            return list;
        }
        long now = System.currentTimeMillis();
        String sql = "SELECT uuid, player_name, banned_at, expires_at FROM deathbans WHERE expires_at > ?;";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, now);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UUID uuid = UUID.fromString(rs.getString("uuid"));
                    String name = rs.getString("player_name");
                    long bannedAt = rs.getLong("banned_at");
                    long expiresAt = rs.getLong("expires_at");
                    list.add(new DeathbanRecord(uuid, name, bannedAt, expiresAt));
                }
            }
        } catch (SQLException ex) {
            plugin.getLogger().severe("Failed to load active deathbans: " + ex.getMessage());
        }
        return list;
    }

    public synchronized void close() {
        if (connection != null) {
            try {
                if (!connection.isClosed()) {
                    connection.close();
                }
            } catch (SQLException ex) {
                plugin.getLogger().warning("Error closing SQLite connection: " + ex.getMessage());
            }
        }
    }
}

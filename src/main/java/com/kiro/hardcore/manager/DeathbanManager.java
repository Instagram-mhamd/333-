package com.kiro.hardcore.manager;

import com.kiro.hardcore.KiroHardcoreCore;
import com.kiro.hardcore.database.DatabaseManager;
import com.kiro.hardcore.model.DeathbanRecord;
import com.kiro.hardcore.util.TextUtil;
import com.kiro.hardcore.util.TimeUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DeathbanManager {

    private final KiroHardcoreCore plugin;
    private final DatabaseManager databaseManager;
    private final ConfigManager configManager;
    private final Map<UUID, DeathbanRecord> activeBans = new ConcurrentHashMap<>();
    private BukkitTask cleanupTask;

    public DeathbanManager(KiroHardcoreCore plugin, DatabaseManager databaseManager, ConfigManager configManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
        this.configManager = configManager;
        reloadFromDatabase();
    }

    public void reloadFromDatabase() {
        activeBans.clear();
        databaseManager.purgeExpired(System.currentTimeMillis());
        for (DeathbanRecord record : databaseManager.loadActiveDeathbans()) {
            activeBans.put(record.getUuid(), record);
        }
    }

    public void startCleanupTask() {
        this.cleanupTask = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            long now = System.currentTimeMillis();
            boolean removed = activeBans.entrySet().removeIf(entry -> entry.getValue().getExpiresAt() <= now);
            if (removed) {
                databaseManager.purgeExpired(now);
            }
        }, 20L * 30L, 20L * 30L);
    }

    public void stopCleanupTask() {
        if (cleanupTask != null) {
            cleanupTask.cancel();
            cleanupTask = null;
        }
    }

    public DeathbanRecord banPlayer(UUID uuid, String playerName) {
        long now = System.currentTimeMillis();
        long durationMillis = configManager.getDeathbanDurationMinutes() * 60_000L;
        long expiresAt = now + durationMillis;
        DeathbanRecord record = new DeathbanRecord(uuid, playerName, now, expiresAt);
        activeBans.put(uuid, record);
        databaseManager.upsertDeathban(record);
        return record;
    }

    public boolean unbanPlayer(UUID uuid) {
        DeathbanRecord removed = activeBans.remove(uuid);
        databaseManager.removeDeathban(uuid);
        return removed != null;
    }

    public DeathbanRecord unbanByName(String playerName) {
        for (DeathbanRecord record : activeBans.values()) {
            if (record.getPlayerName().equalsIgnoreCase(playerName)) {
                activeBans.remove(record.getUuid());
                databaseManager.removeDeathban(record.getUuid());
                return record;
            }
        }
        return null;
    }

    public DeathbanRecord getActiveBan(UUID uuid) {
        DeathbanRecord record = activeBans.get(uuid);
        if (record == null) {
            return null;
        }
        if (record.isExpired()) {
            activeBans.remove(uuid);
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> databaseManager.removeDeathban(uuid));
            return null;
        }
        return record;
    }

    public boolean isBanned(UUID uuid) {
        return getActiveBan(uuid) != null;
    }

    public List<DeathbanRecord> getAllActiveBans() {
        long now = System.currentTimeMillis();
        List<DeathbanRecord> result = new ArrayList<>();
        for (DeathbanRecord record : activeBans.values()) {
            if (record.getExpiresAt() > now) {
                result.add(record);
            } else {
                activeBans.remove(record.getUuid());
            }
        }
        result.sort(Comparator.comparingLong(DeathbanRecord::getExpiresAt));
        return result;
    }

    public Component buildKickMessage(DeathbanRecord record) {
        String remaining = TimeUtil.formatDuration(record.getRemainingMillis());
        return TextUtil.color(
                TextUtil.SERVER_BRAND + "\n\n"
                        + "&cYou have died in Hardcore mode!\n"
                        + "&7Your soul is temporarily banished from this world.\n\n"
                        + "&fRemaining Time: &c" + remaining + "\n"
                        + "&7Come back when your timer reaches zero."
        );
    }
}

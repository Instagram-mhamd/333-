package com.kiro.hardcore.manager;

import com.kiro.hardcore.KiroHardcoreCore;
import com.kiro.hardcore.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ConfigManager {

    private final KiroHardcoreCore plugin;
    private Location spawnLocation;
    private final Set<String> blockedCommands = new HashSet<>();

    public ConfigManager(KiroHardcoreCore plugin) {
        this.plugin = plugin;
        plugin.saveDefaultConfig();
        reload();
    }

    public void reload() {
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();

        blockedCommands.clear();
        List<String> commands = config.getStringList("blocked-commands");
        for (String cmd : commands) {
            if (cmd != null && !cmd.isBlank()) {
                blockedCommands.add(cmd.toLowerCase().trim());
            }
        }

        if (config.contains("spawn.world")) {
            String worldName = config.getString("spawn.world");
            World world = worldName != null ? Bukkit.getWorld(worldName) : null;
            if (world != null) {
                double x = config.getDouble("spawn.x");
                double y = config.getDouble("spawn.y");
                double z = config.getDouble("spawn.z");
                float yaw = (float) config.getDouble("spawn.yaw");
                float pitch = (float) config.getDouble("spawn.pitch");
                this.spawnLocation = new Location(world, x, y, z, yaw, pitch);
            } else {
                this.spawnLocation = null;
            }
        } else {
            this.spawnLocation = null;
        }
    }

    public void setSpawnLocation(Location location) {
        this.spawnLocation = location.clone();
        FileConfiguration config = plugin.getConfig();
        config.set("spawn.world", location.getWorld().getName());
        config.set("spawn.x", location.getX());
        config.set("spawn.y", location.getY());
        config.set("spawn.z", location.getZ());
        config.set("spawn.yaw", location.getYaw());
        config.set("spawn.pitch", location.getPitch());
        plugin.saveConfig();

        location.getWorld().setSpawnLocation(location);
    }

    public Location getSpawnLocation() {
        return spawnLocation != null ? spawnLocation.clone() : null;
    }

    public boolean isSpawnSet() {
        return spawnLocation != null && spawnLocation.getWorld() != null;
    }

    public boolean isInsideSpawnProtection(Location location) {
        if (!isSpawnSet() || location == null || location.getWorld() == null) {
            return false;
        }
        if (!location.getWorld().equals(spawnLocation.getWorld())) {
            return false;
        }
        int radius = getSpawnProtectionRadius();
        if (radius <= 0) {
            return false;
        }
        double dx = location.getX() - spawnLocation.getX();
        double dz = location.getZ() - spawnLocation.getZ();
        return (dx * dx + dz * dz) <= ((double) radius * (double) radius);
    }

    public String getServerDisplayName() {
        return TextUtil.SERVER_BRAND;
    }

    public int getSpawnProtectionRadius() {
        return plugin.getConfig().getInt("spawn-protection.radius", 50);
    }

    public boolean isOpSpawnBypass() {
        return plugin.getConfig().getBoolean("spawn-protection.op-bypass", true);
    }

    public long getDeathbanDurationMinutes() {
        return Math.max(1L, plugin.getConfig().getLong("deathban.duration-minutes", 60L));
    }

    public long getScoreboardUpdateTicks() {
        return Math.max(10L, plugin.getConfig().getLong("scoreboard.update-interval-ticks", 20L));
    }

    public boolean isItemStackingEnabled() {
        return plugin.getConfig().getBoolean("item-stacking.enabled", true);
    }

    public double getItemStackingRadius() {
        return Math.max(1.0, plugin.getConfig().getDouble("item-stacking.radius", 5.0));
    }

    public int getMaxItemStackSize() {
        return plugin.getConfig().getInt("item-stacking.max-stack-size", 2048);
    }

    public boolean isBlockedCommand(String commandLabel) {
        return blockedCommands.contains(commandLabel.toLowerCase());
    }
}

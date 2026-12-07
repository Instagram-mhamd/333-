package com.kiro.hardcore.listener;

import com.kiro.hardcore.KiroHardcoreCore;
import com.kiro.hardcore.manager.ConfigManager;
import com.kiro.hardcore.manager.DeathbanManager;
import com.kiro.hardcore.manager.RankManager;
import com.kiro.hardcore.manager.TabScoreboardManager;
import com.kiro.hardcore.model.DeathbanRecord;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class PlayerConnectionListener implements Listener {

    private final KiroHardcoreCore plugin;
    private final ConfigManager configManager;
    private final RankManager rankManager;
    private final DeathbanManager deathbanManager;
    private final TabScoreboardManager tabScoreboardManager;

    public PlayerConnectionListener(
            KiroHardcoreCore plugin,
            ConfigManager configManager,
            RankManager rankManager,
            DeathbanManager deathbanManager,
            TabScoreboardManager tabScoreboardManager
    ) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.rankManager = rankManager;
        this.deathbanManager = deathbanManager;
        this.tabScoreboardManager = tabScoreboardManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        DeathbanRecord record = deathbanManager.getActiveBan(event.getUniqueId());
        if (record != null) {
            event.disallow(
                    AsyncPlayerPreLoginEvent.Result.KICK_BANNED,
                    deathbanManager.buildKickMessage(record)
            );
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        if (!player.isOp() && player.getGameMode() == GameMode.SPECTATOR) {
            player.setGameMode(GameMode.SURVIVAL);
            Location spawn = configManager.getSpawnLocation();
            if (spawn != null) {
                player.teleport(spawn);
            }
        }

        rankManager.applyPlayerDisplay(player);
        Bukkit.getScheduler().runTask(plugin, tabScoreboardManager::updateAll);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        tabScoreboardManager.removePlayer(event.getPlayer().getUniqueId());
        Bukkit.getScheduler().runTaskLater(plugin, tabScoreboardManager::updateAll, 1L);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        Player player = event.getPlayer();
        if (!player.isOp() && event.getNewGameMode() == GameMode.SPECTATOR) {
            event.setCancelled(true);
            player.setGameMode(GameMode.SURVIVAL);
        }
    }
}

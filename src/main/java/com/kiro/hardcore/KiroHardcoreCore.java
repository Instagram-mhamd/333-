package com.kiro.hardcore;

import com.kiro.hardcore.command.DeathbansCommand;
import com.kiro.hardcore.command.RanksCommand;
import com.kiro.hardcore.command.SetSpawnCommand;
import com.kiro.hardcore.command.UnbanCommand;
import com.kiro.hardcore.database.DatabaseManager;
import com.kiro.hardcore.gui.DeathbansGUI;
import com.kiro.hardcore.gui.RanksGUI;
import com.kiro.hardcore.listener.ChatAndRankListener;
import com.kiro.hardcore.listener.CommandBlockListener;
import com.kiro.hardcore.listener.DeathListener;
import com.kiro.hardcore.listener.GUIListener;
import com.kiro.hardcore.listener.ItemStackingListener;
import com.kiro.hardcore.listener.PlayerConnectionListener;
import com.kiro.hardcore.listener.SpawnProtectionListener;
import com.kiro.hardcore.manager.ConfigManager;
import com.kiro.hardcore.manager.DeathbanManager;
import com.kiro.hardcore.manager.RankManager;
import com.kiro.hardcore.manager.TabScoreboardManager;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class KiroHardcoreCore extends JavaPlugin {

    private ConfigManager configManager;
    private DatabaseManager databaseManager;
    private RankManager rankManager;
    private DeathbanManager deathbanManager;
    private TabScoreboardManager tabScoreboardManager;
    private RanksGUI ranksGUI;
    private DeathbansGUI deathbansGUI;

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager(this);
        this.databaseManager = new DatabaseManager(this);
        this.databaseManager.initialize();

        this.rankManager = new RankManager(this);
        this.deathbanManager = new DeathbanManager(this, databaseManager, configManager);
        this.tabScoreboardManager = new TabScoreboardManager(this, configManager, rankManager);
        this.ranksGUI = new RanksGUI(rankManager, tabScoreboardManager);
        this.deathbansGUI = new DeathbansGUI(deathbanManager);

        registerCommands();
        registerListeners();

        this.tabScoreboardManager.start();
        this.deathbanManager.startCleanupTask();

        Bukkit.getOnlinePlayers().forEach(player -> {
            rankManager.applyPlayerDisplay(player);
            tabScoreboardManager.updatePlayer(player);
        });

        getLogger().info("KiroHardcoreCore enabled successfully.");
    }

    @Override
    public void onDisable() {
        if (tabScoreboardManager != null) {
            tabScoreboardManager.stop();
        }
        if (deathbanManager != null) {
            deathbanManager.stopCleanupTask();
        }
        if (rankManager != null) {
            rankManager.saveRanksFile();
        }
        if (databaseManager != null) {
            databaseManager.close();
        }
        getLogger().info("KiroHardcoreCore disabled.");
    }

    private void registerCommands() {
        SetSpawnCommand setSpawnCommand = new SetSpawnCommand(configManager);
        PluginCommand setSpawn = getCommand("setspawn");
        if (setSpawn != null) {
            setSpawn.setExecutor(setSpawnCommand);
        }

        RanksCommand ranksCommand = new RanksCommand(rankManager, ranksGUI, tabScoreboardManager);
        PluginCommand ranks = getCommand("ranks");
        if (ranks != null) {
            ranks.setExecutor(ranksCommand);
            ranks.setTabCompleter(ranksCommand);
        }

        DeathbansCommand deathbansCommand = new DeathbansCommand(deathbansGUI);
        PluginCommand deathbans = getCommand("deathbans");
        if (deathbans != null) {
            deathbans.setExecutor(deathbansCommand);
        }

        UnbanCommand unbanCommand = new UnbanCommand(deathbanManager);
        PluginCommand unban = getCommand("unban");
        if (unban != null) {
            unban.setExecutor(unbanCommand);
            unban.setTabCompleter(unbanCommand);
        }
    }

    private void registerListeners() {
        PluginManager pm = Bukkit.getPluginManager();
        pm.registerEvents(new PlayerConnectionListener(this, configManager, rankManager, deathbanManager, tabScoreboardManager), this);
        pm.registerEvents(new ChatAndRankListener(rankManager), this);
        pm.registerEvents(new SpawnProtectionListener(configManager), this);
        pm.registerEvents(new DeathListener(this, configManager, deathbanManager), this);
        pm.registerEvents(new CommandBlockListener(configManager), this);
        pm.registerEvents(new ItemStackingListener(this, configManager), this);
        pm.registerEvents(new GUIListener(ranksGUI, deathbansGUI), this);
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public RankManager getRankManager() {
        return rankManager;
    }

    public DeathbanManager getDeathbanManager() {
        return deathbanManager;
    }

    public TabScoreboardManager getTabScoreboardManager() {
        return tabScoreboardManager;
    }
}

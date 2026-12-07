package com.kiro.hardcore.manager;

import com.kiro.hardcore.KiroHardcoreCore;
import com.kiro.hardcore.model.Rank;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class RankManager {

    private final KiroHardcoreCore plugin;
    private final File ranksFile;
    private YamlConfiguration ranksConfig;
    private final Map<UUID, Rank> playerRanks = new ConcurrentHashMap<>();
    private Rank defaultRank = Rank.MEMBER;

    public RankManager(KiroHardcoreCore plugin) {
        this.plugin = plugin;
        this.ranksFile = new File(plugin.getDataFolder(), "ranks.yml");
        loadRanksFile();
    }

    public void loadRanksFile() {
        if (!ranksFile.exists()) {
            plugin.saveResource("ranks.yml", false);
        }
        ranksConfig = YamlConfiguration.loadConfiguration(ranksFile);
        defaultRank = Rank.fromString(ranksConfig.getString("default-rank", "MEMBER"));

        playerRanks.clear();
        if (ranksConfig.isConfigurationSection("players")) {
            var section = ranksConfig.getConfigurationSection("players");
            if (section != null) {
                for (String key : section.getKeys(false)) {
                    try {
                        UUID uuid = UUID.fromString(key);
                        Rank rank = Rank.fromString(section.getString(key));
                        playerRanks.put(uuid, rank);
                    } catch (IllegalArgumentException ignored) {
                        plugin.getLogger().warning("Invalid UUID in ranks.yml: " + key);
                    }
                }
            }
        }
    }

    public void saveRanksFile() {
        if (ranksConfig == null) {
            return;
        }
        ranksConfig.set("players", null);
        for (Map.Entry<UUID, Rank> entry : playerRanks.entrySet()) {
            ranksConfig.set("players." + entry.getKey().toString(), entry.getValue().getId());
        }
        try {
            ranksConfig.save(ranksFile);
        } catch (IOException ex) {
            plugin.getLogger().severe("Could not save ranks.yml: " + ex.getMessage());
        }
    }

    public Rank getRank(UUID uuid) {
        return playerRanks.getOrDefault(uuid, defaultRank);
    }

    public Rank getRank(Player player) {
        return getRank(player.getUniqueId());
    }

    public void setRank(UUID uuid, Rank rank) {
        if (rank == defaultRank) {
            playerRanks.remove(uuid);
        } else {
            playerRanks.put(uuid, rank);
        }
        saveRanksFile();
    }

    public void applyPlayerDisplay(Player player) {
        Rank rank = getRank(player.getUniqueId());
        Component fullDisplay = Component.empty()
                .append(rank.toComponent())
                .append(Component.space())
                .append(Component.text(player.getName(), NamedTextColor.WHITE));
        player.playerListName(fullDisplay);
        player.displayName(fullDisplay);
    }
}

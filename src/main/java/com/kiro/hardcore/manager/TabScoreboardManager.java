package com.kiro.hardcore.manager;

import com.kiro.hardcore.KiroHardcoreCore;
import com.kiro.hardcore.model.Rank;
import com.kiro.hardcore.util.TextUtil;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.bukkit.scoreboard.Team;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TabScoreboardManager {

    private static final String OBJECTIVE_ID = "kiro_board";
    private static final String[] LINE_KEYS = {
            "line_0", "line_1", "line_2", "line_3", "line_4",
            "line_5", "line_6", "line_7", "line_8", "line_9"
    };

    private final KiroHardcoreCore plugin;
    private final ConfigManager configManager;
    private final RankManager rankManager;
    private final Map<UUID, Scoreboard> playerBoards = new ConcurrentHashMap<>();
    private BukkitTask updateTask;

    public TabScoreboardManager(KiroHardcoreCore plugin, ConfigManager configManager, RankManager rankManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.rankManager = rankManager;
    }

    public void start() {
        long interval = configManager.getScoreboardUpdateTicks();
        this.updateTask = Bukkit.getScheduler().runTaskTimer(plugin, this::updateAll, 1L, interval);
    }

    public void stop() {
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
        playerBoards.clear();
    }

    public void removePlayer(UUID uuid) {
        playerBoards.remove(uuid);
    }

    public void updateAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            updatePlayer(player);
        }
    }

    public void updatePlayer(Player player) {
        if (!player.isOnline()) {
            return;
        }

        Runtime runtime = Runtime.getRuntime();
        long maxMb = runtime.maxMemory() / (1024L * 1024L);
        long usedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L);

        int kills = player.getStatistic(Statistic.PLAYER_KILLS);
        int deaths = player.getStatistic(Statistic.DEATHS);
        int ping = Math.max(0, player.getPing());
        int online = Bukkit.getOnlinePlayers().size();
        Rank rank = rankManager.getRank(player.getUniqueId());

        Component header = TextUtil.color(
                TextUtil.SERVER_BRAND + "\n"
                        + "&aOnline: &a" + online + " &8| &fPing: &f" + ping + "ms\n"
        );
        Component footer = TextUtil.color(
                "\n&cKills: &c" + kills + " &8| &cDeaths: &c" + deaths + "\n"
                        + "&7RAM: " + usedMb + "MB / " + maxMb + "MB"
        );
        player.sendPlayerListHeaderAndFooter(header, footer);

        rankManager.applyPlayerDisplay(player);

        Scoreboard board = getOrCreateBoard(player);
        Objective objective = board.getObjective(OBJECTIVE_ID);
        if (objective == null) {
            objective = board.registerNewObjective(OBJECTIVE_ID, Criteria.DUMMY, TextUtil.color(TextUtil.SERVER_BRAND));
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        } else {
            objective.displayName(TextUtil.color(TextUtil.SERVER_BRAND));
        }
        objective.numberFormat(NumberFormat.blank());

        Component rankLine = Component.text("Rank: ", NamedTextColor.GRAY).append(rank.toComponent());

        Component[] lines = new Component[]{
                TextUtil.color("&8&m--------------------"),
                rankLine,
                Component.empty(),
                TextUtil.color("&cKills: &c" + kills),
                TextUtil.color("&cDeaths: &c" + deaths),
                TextUtil.color("&fPing: &f" + ping + "ms"),
                TextUtil.color("&aOnline: &a" + online),
                Component.empty(),
                TextUtil.color("&7RAM: " + usedMb + "MB / " + maxMb + "MB"),
                TextUtil.color("&8&m--------------------")
        };

        int scoreValue = lines.length;
        for (int i = 0; i < lines.length; i++) {
            Score score = objective.getScore(LINE_KEYS[i]);
            score.setScore(scoreValue--);
            score.customName(lines[i]);
            score.numberFormat(NumberFormat.blank());
        }

        syncRankTeams(board);

        if (player.getScoreboard() != board) {
            player.setScoreboard(board);
        }
    }

    private Scoreboard getOrCreateBoard(Player player) {
        return playerBoards.computeIfAbsent(player.getUniqueId(), uuid -> {
            ScoreboardManager manager = Bukkit.getScoreboardManager();
            return manager.getNewScoreboard();
        });
    }

    private void syncRankTeams(Scoreboard board) {
        for (Rank rank : Rank.values()) {
            Team team = board.getTeam(rank.getTeamName());
            if (team == null) {
                team = board.registerNewTeam(rank.getTeamName());
            }
            team.prefix(rank.toComponent().append(Component.space()));
            team.color(NamedTextColor.WHITE);
        }

        for (Player target : Bukkit.getOnlinePlayers()) {
            Rank targetRank = rankManager.getRank(target.getUniqueId());
            String desiredTeamName = targetRank.getTeamName();

            for (Rank rank : Rank.values()) {
                Team team = board.getTeam(rank.getTeamName());
                if (team == null) {
                    continue;
                }
                if (rank.getTeamName().equals(desiredTeamName)) {
                    if (!team.hasEntry(target.getName())) {
                        team.addEntry(target.getName());
                    }
                } else {
                    if (team.hasEntry(target.getName())) {
                        team.removeEntry(target.getName());
                    }
                }
            }
        }
    }
}

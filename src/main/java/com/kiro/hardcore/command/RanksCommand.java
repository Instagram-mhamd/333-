package com.kiro.hardcore.command;

import com.kiro.hardcore.gui.RanksGUI;
import com.kiro.hardcore.manager.RankManager;
import com.kiro.hardcore.manager.TabScoreboardManager;
import com.kiro.hardcore.model.Rank;
import com.kiro.hardcore.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public final class RanksCommand implements CommandExecutor, TabCompleter {

    private final RankManager rankManager;
    private final RanksGUI ranksGUI;
    private final TabScoreboardManager tabScoreboardManager;

    public RanksCommand(RankManager rankManager, RanksGUI ranksGUI, TabScoreboardManager tabScoreboardManager) {
        this.rankManager = rankManager;
        this.ranksGUI = ranksGUI;
        this.tabScoreboardManager = tabScoreboardManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.isOp()) {
            sender.sendMessage(TextUtil.prefixed("&cOnly operators can use this command."));
            return true;
        }

        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(TextUtil.prefixed("&cUsage: /ranks <player> <OWNER|ADMIN|VIP|MEMBER>"));
                return true;
            }
            ranksGUI.openPlayerList(player);
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(TextUtil.prefixed("&cUsage: /ranks <player> <OWNER|ADMIN|VIP|MEMBER>"));
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            sender.sendMessage(TextUtil.prefixed("&cPlayer not found online: &f" + args[0]));
            return true;
        }

        Rank chosen = parseExactRank(args[1]);
        if (chosen == null) {
            sender.sendMessage(TextUtil.prefixed("&cInvalid rank. Available: OWNER, ADMIN, VIP, MEMBER"));
            return true;
        }

        rankManager.setRank(target.getUniqueId(), chosen);
        rankManager.applyPlayerDisplay(target);
        tabScoreboardManager.updateAll();

        sender.sendMessage(Component.empty()
                .append(TextUtil.color(TextUtil.SERVER_BRAND + " &8» &aSet &f" + target.getName() + "&a's rank to "))
                .append(chosen.toComponent()));
        return true;
    }

    private Rank parseExactRank(String input) {
        for (Rank rank : Rank.values()) {
            if (rank.getId().equalsIgnoreCase(input)) {
                return rank;
            }
        }
        return null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.isOp()) {
            return List.of();
        }
        List<String> suggestions = new ArrayList<>();
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getName().toLowerCase().startsWith(prefix)) {
                    suggestions.add(player.getName());
                }
            }
        } else if (args.length == 2) {
            String prefix = args[1].toUpperCase();
            for (Rank rank : Rank.values()) {
                if (rank.getId().startsWith(prefix)) {
                    suggestions.add(rank.getId());
                }
            }
        }
        return suggestions;
    }
}

package com.kiro.hardcore.command;

import com.kiro.hardcore.manager.DeathbanManager;
import com.kiro.hardcore.model.DeathbanRecord;
import com.kiro.hardcore.util.TextUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;

public final class UnbanCommand implements CommandExecutor, TabCompleter {

    private final DeathbanManager deathbanManager;

    public UnbanCommand(DeathbanManager deathbanManager) {
        this.deathbanManager = deathbanManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.isOp()) {
            sender.sendMessage(TextUtil.prefixed("&cOnly operators can use this command."));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(TextUtil.prefixed("&cUsage: /unban <player>"));
            return true;
        }

        DeathbanRecord removed = deathbanManager.unbanByName(args[0]);
        if (removed == null) {
            sender.sendMessage(TextUtil.prefixed("&cNo active deathban found for &f" + args[0] + "&c."));
            return true;
        }

        sender.sendMessage(TextUtil.prefixed("&aSuccessfully unbanned &f" + removed.getPlayerName() + "&a."));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.isOp() || args.length != 1) {
            return List.of();
        }
        String prefix = args[0].toLowerCase();
        List<String> suggestions = new ArrayList<>();
        for (DeathbanRecord record : deathbanManager.getAllActiveBans()) {
            if (record.getPlayerName().toLowerCase().startsWith(prefix)) {
                suggestions.add(record.getPlayerName());
            }
        }
        return suggestions;
    }
}

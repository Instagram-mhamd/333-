package com.kiro.hardcore.command;

import com.kiro.hardcore.manager.ConfigManager;
import com.kiro.hardcore.util.TextUtil;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class SetSpawnCommand implements CommandExecutor {

    private final ConfigManager configManager;

    public SetSpawnCommand(ConfigManager configManager) {
        this.configManager = configManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.isOp()) {
            sender.sendMessage(TextUtil.prefixed("&cOnly operators can use this command."));
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(TextUtil.prefixed("&cOnly players can set the spawn location."));
            return true;
        }

        Location loc = player.getLocation();
        configManager.setSpawnLocation(loc);

        int radius = configManager.getSpawnProtectionRadius();
        player.sendMessage(TextUtil.prefixed(
                "&aMain spawn set at &f"
                        + loc.getWorld().getName() + " ("
                        + loc.getBlockX() + ", "
                        + loc.getBlockY() + ", "
                        + loc.getBlockZ() + ")&a. Spawn protection (" + radius + " blocks) is now active."
        ));
        return true;
    }
}

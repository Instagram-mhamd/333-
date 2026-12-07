package com.kiro.hardcore.listener;

import com.kiro.hardcore.manager.ConfigManager;
import com.kiro.hardcore.util.TextUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

public final class CommandBlockListener implements Listener {

    private final ConfigManager configManager;

    public CommandBlockListener(ConfigManager configManager) {
        this.configManager = configManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCommandPreprocess(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (player.isOp()) {
            return;
        }

        String raw = event.getMessage().trim();
        if (!raw.startsWith("/")) {
            return;
        }

        String commandPart = raw.substring(1).split("\\s+")[0].toLowerCase();
        int colonIndex = commandPart.indexOf(':');
        if (colonIndex != -1 && colonIndex + 1 < commandPart.length()) {
            commandPart = commandPart.substring(colonIndex + 1);
        }

        if (configManager.isBlockedCommand(commandPart)) {
            event.setCancelled(true);
            player.sendMessage(TextUtil.prefixed("&cYou do not have permission to use teleport or home commands."));
        }
    }
}

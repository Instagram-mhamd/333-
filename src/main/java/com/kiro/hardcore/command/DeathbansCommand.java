package com.kiro.hardcore.command;

import com.kiro.hardcore.gui.DeathbansGUI;
import com.kiro.hardcore.util.TextUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class DeathbansCommand implements CommandExecutor {

    private final DeathbansGUI deathbansGUI;

    public DeathbansCommand(DeathbansGUI deathbansGUI) {
        this.deathbansGUI = deathbansGUI;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.isOp()) {
            sender.sendMessage(TextUtil.prefixed("&cOnly operators can use this command."));
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(TextUtil.prefixed("&cOnly players can open the Deathbans GUI."));
            return true;
        }

        deathbansGUI.open(player, 0);
        return true;
    }
}

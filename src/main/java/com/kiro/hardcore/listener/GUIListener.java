package com.kiro.hardcore.listener;

import com.kiro.hardcore.gui.DeathbansGUI;
import com.kiro.hardcore.gui.RanksGUI;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;

public final class GUIListener implements Listener {

    private final RanksGUI ranksGUI;
    private final DeathbansGUI deathbansGUI;

    public GUIListener(RanksGUI ranksGUI, DeathbansGUI deathbansGUI) {
        this.ranksGUI = ranksGUI;
        this.deathbansGUI = deathbansGUI;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        InventoryHolder holder = event.getInventory().getHolder();
        if (!isCustomHolder(holder)) {
            return;
        }

        event.setCancelled(true);
        if (!player.isOp()) {
            player.closeInventory();
            return;
        }

        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(event.getView().getTopInventory())) {
            return;
        }

        int slot = event.getRawSlot();
        if (holder instanceof RanksGUI.PlayerListHolder listHolder) {
            ranksGUI.handlePlayerListClick(player, listHolder, slot);
        } else if (holder instanceof RanksGUI.RankSelectorHolder selectorHolder) {
            ranksGUI.handleRankSelectClick(player, selectorHolder, slot);
        } else if (holder instanceof DeathbansGUI.DeathbanHolder deathbanHolder) {
            deathbansGUI.handleClick(player, deathbanHolder, slot);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (isCustomHolder(event.getInventory().getHolder())) {
            event.setCancelled(true);
        }
    }

    private boolean isCustomHolder(InventoryHolder holder) {
        return holder instanceof RanksGUI.PlayerListHolder
                || holder instanceof RanksGUI.RankSelectorHolder
                || holder instanceof DeathbansGUI.DeathbanHolder;
    }
}

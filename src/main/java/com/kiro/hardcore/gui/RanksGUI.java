package com.kiro.hardcore.gui;

import com.kiro.hardcore.manager.RankManager;
import com.kiro.hardcore.manager.TabScoreboardManager;
import com.kiro.hardcore.model.Rank;
import com.kiro.hardcore.util.TextUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class RanksGUI {

    private final RankManager rankManager;
    private final TabScoreboardManager tabScoreboardManager;

    public RanksGUI(RankManager rankManager, TabScoreboardManager tabScoreboardManager) {
        this.rankManager = rankManager;
        this.tabScoreboardManager = tabScoreboardManager;
    }

    public void openPlayerList(Player viewer) {
        List<Player> onlinePlayers = new ArrayList<>(Bukkit.getOnlinePlayers());
        int size = Math.min(54, Math.max(9, ((onlinePlayers.size() + 8) / 9) * 9));

        PlayerListHolder holder = new PlayerListHolder();
        Inventory inv = Bukkit.createInventory(holder, size, TextUtil.colorNoItalic(TextUtil.SERVER_BRAND + " &8- &fRanks"));
        holder.setInventory(inv);

        for (int i = 0; i < Math.min(onlinePlayers.size(), size); i++) {
            Player target = onlinePlayers.get(i);
            Rank currentRank = rankManager.getRank(target.getUniqueId());

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer(target);
                meta.displayName(Component.text(target.getName(), NamedTextColor.WHITE).decoration(TextDecoration.ITALIC, false));
                meta.lore(List.of(
                        Component.text("Current Rank: ", NamedTextColor.GRAY)
                                .append(currentRank.toComponent())
                                .decoration(TextDecoration.ITALIC, false),
                        Component.empty(),
                        TextUtil.colorNoItalic("&eClick to change rank")
                ));
                head.setItemMeta(meta);
            }
            holder.setSlotTarget(i, target.getUniqueId());
            inv.setItem(i, head);
        }

        viewer.openInventory(inv);
    }

    public void openRankSelector(Player viewer, UUID targetUuid, String targetName) {
        RankSelectorHolder holder = new RankSelectorHolder(targetUuid, targetName);
        Inventory inv = Bukkit.createInventory(holder, 27, TextUtil.colorNoItalic(TextUtil.SERVER_BRAND + " &8- &f" + targetName));
        holder.setInventory(inv);

        ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, TextUtil.colorNoItalic(" "), List.of());
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, filler);
        }

        Rank current = rankManager.getRank(targetUuid);
        int[] slots = {10, 12, 14, 16};
        Rank[] ranks = Rank.values();

        for (int i = 0; i < ranks.length; i++) {
            Rank rank = ranks[i];
            boolean selected = rank == current;
            List<Component> lore = new ArrayList<>();
            lore.add(TextUtil.colorNoItalic("&7Status: " + (selected ? "&aSelected" : "&fAvailable")));
            lore.add(Component.empty());
            lore.add(TextUtil.colorNoItalic("&eClick to assign " + rank.getId()));

            ItemStack item = createItem(rank.getIcon(), rank.toComponent(), lore);
            inv.setItem(slots[i], item);
            holder.setSlotRank(slots[i], rank);
        }

        ItemStack back = createItem(Material.ARROW, TextUtil.colorNoItalic("&cBack"), List.of(TextUtil.colorNoItalic("&7Return to player list")));
        inv.setItem(22, back);

        viewer.openInventory(inv);
    }

    public void handlePlayerListClick(Player viewer, PlayerListHolder holder, int slot) {
        UUID targetUuid = holder.getTargetAt(slot);
        if (targetUuid == null) {
            return;
        }
        Player target = Bukkit.getPlayer(targetUuid);
        if (target == null) {
            viewer.sendMessage(TextUtil.prefixed("&cThat player is no longer online."));
            openPlayerList(viewer);
            return;
        }
        openRankSelector(viewer, target.getUniqueId(), target.getName());
    }

    public void handleRankSelectClick(Player viewer, RankSelectorHolder holder, int slot) {
        if (slot == 22) {
            openPlayerList(viewer);
            return;
        }
        Rank chosen = holder.getRankAt(slot);
        if (chosen == null) {
            return;
        }

        rankManager.setRank(holder.getTargetUuid(), chosen);
        Player target = Bukkit.getPlayer(holder.getTargetUuid());
        if (target != null && target.isOnline()) {
            rankManager.applyPlayerDisplay(target);
            tabScoreboardManager.updateAll();
            target.sendMessage(Component.empty()
                    .append(TextUtil.color(TextUtil.SERVER_BRAND + " &8» &7Your rank was updated to "))
                    .append(chosen.toComponent()));
        }

        viewer.sendMessage(Component.empty()
                .append(TextUtil.color(TextUtil.SERVER_BRAND + " &8» &aAssigned "))
                .append(chosen.toComponent())
                .append(TextUtil.color(" &ato &f" + holder.getTargetName() + "&a.")));

        openRankSelector(viewer, holder.getTargetUuid(), holder.getTargetName());
    }

    private ItemStack createItem(Material material, Component name, List<Component> lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(name);
            if (!lore.isEmpty()) {
                meta.lore(lore);
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static final class PlayerListHolder implements InventoryHolder {
        private Inventory inventory;
        private final Map<Integer, UUID> slotTargets = new HashMap<>();

        @Override
        public Inventory getInventory() {
            return inventory;
        }

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        public void setSlotTarget(int slot, UUID uuid) {
            slotTargets.put(slot, uuid);
        }

        public UUID getTargetAt(int slot) {
            return slotTargets.get(slot);
        }
    }

    public static final class RankSelectorHolder implements InventoryHolder {
        private Inventory inventory;
        private final UUID targetUuid;
        private final String targetName;
        private final Map<Integer, Rank> slotRanks = new HashMap<>();

        public RankSelectorHolder(UUID targetUuid, String targetName) {
            this.targetUuid = targetUuid;
            this.targetName = targetName;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        public UUID getTargetUuid() {
            return targetUuid;
        }

        public String getTargetName() {
            return targetName;
        }

        public void setSlotRank(int slot, Rank rank) {
            slotRanks.put(slot, rank);
        }

        public Rank getRankAt(int slot) {
            return slotRanks.get(slot);
        }
    }
}

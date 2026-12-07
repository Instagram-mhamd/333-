package com.kiro.hardcore.gui;

import com.kiro.hardcore.manager.DeathbanManager;
import com.kiro.hardcore.model.DeathbanRecord;
import com.kiro.hardcore.util.TextUtil;
import com.kiro.hardcore.util.TimeUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class DeathbansGUI {

    private static final int PAGE_SIZE = 45;
    private final DeathbanManager deathbanManager;

    public DeathbansGUI(DeathbanManager deathbanManager) {
        this.deathbanManager = deathbanManager;
    }

    public void open(Player viewer, int page) {
        List<DeathbanRecord> bans = deathbanManager.getAllActiveBans();
        int totalPages = Math.max(1, (bans.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int safePage = Math.max(0, Math.min(page, totalPages - 1));

        DeathbanHolder holder = new DeathbanHolder(safePage);
        Inventory inv = Bukkit.createInventory(holder, 54, TextUtil.colorNoItalic(TextUtil.SERVER_BRAND + " &8- &cDeathbans"));
        holder.setInventory(inv);

        int start = safePage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, bans.size());

        for (int i = start; i < end; i++) {
            int slot = i - start;
            DeathbanRecord record = bans.get(i);
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                OfflinePlayer offline = Bukkit.getOfflinePlayer(record.getUuid());
                meta.setOwningPlayer(offline);
                meta.displayName(TextUtil.colorNoItalic("&c" + record.getPlayerName()));
                meta.lore(List.of(
                        TextUtil.colorNoItalic("&7Remaining: &f" + TimeUtil.formatDuration(record.getRemainingMillis())),
                        Component.empty(),
                        TextUtil.colorNoItalic("&aClick to unban immediately")
                ));
                head.setItemMeta(meta);
            }
            inv.setItem(slot, head);
            holder.setSlotRecord(slot, record);
        }

        ItemStack border = createSimpleItem(Material.GRAY_STAINED_GLASS_PANE, TextUtil.colorNoItalic(" "));
        for (int s = 45; s < 54; s++) {
            inv.setItem(s, border);
        }

        if (safePage > 0) {
            inv.setItem(45, createSimpleItem(Material.ARROW, TextUtil.colorNoItalic("&ePrevious Page")));
        }

        inv.setItem(49, createSimpleItem(
                Material.BOOK,
                TextUtil.colorNoItalic("&fActive Deathbans: &c" + bans.size())
        ));

        if (safePage < totalPages - 1) {
            inv.setItem(53, createSimpleItem(Material.ARROW, TextUtil.colorNoItalic("&eNext Page")));
        }

        viewer.openInventory(inv);
    }

    public void handleClick(Player viewer, DeathbanHolder holder, int slot) {
        if (slot == 45 && holder.getPage() > 0) {
            open(viewer, holder.getPage() - 1);
            return;
        }
        if (slot == 53) {
            open(viewer, holder.getPage() + 1);
            return;
        }

        DeathbanRecord record = holder.getRecordAt(slot);
        if (record == null) {
            return;
        }

        deathbanManager.unbanPlayer(record.getUuid());
        viewer.sendMessage(TextUtil.prefixed("&aUnbanned &f" + record.getPlayerName() + " &afrom deathban."));
        open(viewer, holder.getPage());
    }

    private ItemStack createSimpleItem(Material material, Component name) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(name);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static final class DeathbanHolder implements InventoryHolder {
        private Inventory inventory;
        private final int page;
        private final Map<Integer, DeathbanRecord> slotRecords = new HashMap<>();

        public DeathbanHolder(int page) {
            this.page = page;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        public int getPage() {
            return page;
        }

        public void setSlotRecord(int slot, DeathbanRecord record) {
            slotRecords.put(slot, record);
        }

        public DeathbanRecord getRecordAt(int slot) {
            return slotRecords.get(slot);
        }
    }
}

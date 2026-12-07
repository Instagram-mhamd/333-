package com.kiro.hardcore.listener;

import com.kiro.hardcore.KiroHardcoreCore;
import com.kiro.hardcore.manager.ConfigManager;
import com.kiro.hardcore.util.TextUtil;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemMergeEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ItemStackingListener implements Listener {

    private final ConfigManager configManager;
    private final NamespacedKey stackedAmountKey;

    public ItemStackingListener(KiroHardcoreCore plugin, ConfigManager configManager) {
        this.configManager = configManager;
        this.stackedAmountKey = new NamespacedKey(plugin, "stacked_amount");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemSpawn(ItemSpawnEvent event) {
        if (!configManager.isItemStackingEnabled()) {
            return;
        }

        Item spawned = event.getEntity();
        ItemStack spawnedStack = spawned.getItemStack();
        int incomingAmount = getStackedAmount(spawned);
        double radius = configManager.getItemStackingRadius();
        int maxStack = configManager.getMaxItemStackSize();

        for (Entity nearby : spawned.getNearbyEntities(radius, radius, radius)) {
            if (!(nearby instanceof Item target) || target.equals(spawned) || target.isDead() || !target.isValid()) {
                continue;
            }
            if (!target.getItemStack().isSimilar(spawnedStack)) {
                continue;
            }

            int currentTargetAmount = getStackedAmount(target);
            if (maxStack > 0 && currentTargetAmount >= maxStack) {
                continue;
            }

            int combined = currentTargetAmount + incomingAmount;
            if (maxStack > 0 && combined > maxStack) {
                int accepted = maxStack - currentTargetAmount;
                setStackedAmount(target, maxStack);
                int remaining = incomingAmount - accepted;
                setStackedAmount(spawned, remaining);
                return;
            }

            setStackedAmount(target, combined);
            event.setCancelled(true);
            return;
        }

        setStackedAmount(spawned, incomingAmount);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemMerge(ItemMergeEvent event) {
        if (!configManager.isItemStackingEnabled()) {
            return;
        }
        event.setCancelled(true);

        Item source = event.getEntity();
        Item target = event.getTarget();
        if (source.isDead() || target.isDead() || !target.getItemStack().isSimilar(source.getItemStack())) {
            return;
        }

        int maxStack = configManager.getMaxItemStackSize();
        int targetAmount = getStackedAmount(target);
        int sourceAmount = getStackedAmount(source);
        int combined = targetAmount + sourceAmount;

        if (maxStack > 0 && combined > maxStack) {
            if (targetAmount >= maxStack) {
                return;
            }
            int accepted = maxStack - targetAmount;
            setStackedAmount(target, maxStack);
            setStackedAmount(source, sourceAmount - accepted);
            return;
        }

        setStackedAmount(target, combined);
        source.remove();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerPickup(EntityPickupItemEvent event) {
        if (!configManager.isItemStackingEnabled()) {
            return;
        }

        Item itemEntity = event.getItem();
        int totalAmount = getStackedAmount(itemEntity);
        ItemStack base = itemEntity.getItemStack();
        int vanillaMax = Math.max(1, base.getMaxStackSize());

        if (totalAmount <= vanillaMax && totalAmount == base.getAmount()) {
            return;
        }

        event.setCancelled(true);
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        List<ItemStack> stacksToAdd = splitIntoStacks(base, totalAmount, vanillaMax);
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(stacksToAdd.toArray(new ItemStack[0]));

        int leftoverAmount = 0;
        for (ItemStack rem : leftover.values()) {
            leftoverAmount += rem.getAmount();
        }

        int pickedUp = totalAmount - leftoverAmount;
        if (pickedUp > 0) {
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.25f, 1.4f);
        }

        if (leftoverAmount <= 0) {
            itemEntity.remove();
        } else {
            setStackedAmount(itemEntity, leftoverAmount);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHopperPickup(InventoryPickupItemEvent event) {
        if (!configManager.isItemStackingEnabled()) {
            return;
        }

        Item itemEntity = event.getItem();
        int totalAmount = getStackedAmount(itemEntity);
        ItemStack base = itemEntity.getItemStack();
        int vanillaMax = Math.max(1, base.getMaxStackSize());

        if (totalAmount <= vanillaMax && totalAmount == base.getAmount()) {
            return;
        }

        event.setCancelled(true);
        Inventory inv = event.getInventory();
        int attempt = Math.min(totalAmount, vanillaMax);
        ItemStack toAdd = base.clone();
        toAdd.setAmount(attempt);

        Map<Integer, ItemStack> leftover = inv.addItem(toAdd);
        int notAdded = 0;
        for (ItemStack rem : leftover.values()) {
            notAdded += rem.getAmount();
        }

        int added = attempt - notAdded;
        if (added <= 0) {
            return;
        }

        int remaining = totalAmount - added;
        if (remaining <= 0) {
            itemEntity.remove();
        } else {
            setStackedAmount(itemEntity, remaining);
        }
    }

    private int getStackedAmount(Item item) {
        PersistentDataContainer pdc = item.getPersistentDataContainer();
        Integer stored = pdc.get(stackedAmountKey, PersistentDataType.INTEGER);
        if (stored != null && stored > 0) {
            return stored;
        }
        return Math.max(1, item.getItemStack().getAmount());
    }

    private void setStackedAmount(Item item, int totalAmount) {
        int safeAmount = Math.max(1, totalAmount);
        item.getPersistentDataContainer().set(stackedAmountKey, PersistentDataType.INTEGER, safeAmount);

        ItemStack visual = item.getItemStack().clone();
        visual.setAmount(Math.min(safeAmount, Math.max(1, visual.getMaxStackSize())));
        item.setItemStack(visual);

        String itemName = resolveItemDisplayName(visual);
        item.customName(TextUtil.color("&f" + itemName + " &cx" + safeAmount));
        item.setCustomNameVisible(true);
    }

    private List<ItemStack> splitIntoStacks(ItemStack template, int totalAmount, int maxPerStack) {
        List<ItemStack> list = new ArrayList<>();
        int remaining = totalAmount;
        while (remaining > 0) {
            int chunk = Math.min(remaining, maxPerStack);
            ItemStack part = template.clone();
            part.setAmount(chunk);
            list.add(part);
            remaining -= chunk;
        }
        return list;
    }

    private String resolveItemDisplayName(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName() && meta.displayName() != null) {
            String plain = PlainTextComponentSerializer.plainText()
                    .serialize(meta.displayName().colorIfAbsent(NamedTextColor.WHITE));
            if (!plain.isBlank()) {
                return plain;
            }
        }
        return TextUtil.formatMaterialName(item.getType());
    }
}

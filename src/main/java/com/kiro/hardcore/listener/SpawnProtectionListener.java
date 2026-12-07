package com.kiro.hardcore.listener;

import com.kiro.hardcore.manager.ConfigManager;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;

public final class SpawnProtectionListener implements Listener {

    private final ConfigManager configManager;

    public SpawnProtectionListener(ConfigManager configManager) {
        this.configManager = configManager;
    }

    private boolean canModifySpawn(Player player) {
        return configManager.isOpSpawnBypass() && player.isOp();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (configManager.isInsideSpawnProtection(event.getBlock().getLocation()) && !canModifySpawn(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (configManager.isInsideSpawnProtection(event.getBlock().getLocation()) && !canModifySpawn(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        if (configManager.isInsideSpawnProtection(event.getBlock().getLocation()) && !canModifySpawn(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (configManager.isInsideSpawnProtection(event.getBlock().getLocation()) && !canModifySpawn(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHangingBreak(HangingBreakByEntityEvent event) {
        if (!configManager.isInsideSpawnProtection(event.getEntity().getLocation())) {
            return;
        }
        if (event.getRemover() instanceof Player player && canModifySpawn(player)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && configManager.isInsideSpawnProtection(player.getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (configManager.isInsideSpawnProtection(event.getEntity().getLocation())) {
            if (event.getEntity() instanceof Player) {
                event.setCancelled(true);
                return;
            }
        }

        Player damagerPlayer = resolveAttackingPlayer(event);
        if (damagerPlayer != null && configManager.isInsideSpawnProtection(damagerPlayer.getLocation())) {
            if (event.getEntity() instanceof Player) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        if (configManager.isInsideSpawnProtection(event.getLocation())) {
            event.setCancelled(true);
            event.blockList().clear();
            return;
        }
        event.blockList().removeIf(block -> configManager.isInsideSpawnProtection(block.getLocation()));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        if (configManager.isInsideSpawnProtection(event.getBlock().getLocation())) {
            event.setCancelled(true);
            event.blockList().clear();
            return;
        }
        event.blockList().removeIf(block -> configManager.isInsideSpawnProtection(block.getLocation()));
    }

    private Player resolveAttackingPlayer(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player p) {
            return p;
        }
        if (event.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        return null;
    }
}

package com.kiro.hardcore.listener;

import com.kiro.hardcore.KiroHardcoreCore;
import com.kiro.hardcore.manager.ConfigManager;
import com.kiro.hardcore.manager.DeathbanManager;
import com.kiro.hardcore.model.DeathbanRecord;
import com.kiro.hardcore.util.TextUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class DeathListener implements Listener {

    private final KiroHardcoreCore plugin;
    private final ConfigManager configManager;
    private final DeathbanManager deathbanManager;

    public DeathListener(KiroHardcoreCore plugin, ConfigManager configManager, DeathbanManager deathbanManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.deathbanManager = deathbanManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();

        event.deathMessage(null);
        Component customDeathMessage = buildUnstableDeathMessage(victim);
        Bukkit.broadcast(customDeathMessage);

        for (Player online : Bukkit.getOnlinePlayers()) {
            online.playSound(online.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 0.8f);
            online.playSound(online.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.55f, 0.75f);
        }

        if (victim.isOp()) {
            return;
        }

        DeathbanRecord record = deathbanManager.banPlayer(victim.getUniqueId(), victim.getName());
        victim.setGameMode(GameMode.SURVIVAL);

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!victim.isOnline()) {
                return;
            }
            if (victim.isDead()) {
                victim.spigot().respawn();
            }
            victim.setGameMode(GameMode.SURVIVAL);

            Location spawn = configManager.getSpawnLocation();
            if (spawn != null) {
                victim.teleport(spawn);
            } else {
                victim.teleport(victim.getWorld().getSpawnLocation());
            }

            victim.kick(deathbanManager.buildKickMessage(record));
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (!player.isOp()) {
            Location spawn = configManager.getSpawnLocation();
            if (spawn != null && deathbanManager.isBanned(player.getUniqueId())) {
                event.setRespawnLocation(spawn);
            }
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.isOnline() && player.getGameMode() == GameMode.SPECTATOR) {
                    player.setGameMode(GameMode.SURVIVAL);
                }
            });
        }
    }

    private Component buildUnstableDeathMessage(Player victim) {
        String victimName = victim.getName();
        Player killer = victim.getKiller();

        if (killer != null && !killer.equals(victim)) {
            String weapon = resolveWeaponName(killer.getInventory().getItemInMainHand());
            if (weapon != null) {
                return TextUtil.color("&c☠ &c" + victimName + " &7was brutally eliminated by &c" + killer.getName() + " &7using &c[" + weapon + "]");
            }
            return TextUtil.color("&c☠ &c" + victimName + " &7was slain in cold blood by &c" + killer.getName());
        }

        EntityDamageEvent lastDamage = victim.getLastDamageCause();
        if (lastDamage instanceof EntityDamageByEntityEvent byEntity) {
            Entity damager = byEntity.getDamager();
            if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) {
                damager = shooter;
            }
            String entityName = formatEnumName(damager.getType().name());
            return TextUtil.color("&c☠ &c" + victimName + " &7was torn apart by &c" + entityName);
        }

        EntityDamageEvent.DamageCause cause = lastDamage != null ? lastDamage.getCause() : EntityDamageEvent.DamageCause.CUSTOM;
        return switch (cause) {
            case FALL -> TextUtil.color("&c☠ &c" + victimName + " &7fell to their doom");
            case LAVA, FIRE, FIRE_TICK -> TextUtil.color("&c☠ &c" + victimName + " &7was consumed by the flames");
            case VOID -> TextUtil.color("&c☠ &c" + victimName + " &7vanished into the void");
            case DROWNING -> TextUtil.color("&c☠ &c" + victimName + " &7drowned in the depths");
            case BLOCK_EXPLOSION, ENTITY_EXPLOSION -> TextUtil.color("&c☠ &c" + victimName + " &7was obliterated in an explosion");
            case STARVATION -> TextUtil.color("&c☠ &c" + victimName + " &7starved to death");
            case SUFFOCATION -> TextUtil.color("&c☠ &c" + victimName + " &7suffocated in darkness");
            case LIGHTNING -> TextUtil.color("&c☠ &c" + victimName + " &7was struck down by lightning");
            default -> TextUtil.color("&c☠ &c" + victimName + " &7met a gruesome end");
        };
    }

    private String resolveWeaponName(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            Component display = meta.displayName();
            if (display != null) {
                String plain = PlainTextComponentSerializer.plainText().serialize(display.colorIfAbsent(NamedTextColor.WHITE));
                if (!plain.isBlank()) {
                    return plain;
                }
            }
        }
        return TextUtil.formatMaterialName(item.getType());
    }

    private String formatEnumName(String raw) {
        String[] parts = raw.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) {
                continue;
            }
            sb.append(Character.toUpperCase(parts[i].charAt(0))).append(parts[i].substring(1));
            if (i < parts.length - 1) {
                sb.append(' ');
            }
        }
        return sb.toString();
    }
}

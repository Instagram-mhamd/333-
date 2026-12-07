package com.kiro.hardcore.model;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;

public enum Rank {
    OWNER("OWNER", "&6&lOWNER", "01_owner", NamedTextColor.GOLD, true, Material.GOLD_BLOCK, 1),
    ADMIN("ADMIN", "&c&lADMIN", "02_admin", NamedTextColor.RED, true, Material.REDSTONE_BLOCK, 2),
    VIP("VIP", "&9&lVIP", "03_vip", NamedTextColor.BLUE, true, Material.LAPIS_BLOCK, 3),
    MEMBER("MEMBER", "&fMEMBER", "04_member", NamedTextColor.WHITE, false, Material.IRON_INGOT, 4);

    private final String id;
    private final String defaultLegacyFormat;
    private final String teamName;
    private final NamedTextColor color;
    private final boolean bold;
    private final Material icon;
    private final int weight;

    Rank(String id, String defaultLegacyFormat, String teamName, NamedTextColor color, boolean bold, Material icon, int weight) {
        this.id = id;
        this.defaultLegacyFormat = defaultLegacyFormat;
        this.teamName = teamName;
        this.color = color;
        this.bold = bold;
        this.icon = icon;
        this.weight = weight;
    }

    public String getId() {
        return id;
    }

    public String getDefaultLegacyFormat() {
        return defaultLegacyFormat;
    }

    public String getTeamName() {
        return teamName;
    }

    public NamedTextColor getColor() {
        return color;
    }

    public boolean isBold() {
        return bold;
    }

    public Material getIcon() {
        return icon;
    }

    public int getWeight() {
        return weight;
    }

    public Component toComponent() {
        Component base = Component.text(id, color);
        if (bold) {
            base = base.decorate(TextDecoration.BOLD);
        }
        return base.decoration(TextDecoration.ITALIC, false);
    }

    public static Rank fromString(String input) {
        if (input == null) {
            return MEMBER;
        }
        for (Rank rank : values()) {
            if (rank.id.equalsIgnoreCase(input.trim())) {
                return rank;
            }
        }
        return MEMBER;
    }
}

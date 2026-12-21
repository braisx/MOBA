package com.arcanelegacy.item;

import net.minecraft.util.Formatting;

public enum WeaponRarity {
    COMMON("common", Formatting.WHITE, 0f, 250),
    UNCOMMON("uncommon", Formatting.GREEN, 1.5f, 400),
    RARE("rare", Formatting.AQUA, 3f, 600),
    EPIC("epic", Formatting.LIGHT_PURPLE, 5f, 900),
    LEGENDARY("legendary", Formatting.GOLD, 8f, 1400),
    MYTHIC("mythic", Formatting.RED, 12f, 2400);

    public final String id;
    public final Formatting color;
    public final float damageBonus;
    public final int durability;

    WeaponRarity(String id, Formatting color, float damageBonus, int durability) {
        this.id = id;
        this.color = color;
        this.damageBonus = damageBonus;
        this.durability = durability;
    }
}

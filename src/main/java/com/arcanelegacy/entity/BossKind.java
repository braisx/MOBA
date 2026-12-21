package com.arcanelegacy.entity;

import com.arcanelegacy.power.PowerClass;
import net.minecraft.entity.boss.BossBar;

public enum BossKind {
    GUARDIAO("guardian_flame", PowerClass.INFERNAL, 500, 14, 1.8f, BossBar.Color.RED, 0xB02000, 0xFFB030, 3000, true),
    REI("frozen_king", PowerClass.GLACIAL, 600, 15, 1.9f, BossBar.Color.BLUE, 0x7FD6FF, 0xFFFFFF, 4500, false),
    DRAGAO("abyss_dragon", PowerClass.ABISMO, 800, 18, 2.0f, BossBar.Color.PURPLE, 0x2A0A55, 0xB066FF, 7000, false),
    TITA("cosmic_titan", PowerClass.COSMICO, 1100, 22, 2.4f, BossBar.Color.PINK, 0x2B1B6B, 0xFF4FD8, 12000, true),
    DEVORADOR("arcane_devourer", PowerClass.SANGUINEO, 1500, 26, 2.2f, BossBar.Color.WHITE, 0x120018, 0xE03CFF, 20000, true);

    public final String id;
    public final PowerClass cls;
    public final double health, damage;
    public final float scale;
    public final BossBar.Color barColor;
    public final int eggPrimary, eggSecondary, xp;
    public final boolean fireImmune;

    BossKind(String id, PowerClass cls, double health, double damage, float scale, BossBar.Color bar, int e1, int e2, int xp, boolean fireImmune) {
        this.id = id;
        this.cls = cls;
        this.health = health;
        this.damage = damage;
        this.scale = scale;
        this.barColor = bar;
        this.eggPrimary = e1;
        this.eggSecondary = e2;
        this.xp = xp;
        this.fireImmune = fireImmune;
    }

    public String entityPath() {
        return "boss_" + id;
    }
}

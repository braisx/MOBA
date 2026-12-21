package com.arcanelegacy.power;

import net.minecraft.nbt.NbtCompound;

/** Dados persistentes de RPG de um jogador. */
public class ArcaneData {
    public static final int MAX_LEVEL = 100;
    public static final int POINTS_PER_LEVEL = 3;

    public int classId = -1;
    public int level = 1;
    public int xp = 0;
    public int points = 0;
    public int[] attrs = {1, 1, 1, 1, 1};
    public double mana = 50;
    public long transformEnd = 0;
    public int transformStage = 0;
    public long transformCooldownEnd = 0;
    public final long[] cdEnd = new long[5];
    public long manaBlockedUntil = 0;

    public boolean awakened() {
        return classId >= 0;
    }

    public PowerClass cls() {
        return PowerClass.byId(classId);
    }

    public int attr(Attr a) {
        return attrs[a.ordinal()];
    }

    public static int xpForNext(int level) {
        return (int) (40 + 0.35 * level * level);
    }

    public static double maxMana(int energia) {
        return 60 + energia * 6.0;
    }

    public double maxMana() {
        return maxMana(attr(Attr.ENERGIA));
    }

    /** Estágio máximo de transformação conforme o nível. */
    public static int stageForLevel(int level) {
        if (level >= 100) return 4;
        if (level >= 75) return 3;
        if (level >= 50) return 2;
        if (level >= 25) return 1;
        return 0;
    }

    public NbtCompound toNbt() {
        NbtCompound n = new NbtCompound();
        n.putInt("Class", classId);
        n.putInt("Level", level);
        n.putInt("Xp", xp);
        n.putInt("Points", points);
        n.putIntArray("Attrs", attrs);
        n.putDouble("Mana", mana);
        return n;
    }

    public static ArcaneData fromNbt(NbtCompound n) {
        ArcaneData d = new ArcaneData();
        d.classId = n.getInt("Class");
        d.level = Math.max(1, n.getInt("Level"));
        d.xp = n.getInt("Xp");
        d.points = n.getInt("Points");
        int[] a = n.getIntArray("Attrs");
        if (a.length == 5) d.attrs = a;
        d.mana = n.getDouble("Mana");
        return d;
    }
}

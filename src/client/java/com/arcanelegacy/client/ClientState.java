package com.arcanelegacy.client;

import com.arcanelegacy.power.PowerClass;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.PacketByteBuf;

/** Espelho no cliente dos dados do RPG (atualizado por pacotes). */
public final class ClientState {
    private ClientState() {}

    public static int cls = -1, level = 1, xp = 0, points = 0;
    public static int[] attrs = {1, 1, 1, 1, 1};
    public static float mana = 0, maxMana = 60;
    public static long transformEnd = 0, transformCdEnd = 0;
    public static int transformStage = 0;
    public static final long[] cdEnd = new long[5];
    public static final int[] cdTotal = {16, 140, 360, 1, 3600};

    // overlay de despertar
    public static int awakenCls = -1;
    public static long awakenStart = 0;

    public static boolean awakened() {
        return cls >= 0;
    }

    public static PowerClass powerClass() {
        return PowerClass.byId(cls);
    }

    public static long now() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.world == null ? 0 : mc.world.getTime();
    }

    public static boolean transformed() {
        return transformEnd > now();
    }

    public static int cooldownLeft(int slot) {
        return (int) Math.max(0, cdEnd[slot] - now());
    }

    public static void read(PacketByteBuf b) {
        int c = b.readVarInt() - 1, lv = b.readVarInt(), x = b.readVarInt(), pt = b.readVarInt();
        int[] a = new int[5];
        for (int i = 0; i < 5; i++) a[i] = b.readVarInt();
        float m = b.readFloat(), mm = b.readFloat();
        int tr = b.readVarInt(), ts = b.readVarInt(), tc = b.readVarInt();
        int[] cd = new int[5];
        for (int i = 0; i < 5; i++) cd[i] = b.readVarInt();
        MinecraftClient.getInstance().execute(() -> {
            long now = now();
            cls = c;
            level = lv;
            xp = x;
            points = pt;
            attrs = a;
            mana = m;
            maxMana = mm;
            transformEnd = tr > 0 ? now + tr : 0;
            transformStage = ts;
            transformCdEnd = tc > 0 ? now + tc : 0;
            for (int i = 0; i < 5; i++) {
                cdEnd[i] = cd[i] > 0 ? now + cd[i] : 0;
                if (cd[i] > cdTotal[i]) cdTotal[i] = cd[i];
            }
        });
    }
}

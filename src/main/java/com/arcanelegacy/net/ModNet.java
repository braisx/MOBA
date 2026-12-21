package com.arcanelegacy.net;

import com.arcanelegacy.item.ArcaneWeaponItem;
import com.arcanelegacy.power.AbilityExecutor;
import com.arcanelegacy.power.ArcaneData;
import com.arcanelegacy.power.ArcaneManager;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class ModNet {
    private ModNet() {}

    public static final Identifier SYNC = new Identifier("arcane_legacy", "sync");
    public static final Identifier AWAKEN = new Identifier("arcane_legacy", "awaken");
    public static final Identifier CAST = new Identifier("arcane_legacy", "cast");
    public static final Identifier TRANSFORM = new Identifier("arcane_legacy", "transform");
    public static final Identifier ALLOC = new Identifier("arcane_legacy", "alloc");
    public static final Identifier UPGRADE = new Identifier("arcane_legacy", "upgrade");

    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(CAST, (server, player, handler, buf, sender) -> {
            int slot = buf.readVarInt();
            server.execute(() -> AbilityExecutor.cast(player, slot));
        });
        ServerPlayNetworking.registerGlobalReceiver(TRANSFORM, (server, player, handler, buf, sender) ->
                server.execute(() -> ArcaneManager.toggleTransform(player)));
        ServerPlayNetworking.registerGlobalReceiver(ALLOC, (server, player, handler, buf, sender) -> {
            int attr = buf.readVarInt();
            int amount = buf.readVarInt();
            server.execute(() -> ArcaneManager.allocate(player, attr, Math.min(amount, 100)));
        });
        ServerPlayNetworking.registerGlobalReceiver(UPGRADE, (server, player, handler, buf, sender) ->
                server.execute(() -> ArcaneWeaponItem.tryUpgrade(player)));
    }

    public static void sync(ServerPlayerEntity p) {
        ArcaneData d = ArcaneManager.data(p);
        long now = p.getWorld().getTime();
        PacketByteBuf b = PacketByteBufs.create();
        b.writeVarInt(d.classId + 1);
        b.writeVarInt(d.level);
        b.writeVarInt(d.xp);
        b.writeVarInt(d.points);
        for (int i = 0; i < 5; i++) b.writeVarInt(d.attrs[i]);
        b.writeFloat((float) d.mana);
        b.writeFloat((float) d.maxMana());
        b.writeVarInt((int) Math.max(0, d.transformEnd - now));
        b.writeVarInt(d.transformStage);
        b.writeVarInt((int) Math.max(0, d.transformCooldownEnd - now));
        for (int i = 0; i < 5; i++) b.writeVarInt((int) Math.max(0, d.cdEnd[i] - now));
        ServerPlayNetworking.send(p, SYNC, b);
    }

    public static void sendAwaken(ServerPlayerEntity p, int cls) {
        PacketByteBuf b = PacketByteBufs.create();
        b.writeVarInt(cls);
        ServerPlayNetworking.send(p, AWAKEN, b);
    }
}

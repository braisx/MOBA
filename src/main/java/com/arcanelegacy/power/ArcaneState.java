package com.arcanelegacy.power;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Armazena os dados de todos os jogadores no mundo (overworld). */
public class ArcaneState extends PersistentState {
    private final Map<UUID, ArcaneData> players = new HashMap<>();

    public static ArcaneState get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager()
                .getOrCreate(ArcaneState::fromNbt, ArcaneState::new, "arcane_legacy");
    }

    public static ArcaneData of(ServerPlayerEntity p) {
        ArcaneState s = get(p.getServer());
        return s.players.computeIfAbsent(p.getUuid(), u -> new ArcaneData());
    }

    public static void dirty(MinecraftServer server) {
        get(server).markDirty();
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        players.forEach((id, d) -> {
            NbtCompound c = d.toNbt();
            c.putUuid("Id", id);
            list.add(c);
        });
        nbt.put("Players", list);
        return nbt;
    }

    public static ArcaneState fromNbt(NbtCompound nbt) {
        ArcaneState s = new ArcaneState();
        NbtList list = nbt.getList("Players", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound c = list.getCompound(i);
            s.players.put(c.getUuid("Id"), ArcaneData.fromNbt(c));
        }
        return s;
    }
}

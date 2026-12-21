package com.arcanelegacy;

import com.arcanelegacy.effect.ModEffects;
import com.arcanelegacy.entity.ModEntities;
import com.arcanelegacy.item.ModItems;
import com.arcanelegacy.net.ModNet;
import com.arcanelegacy.power.*;
import com.arcanelegacy.world.ZoneManager;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.Set;

public class ArcaneLegacy implements ModInitializer {
    public static final String MOD_ID = "arcane_legacy";

    private static final Set<String> CORE_CHESTS = Set.of(
            "chests/simple_dungeon", "chests/abandoned_mineshaft", "chests/desert_pyramid", "chests/jungle_temple",
            "chests/stronghold_corridor", "chests/stronghold_library", "chests/bastion_treasure", "chests/ancient_city",
            "chests/end_city_treasure", "chests/buried_treasure", "chests/woodland_mansion", "chests/nether_bridge",
            "chests/underwater_ruin_big", "chests/shipwreck_treasure", "chests/pillager_outpost", "chests/igloo_chest");

    @Override
    public void onInitialize() {
        ModEffects.register();
        ModParticles.register();
        ModEntities.register();
        ModItems.register();
        ModNet.registerServer();

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) ArcaneManager.tick(p);
            ZoneManager.tick(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> ZoneManager.clear());

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.player;
            ArcaneManager.applyAttributes(p);
            ArcaneManager.refreshMark(p, true);
            ModNet.sync(p);
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((old, neu, alive) -> {
            ArcaneData d = ArcaneManager.data(neu);
            d.mana = d.maxMana();
            d.transformEnd = 0;
            ArcaneManager.applyAttributes(neu);
            ArcaneManager.refreshMark(neu, true);
            neu.setHealth(neu.getMaxHealth());
            ModNet.sync(neu);
        });

        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killed) -> {
            if (entity instanceof ServerPlayerEntity p && killed != p) {
                ArcaneData d = ArcaneManager.data(p);
                if (!d.awakened()) return;
                int xp = (int) Math.min(2500, killed.getMaxHealth() * 1.5f);
                if (killed instanceof PlayerEntity) xp = 200;
                ArcaneManager.addXp(p, xp);
                AbilityExecutor.onKill(p, killed);
                ModNet.sync(p);
            }
        });

        LootTableEvents.MODIFY.register((rm, lm, id, table, source) -> {
            String path = id.getPath();
            if (!source.isBuiltin()) return;
            if (CORE_CHESTS.contains(path)) {
                table.pool(LootPool.builder().rolls(ConstantLootNumberProvider.create(1))
                        .conditionally(RandomChanceLootCondition.builder(0.12f)).with(ItemEntry.builder(ModItems.CORE)));
                table.pool(LootPool.builder().rolls(ConstantLootNumberProvider.create(1))
                        .conditionally(RandomChanceLootCondition.builder(0.35f)).with(ItemEntry.builder(ModItems.ESSENCE)));
            } else if (path.startsWith("entities/") && !path.contains("boss_")) {
                table.pool(LootPool.builder().rolls(ConstantLootNumberProvider.create(1))
                        .conditionally(RandomChanceLootCondition.builder(0.04f)).with(ItemEntry.builder(ModItems.ESSENCE)));
            }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
                CommandManager.literal("arcane").requires(s -> s.hasPermissionLevel(2))
                        .then(CommandManager.literal("awaken").then(CommandManager.argument("classe", StringArgumentType.word())
                                .suggests((c, b) -> {
                                    for (PowerClass pc : PowerClass.values()) b.suggest(pc.id);
                                    return b.buildFuture();
                                })
                                .executes(c -> {
                                    ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                                    String n = StringArgumentType.getString(c, "classe");
                                    for (PowerClass pc : PowerClass.values()) {
                                        if (pc.id.equals(n)) {
                                            ArcaneManager.awaken(p, pc);
                                            return 1;
                                        }
                                    }
                                    c.getSource().sendError(Text.literal("Classe inválida."));
                                    return 0;
                                })))
                        .then(CommandManager.literal("level").then(CommandManager.argument("n", IntegerArgumentType.integer(1, 100)).executes(c -> {
                            ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                            ArcaneData d = ArcaneManager.data(p);
                            if (!d.awakened()) return 0;
                            int n = IntegerArgumentType.getInteger(c, "n");
                            d.level = n;
                            d.xp = 0;
                            d.points = (n - 1) * ArcaneData.POINTS_PER_LEVEL;
                            d.attrs = new int[]{1, 1, 1, 1, 1};
                            ArcaneManager.applyAttributes(p);
                            ArcaneState.dirty(p.getServer());
                            ModNet.sync(p);
                            return 1;
                        })))
                        .then(CommandManager.literal("xp").then(CommandManager.argument("n", IntegerArgumentType.integer(1)).executes(c -> {
                            ArcaneManager.addXp(c.getSource().getPlayerOrThrow(), IntegerArgumentType.getInteger(c, "n"));
                            return 1;
                        })))
                        .then(CommandManager.literal("reset").executes(c -> {
                            ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                            ArcaneData d = ArcaneManager.data(p);
                            d.classId = -1;
                            d.level = 1;
                            d.xp = 0;
                            d.points = 0;
                            d.attrs = new int[]{1, 1, 1, 1, 1};
                            p.removeStatusEffect(com.arcanelegacy.effect.ModEffects.MARK);
                            ArcaneManager.applyAttributes(p);
                            ArcaneState.dirty(p.getServer());
                            ModNet.sync(p);
                            return 1;
                        }))));
    }
}

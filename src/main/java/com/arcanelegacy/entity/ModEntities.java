package com.arcanelegacy.entity;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

import java.util.EnumMap;
import java.util.Map;

public class ModEntities {
    public static EntityType<ArcaneBoltEntity> BOLT;
    public static final Map<BossKind, EntityType<ArcaneBossEntity>> BOSSES = new EnumMap<>(BossKind.class);

    public static void register() {
        BOLT = Registry.register(Registries.ENTITY_TYPE, new Identifier("arcane_legacy", "bolt"),
                FabricEntityTypeBuilder.<ArcaneBoltEntity>create(SpawnGroup.MISC, ArcaneBoltEntity::new)
                        .dimensions(EntityDimensions.fixed(0.4f, 0.4f))
                        .trackRangeBlocks(64).trackedUpdateRate(1).forceTrackedVelocityUpdates(true).build());

        for (BossKind k : BossKind.values()) {
            FabricEntityTypeBuilder<ArcaneBossEntity> b = FabricEntityTypeBuilder.<ArcaneBossEntity>create(SpawnGroup.MONSTER,
                            (type, world) -> new ArcaneBossEntity(type, world, k))
                    .dimensions(EntityDimensions.fixed(0.6f * k.scale, 1.95f * k.scale))
                    .trackRangeBlocks(96);
            if (k.fireImmune) b.fireImmune();
            EntityType<ArcaneBossEntity> t = Registry.register(Registries.ENTITY_TYPE, new Identifier("arcane_legacy", k.entityPath()), b.build());
            BOSSES.put(k, t);
            FabricDefaultAttributeRegistry.register(t, HostileEntity.createHostileAttributes()
                    .add(EntityAttributes.GENERIC_MAX_HEALTH, k.health)
                    .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, k.damage)
                    .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.29)
                    .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48)
                    .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
                    .add(EntityAttributes.GENERIC_ARMOR, 10));
        }
    }
}

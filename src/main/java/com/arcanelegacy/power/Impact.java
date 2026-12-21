package com.arcanelegacy.power;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** O que acontece quando um projétil/raio arcano atinge algo. */
public final class Impact {
    private Impact() {}

    public static void hit(ServerWorld w, LivingEntity owner, PowerClass c, Vec3d pos, LivingEntity direct, float dmg) {
        Fx.burst(w, c, pos, 36, 0.25);
        Fx.sound(w, pos, Fx.impactSound(c), 1.0f, 1.0f);
        if (direct != null && direct.isAlive()) Combat.magic(owner, direct, dmg);
        float splash = dmg * 0.6f;
        switch (c) {
            case INFERNAL -> {
                Fx.ring(w, c, pos, 2.5, 20, 0.2);
                for (LivingEntity e : Combat.enemies(w, owner, pos, 3.0)) {
                    if (e != direct) Combat.magic(owner, e, splash);
                    e.setOnFireFor(4);
                }
                if (direct != null) direct.setOnFireFor(5);
            }
            case TEMPESTADE -> {
                Combat.strike(w, pos);
                List<LivingEntity> near = Combat.enemies(w, owner, pos, 4.5);
                int chain = 0;
                for (LivingEntity e : near) {
                    if (e == direct || chain >= 3) continue;
                    Combat.magic(owner, e, splash);
                    Fx.line(w, c, pos.add(0, 1, 0), e.getPos().add(0, 1, 0), 0.4);
                    chain++;
                }
                if (direct != null) direct.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 2));
            }
            case ABISMO -> {
                for (LivingEntity e : Combat.enemies(w, owner, pos, 2.5)) {
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 80, 0));
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 0));
                }
            }
            case GLACIAL -> {
                for (LivingEntity e : Combat.enemies(w, owner, pos, 2.8)) {
                    if (e != direct) Combat.magic(owner, e, splash * 0.7f);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 70, 2));
                    e.setFrozenTicks(e.getMinFreezeDamageTicks() + 60);
                }
            }
            case NATUREZA -> {
                if (direct != null) direct.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 100, 1));
                owner.heal(dmg * 0.15f);
            }
            case DIVINO -> {
                if (direct != null && direct.isUndead()) {
                    Combat.magic(owner, direct, dmg * 0.8f);
                    direct.setOnFireFor(6);
                }
                for (LivingEntity a : Combat.allies(w, owner, pos, 4)) a.heal(1.0f);
            }
            case COSMICO -> {
                for (LivingEntity e : Combat.enemies(w, owner, pos, 5.0)) {
                    Vec3d d = pos.subtract(e.getPos()).normalize().multiply(0.7);
                    e.addVelocity(d.x, 0.25, d.z);
                    e.velocityModified = true;
                    if (e != direct) Combat.magic(owner, e, splash * 0.5f);
                }
            }
            case SANGUINEO -> {
                owner.heal(dmg * 0.3f);
                if (direct != null) direct.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60, 1));
            }
        }
    }
}

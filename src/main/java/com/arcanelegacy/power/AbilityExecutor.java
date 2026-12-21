package com.arcanelegacy.power;

import com.arcanelegacy.entity.ArcaneBoltEntity;
import com.arcanelegacy.net.ModNet;
import com.arcanelegacy.world.ZoneManager;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.List;

/** Implementação das habilidades de todas as classes. */
public final class AbilityExecutor {
    private AbilityExecutor() {}

    public static void cast(ServerPlayerEntity p, int slot) {
        ArcaneData d = ArcaneManager.data(p);
        if (!d.awakened() || slot < 0 || slot > 4) return;
        PowerClass c = d.cls();
        Ability a = Ability.of(c, slot);
        long now = p.getWorld().getTime();
        if (d.level < a.levelReq()) {
            p.sendMessage(Text.translatable("cast.arcane_legacy.locked", a.levelReq()), true);
            return;
        }
        if (a.passive()) {
            p.sendMessage(Text.translatable("cast.arcane_legacy.passive"), true);
            return;
        }
        if (now < d.cdEnd[slot]) return;
        boolean blood = c == PowerClass.SANGUINEO && slot == 0;
        if (blood) {
            if (p.getHealth() <= 6) {
                p.sendMessage(Text.translatable("cast.arcane_legacy.nohealth"), true);
                return;
            }
        } else if (d.mana < a.mana()) {
            p.sendMessage(Text.translatable("cast.arcane_legacy.nomana"), true);
            return;
        }
        ServerWorld w = p.getServerWorld();
        float pw = (float) ArcaneManager.spellPower(p, d);
        boolean ok = switch (slot) {
            case 0 -> primary(p, w, c, pw);
            case 1 -> utility(p, d, w, c, pw);
            case 2 -> zone(p, w, c, pw, 6.0, 160, 14);
            case 4 -> ultimate(p, d, w, c, pw);
            default -> false;
        };
        if (!ok) return;
        if (!blood) d.mana -= a.mana();
        int cd = a.cooldown();
        if (ArcaneManager.isTransformed(p, d) && slot != 4) cd = (int) (cd * 0.75);
        d.cdEnd[slot] = now + cd;
        Fx.sound(w, p.getPos(), Fx.castSound(c), 1f, 1f);
        ModNet.sync(p);
    }

    // ===== helpers =====
    private static Vec3d look(ServerPlayerEntity p) {
        return p.getRotationVec(1f);
    }

    private static void bolt(ServerPlayerEntity p, ServerWorld w, PowerClass c, Vec3d dir, double speed, float dmg) {
        ArcaneBoltEntity b = new ArcaneBoltEntity(w, p, p.getEyePos().add(dir.multiply(0.6)).add(0, -0.15, 0), dir, speed, c, dmg);
        w.spawnEntity(b);
    }

    /** Ponto atingido pela mira (bloco), até {@code range}. */
    private static Vec3d aim(ServerPlayerEntity p, ServerWorld w, double range) {
        Vec3d from = p.getEyePos();
        Vec3d to = from.add(look(p).multiply(range));
        var hit = w.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
        return hit.getType() == HitResult.Type.MISS ? to : hit.getPos();
    }

    /** Raio instantâneo: atinge todos os inimigos na linha. */
    private static void ray(ServerPlayerEntity p, ServerWorld w, PowerClass c, double range, float dmg, boolean holy) {
        Vec3d from = p.getEyePos().add(0, -0.2, 0);
        Vec3d end = aim(p, w, range);
        Fx.line(w, c, from, end, 0.35);
        List<LivingEntity> all = Combat.enemies(w, p, from.add(end).multiply(0.5), from.distanceTo(end) / 2 + 2);
        for (LivingEntity e : all) {
            if (e.getBoundingBox().expand(0.6).raycast(from, end).isPresent()) {
                float dd = dmg;
                if (holy && e.isUndead()) {
                    dd *= 1.6f;
                    e.setOnFireFor(5);
                }
                Combat.magic(p, e, dd);
                Fx.burst(w, c, e.getPos().add(0, e.getHeight() / 2, 0), 18, 0.25);
                if (c == PowerClass.TEMPESTADE) {
                    Combat.strike(w, e.getPos());
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 3));
                }
            }
        }
        Fx.burst(w, c, end, 20, 0.2);
        Fx.sound(w, end, Fx.impactSound(c), 1f, 1.3f);
    }

    private static void cone(ServerPlayerEntity p, ServerWorld w, PowerClass c, double range, double halfAngleDeg, float dmg) {
        Vec3d f = look(p);
        Vec3d o = p.getEyePos();
        for (LivingEntity e : Combat.enemies(w, p, p.getPos(), range)) {
            Vec3d t = e.getPos().add(0, e.getHeight() / 2, 0).subtract(o);
            if (t.length() < 0.1) continue;
            double ang = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, t.normalize().dotProduct(f)))));
            if (ang <= halfAngleDeg) {
                Combat.magic(p, e, dmg);
                Fx.burst(w, c, e.getPos().add(0, 1, 0), 16, 0.2);
            }
        }
        // crescente visual
        for (int i = -10; i <= 10; i++) {
            double a = Math.toRadians(i * halfAngleDeg / 10.0);
            Vec3d d = new Vec3d(f.x * Math.cos(a) - f.z * Math.sin(a), f.y * 0.3, f.x * Math.sin(a) + f.z * Math.cos(a));
            for (double r = 1.5; r <= range; r += 1.0) {
                Vec3d pt = o.add(d.multiply(r)).add(0, -0.4, 0);
                w.spawnParticles(com.arcanelegacy.ModParticles.SPARK[c.ordinal()], pt.x, pt.y, pt.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
        }
    }

    // ===== Habilidade 0 =====
    private static boolean primary(ServerPlayerEntity p, ServerWorld w, PowerClass c, float pw) {
        Vec3d dir = look(p);
        switch (c) {
            case INFERNAL -> bolt(p, w, c, dir, 1.6, 7 * pw);
            case TEMPESTADE -> ray(p, w, c, 28, 8 * pw, false);
            case ABISMO -> cone(p, w, c, 5.0, 55, 8 * pw);
            case GLACIAL -> bolt(p, w, c, dir, 1.7, 6.5f * pw);
            case NATUREZA -> {
                for (int i = -1; i <= 1; i++) {
                    double a = Math.toRadians(i * 9);
                    Vec3d d = new Vec3d(dir.x * Math.cos(a) - dir.z * Math.sin(a), dir.y, dir.x * Math.sin(a) + dir.z * Math.cos(a));
                    bolt(p, w, c, d, 1.5, 4.5f * pw);
                }
            }
            case DIVINO -> ray(p, w, c, 30, 7 * pw, true);
            case COSMICO -> bolt(p, w, c, dir, 1.1, 7 * pw);
            case SANGUINEO -> {
                p.damage(p.getDamageSources().magic(), 3.0f);
                bolt(p, w, c, dir, 1.9, 12 * pw);
            }
        }
        return true;
    }

    // ===== Habilidade 1 =====
    private static boolean utility(ServerPlayerEntity p, ArcaneData d, ServerWorld w, PowerClass c, float pw) {
        Vec3d pos = p.getPos();
        switch (c) {
            case INFERNAL -> {
                Fx.ring(w, c, pos, 5, 60, 0.2);
                Fx.burst(w, c, pos.add(0, 1, 0), 150, 0.9);
                w.spawnParticles(ParticleTypes.EXPLOSION, pos.x, pos.y + 1, pos.z, 6, 2, 0.5, 2, 0);
                Fx.sound(w, pos, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.2f, 0.9f);
                for (LivingEntity e : Combat.enemies(w, p, pos, 5.5)) {
                    Combat.magic(p, e, 12 * pw);
                    e.setOnFireFor(5);
                    Vec3d k = e.getPos().subtract(pos).normalize().multiply(1.1);
                    e.addVelocity(k.x, 0.45, k.z);
                    e.velocityModified = true;
                }
            }
            case TEMPESTADE -> {
                Vec3d dir = look(p);
                Vec3d horiz = new Vec3d(dir.x, 0, dir.z).normalize();
                Vec3d start = pos;
                Combat.strike(w, start);
                for (LivingEntity e : Combat.enemies(w, p, pos.add(horiz.multiply(4)), 5)) {
                    Vec3d rel = e.getPos().subtract(pos);
                    double along = rel.dotProduct(horiz);
                    if (along > 0 && along < 9 && rel.subtract(horiz.multiply(along)).length() < 1.8) Combat.magic(p, e, 9 * pw);
                }
                p.setVelocity(horiz.x * 3.0, 0.15, horiz.z * 3.0);
                p.velocityModified = true;
                p.fallDistance = 0;
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 2));
                Fx.line(w, c, pos.add(0, 1, 0), pos.add(horiz.multiply(9)).add(0, 1, 0), 0.4);
            }
            case ABISMO -> {
                blink(p, w, c, 10);
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 40, 0, false, false));
            }
            case GLACIAL -> {
                Fx.ring(w, c, pos, 6, 70, 0.2);
                Fx.burst(w, c, pos.add(0, 1, 0), 140, 0.8);
                w.spawnParticles(ParticleTypes.SNOWFLAKE, pos.x, pos.y + 1, pos.z, 120, 3, 1, 3, 0.1);
                for (LivingEntity e : Combat.enemies(w, p, pos, 6.5)) {
                    Combat.magic(p, e, 8 * pw);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 3));
                    e.setFrozenTicks(e.getMinFreezeDamageTicks() + 100);
                }
            }
            case NATUREZA -> {
                List<LivingEntity> foes = Combat.enemies(w, p, pos, 8);
                for (LivingEntity e : foes) {
                    Combat.magic(p, e, 5 * pw);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 6));
                    for (int i = 0; i < 6; i++) {
                        Vec3d t = e.getPos().add((w.random.nextDouble() - 0.5), i * 0.25, (w.random.nextDouble() - 0.5));
                        w.spawnParticles(ParticleTypes.COMPOSTER, t.x, t.y, t.z, 4, 0.2, 0.1, 0.2, 0.0);
                    }
                }
                p.heal(2 + foes.size() * 1.5f);
                Fx.ring(w, c, pos, 8, 60, 0.1);
            }
            case DIVINO -> {
                for (LivingEntity a : Combat.allies(w, p, pos, 8)) {
                    for (StatusEffectInstance ef : new java.util.ArrayList<>(a.getStatusEffects())) {
                        if (ef.getEffectType().getCategory() == net.minecraft.entity.effect.StatusEffectCategory.HARMFUL) a.removeStatusEffect(ef.getEffectType());
                    }
                    a.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 200, 3));
                    a.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 160, 1));
                }
                for (LivingEntity e : Combat.enemies(w, p, pos, 4.5)) {
                    Vec3d k = e.getPos().subtract(pos).normalize().multiply(1.0);
                    e.addVelocity(k.x, 0.3, k.z);
                    e.velocityModified = true;
                }
                Fx.column(w, c, pos, 3, 0.8);
                Fx.ring(w, c, pos, 2, 40, 0.1);
            }
            case COSMICO -> {
                Vec3d focus = pos.add(look(p).multiply(3.5));
                for (LivingEntity e : Combat.enemies(w, p, pos, 9)) {
                    Combat.magic(p, e, 6 * pw);
                    Vec3d t = focus.subtract(e.getPos()).multiply(0.35);
                    e.addVelocity(t.x, 0.2, t.z);
                    e.velocityModified = true;
                }
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 100, 0));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 100, 2));
                Fx.ring(w, c, focus, 2.5, 40, 0.5);
                Fx.burst(w, c, focus.add(0, 1, 0), 100, 0.6);
                w.spawnParticles(ParticleTypes.REVERSE_PORTAL, focus.x, focus.y + 1, focus.z, 60, 1, 1, 1, 0.4);
            }
            case SANGUINEO -> {
                if (p.getHealth() <= 8) {
                    p.sendMessage(Text.translatable("cast.arcane_legacy.nohealth"), true);
                    return false;
                }
                float cost = Math.min(p.getMaxHealth() * 0.2f, p.getHealth() - 4);
                p.damage(p.getDamageSources().magic(), cost);
                d.mana = Math.min(d.maxMana(), d.mana + d.maxMana() * 0.4);
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 300, 1));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 300, 1));
                Fx.burst(w, c, pos.add(0, 1, 0), 120, 0.7);
                Fx.ring(w, c, pos, 2, 40, 0.2);
            }
        }
        return true;
    }

    private static void blink(ServerPlayerEntity p, ServerWorld w, PowerClass c, double dist) {
        Vec3d from = p.getPos();
        Vec3d eye = p.getEyePos();
        Vec3d to = eye.add(look(p).multiply(dist));
        var hit = w.raycast(new RaycastContext(eye, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
        Vec3d dest = hit.getType() == HitResult.Type.MISS ? to : hit.getPos().subtract(look(p).multiply(0.8));
        dest = dest.add(0, -p.getStandingEyeHeight() + (hit.getType() == HitResult.Type.MISS ? 0 : 0.2), 0);
        Fx.burst(w, c, from.add(0, 1, 0), 80, 0.5);
        Fx.line(w, c, from.add(0, 1, 0), dest.add(0, 1, 0), 0.5);
        p.requestTeleport(dest.x, dest.y, dest.z);
        p.fallDistance = 0;
        Fx.burst(w, c, dest.add(0, 1, 0), 80, 0.5);
        Fx.sound(w, dest, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
    }

    // ===== Habilidade 2 / zonas =====
    private static boolean zone(ServerPlayerEntity p, ServerWorld w, PowerClass c, float pw, double r, int ticks, double range) {
        Vec3d at = aim(p, w, range).add(0, 0.1, 0);
        ZoneManager.add(new ZoneManager.Zone(w, at, r, ticks, c, p.getUuid(), pw));
        Fx.burst(w, c, at.add(0, 0.5, 0), 60, 0.4);
        Fx.ring(w, c, at, r, 70, 0.2);
        return true;
    }

    // ===== Passiva (nível 50) ao derrotar inimigos =====
    public static void onKill(ServerPlayerEntity p, LivingEntity killed) {
        ArcaneData d = ArcaneManager.data(p);
        if (!d.awakened() || d.level < 50) return;
        PowerClass c = d.cls();
        ServerWorld w = p.getServerWorld();
        Vec3d at = killed.getPos().add(0, 1, 0);
        double max = d.maxMana();
        Fx.line(w, c, at, p.getPos().add(0, 1, 0), 0.4);
        switch (c) {
            case INFERNAL -> {
                p.heal(4);
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 100, 0));
                for (LivingEntity e : Combat.enemies(w, p, killed.getPos(), 3)) {
                    Combat.magic(p, e, 4);
                    e.setOnFireFor(3);
                }
                d.mana = Math.min(max, d.mana + max * 0.15);
            }
            case TEMPESTADE -> {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 80, 1));
                d.mana = Math.min(max, d.mana + max * 0.2);
            }
            case ABISMO -> {
                p.heal(6);
                p.setAbsorptionAmount(Math.min(12, p.getAbsorptionAmount() + 4));
                d.mana = Math.min(max, d.mana + max * 0.3);
            }
            case GLACIAL -> {
                p.setAbsorptionAmount(Math.min(14, p.getAbsorptionAmount() + 6));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 0));
                d.mana = Math.min(max, d.mana + max * 0.1);
            }
            case NATUREZA -> {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 1));
                d.mana = Math.min(max, d.mana + max * 0.15);
            }
            case DIVINO -> {
                for (LivingEntity a : Combat.allies(w, p, p.getPos(), 8)) a.heal(4);
                d.mana = Math.min(max, d.mana + max * 0.15);
            }
            case COSMICO -> d.mana = Math.min(max, d.mana + max * 0.4);
            case SANGUINEO -> {
                p.heal(10);
                d.mana = Math.min(max, d.mana + max * 0.1);
            }
        }
        Fx.burst(w, c, p.getPos().add(0, 1, 0), 30, 0.3);
    }

    // ===== Ultimate (nível 100) =====
    private static boolean ultimate(ServerPlayerEntity p, ArcaneData d, ServerWorld w, PowerClass c, float pw) {
        Vec3d pos = p.getPos();
        ArcaneManager.startTransform(p, d, 4, 600);
        Fx.sound(w, pos, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 1.5f, 1.2f);
        Fx.column(w, c, pos, 14, 0.8);
        switch (c) {
            case INFERNAL -> {
                for (int i = 0; i < 28; i++) {
                    final int k = i;
                    ZoneManager.later(10 + i * 4, () -> {
                        if (!p.isAlive()) return;
                        Vec3d t = p.getPos().add((w.random.nextDouble() - 0.5) * 22, 0, (w.random.nextDouble() - 0.5) * 22);
                        Fx.ring(w, c, t, 2, 16, 0.1);
                        ArcaneBoltEntity b = new ArcaneBoltEntity(w, p, t.add(0, 26, 0), new Vec3d(0, -1, 0), 1.6, c, 16 * pw);
                        b.maxLife = 40;
                        w.spawnEntity(b);
                    });
                }
            }
            case TEMPESTADE -> {
                for (int i = 0; i < 16; i++) {
                    ZoneManager.later(8 + i * 6, () -> {
                        List<LivingEntity> foes = Combat.enemies(w, p, p.getPos(), 18);
                        Vec3d t = foes.isEmpty() ? p.getPos().add((w.random.nextDouble() - 0.5) * 16, 0, (w.random.nextDouble() - 0.5) * 16)
                                : foes.get(w.random.nextInt(foes.size())).getPos();
                        Combat.strike(w, t);
                        Fx.burst(w, c, t.add(0, 1, 0), 40, 0.5);
                        for (LivingEntity e : Combat.enemies(w, p, t, 3.5)) Combat.magic(p, e, 15 * pw);
                    });
                }
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 600, 3));
            }
            case ABISMO -> {
                ZoneManager.add(new ZoneManager.Zone(w, pos, 14, 240, c, p.getUuid(), 2.2f * pw));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 600, 0));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 100, 0, false, false));
            }
            case GLACIAL -> {
                List<LivingEntity> foes = Combat.enemies(w, p, pos, 14);
                for (LivingEntity e : foes) {
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 110, 6));
                    e.setFrozenTicks(e.getMinFreezeDamageTicks() + 200);
                }
                ZoneManager.add(new ZoneManager.Zone(w, pos, 14, 200, c, p.getUuid(), 1.6f * pw));
                ZoneManager.later(100, () -> {
                    for (LivingEntity e : Combat.enemies(w, p, p.getPos(), 16)) {
                        Combat.magic(p, e, 25 * pw);
                        Fx.burst(w, c, e.getPos().add(0, 1, 0), 40, 0.5);
                    }
                    Fx.sound(w, p.getPos(), SoundEvents.BLOCK_GLASS_BREAK, 2f, 0.6f);
                });
            }
            case NATUREZA -> {
                for (int i = 0; i < 2; i++) {
                    IronGolemEntity g = EntityType.IRON_GOLEM.create(w);
                    if (g != null) {
                        g.refreshPositionAndAngles(pos.x + (i * 4 - 2), pos.y, pos.z + 2, 0, 0);
                        g.setPlayerCreated(true);
                        w.spawnEntity(g);
                        Fx.burst(w, c, g.getPos().add(0, 1.5, 0), 40, 0.4);
                    }
                }
                for (int i = 0; i < 4; i++) {
                    WolfEntity wolf = EntityType.WOLF.create(w);
                    if (wolf != null) {
                        wolf.refreshPositionAndAngles(pos.x + w.random.nextInt(5) - 2, pos.y, pos.z + w.random.nextInt(5) - 2, 0, 0);
                        wolf.setTamed(true);
                        wolf.setOwner(p);
                        wolf.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 600, 2));
                        w.spawnEntity(wolf);
                    }
                }
                ZoneManager.add(new ZoneManager.Zone(w, pos, 12, 240, c, p.getUuid(), 2.0f * pw));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 200, 2));
            }
            case DIVINO -> {
                p.heal(p.getMaxHealth());
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 600, 4));
                ZoneManager.add(new ZoneManager.Zone(w, pos, 12, 240, c, p.getUuid(), 2.0f * pw));
                for (int i = 0; i < 8; i++) {
                    ZoneManager.later(10 + i * 8, () -> {
                        List<LivingEntity> foes = Combat.enemies(w, p, p.getPos(), 18);
                        if (foes.isEmpty()) return;
                        LivingEntity t = foes.get(w.random.nextInt(foes.size()));
                        Fx.column(w, c, t.getPos(), 12, 0.4);
                        Combat.magic(p, t, (t.isUndead() ? 30 : 18) * pw);
                        Fx.burst(w, c, t.getPos().add(0, 1, 0), 50, 0.5);
                    });
                }
            }
            case COSMICO -> {
                ZoneManager.add(new ZoneManager.Zone(w, pos.add(look(p).multiply(6)), 16, 180, c, p.getUuid(), 2.0f * pw));
                Vec3d center = pos.add(look(p).multiply(6));
                ZoneManager.later(180, () -> {
                    Fx.burst(w, c, center.add(0, 1, 0), 300, 1.4);
                    w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 1, center.z, 3, 2, 1, 2, 0);
                    Fx.sound(w, center, SoundEvents.ENTITY_GENERIC_EXPLODE, 3f, 0.5f);
                    for (LivingEntity e : Combat.enemies(w, p, center, 16)) Combat.magic(p, e, 40 * pw);
                });
            }
            case SANGUINEO -> {
                p.damage(p.getDamageSources().magic(), Math.min(p.getMaxHealth() * 0.25f, p.getHealth() - 4));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 600, 3));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 600, 4));
                d.mana = Math.min(d.maxMana(), d.mana + d.maxMana() * 0.25);
                ZoneManager.add(new ZoneManager.Zone(w, pos, 12, 240, c, p.getUuid(), 2.5f * pw));
            }
        }
        return true;
    }
}

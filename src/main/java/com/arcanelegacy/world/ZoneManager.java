package com.arcanelegacy.world;

import com.arcanelegacy.power.Combat;
import com.arcanelegacy.power.Fx;
import com.arcanelegacy.power.PowerClass;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/** Zonas de efeito (domínios, campos, singularidades) e agendador de tarefas por tick. */
public final class ZoneManager {
    private ZoneManager() {}

    public static final class Zone {
        final ServerWorld world;
        final Vec3d pos;
        final double radius;
        int ticksLeft;
        final PowerClass cls;
        final UUID owner;
        final float power;
        int age = 0;

        public Zone(ServerWorld world, Vec3d pos, double radius, int ticks, PowerClass cls, UUID owner, float power) {
            this.world = world;
            this.pos = pos;
            this.radius = radius;
            this.ticksLeft = ticks;
            this.cls = cls;
            this.owner = owner;
            this.power = power;
        }
    }

    private record Task(long runAt, Runnable run) {}

    private static final List<Zone> ZONES = new ArrayList<>();
    private static final List<Task> TASKS = new ArrayList<>();
    private static long now = 0;

    public static void add(Zone z) {
        ZONES.add(z);
    }

    public static void later(int delay, Runnable r) {
        TASKS.add(new Task(now + Math.max(1, delay), r));
    }

    public static void clear() {
        ZONES.clear();
        TASKS.clear();
    }

    public static void tick(MinecraftServer server) {
        now++;
        if (!TASKS.isEmpty()) {
            List<Task> due = new ArrayList<>();
            for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
                Task t = it.next();
                if (t.runAt <= now) {
                    due.add(t);
                    it.remove();
                }
            }
            for (Task t : due) {
                try {
                    t.run.run();
                } catch (Exception ignored) {
                }
            }
        }
        for (Iterator<Zone> it = ZONES.iterator(); it.hasNext(); ) {
            Zone z = it.next();
            z.ticksLeft--;
            z.age++;
            if (z.ticksLeft <= 0) {
                Fx.burst(z.world, z.cls, z.pos.add(0, 0.5, 0), 24, 0.25);
                it.remove();
                continue;
            }
            if (z.age % 10 == 0) {
                try {
                    pulse(z);
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static void pulse(Zone z) {
        ServerWorld w = z.world;
        PowerClass c = z.cls;
        Entity oe = w.getEntity(z.owner);
        LivingEntity owner = oe instanceof LivingEntity l ? l : null;
        if (owner == null || !owner.isAlive()) {
            z.ticksLeft = 0;
            return;
        }
        float pw = z.power;
        List<LivingEntity> foes = Combat.enemies(w, owner, z.pos, z.radius);
        List<LivingEntity> friends = Combat.allies(w, owner, z.pos, z.radius);
        friends.removeIf(f -> f.getPos().squaredDistanceTo(z.pos) > z.radius * z.radius);
        boolean even = (z.age % 20) == 0;

        // Visual: anel + faíscas ascendentes
        Fx.ring(w, c, z.pos.add(0, 0.15, 0), z.radius, (int) (z.radius * 7), 0);
        Fx.ring(w, c, z.pos.add(0, 0.15, 0), z.radius * 0.55, (int) (z.radius * 4), 0);
        for (int i = 0; i < 8; i++) {
            double a = w.random.nextDouble() * Math.PI * 2, r = Math.sqrt(w.random.nextDouble()) * z.radius;
            Vec3d p = z.pos.add(Math.cos(a) * r, 0.2 + w.random.nextDouble() * 1.5, Math.sin(a) * r);
            Fx.spark(w, c, p, 1, 0.1, 0.03);
        }

        switch (c) {
            case INFERNAL -> {
                for (LivingEntity e : foes) {
                    Combat.magic(owner, e, 3.0f * pw);
                    e.setOnFireFor(3);
                }
                w.spawnParticles(ParticleTypes.FLAME, z.pos.x, z.pos.y + 0.3, z.pos.z, 20, z.radius * 0.5, 0.2, z.radius * 0.5, 0.04);
                w.spawnParticles(ParticleTypes.LAVA, z.pos.x, z.pos.y + 0.3, z.pos.z, 4, z.radius * 0.5, 0.2, z.radius * 0.5, 0.0);
            }
            case TEMPESTADE -> {
                if (even && !foes.isEmpty()) {
                    LivingEntity t = foes.get(w.random.nextInt(foes.size()));
                    Combat.strike(w, t.getPos());
                    Combat.magic(owner, t, 9.0f * pw);
                    Fx.burst(w, c, t.getPos().add(0, 1, 0), 20, 0.3);
                }
                owner.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 30, 1, true, false, true));
                w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, z.pos.x, z.pos.y + 1, z.pos.z, 20, z.radius * 0.5, 1.0, z.radius * 0.5, 0.2);
            }
            case ABISMO -> {
                for (LivingEntity e : foes) {
                    Combat.magic(owner, e, 1.5f * pw);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 60, 1));
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 1));
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 60, 0));
                    if (e instanceof MobEntity m) m.setTarget(null);
                }
                w.spawnParticles(ParticleTypes.SQUID_INK, z.pos.x, z.pos.y + 0.6, z.pos.z, 10, z.radius * 0.5, 0.5, z.radius * 0.5, 0.02);
                w.spawnParticles(ParticleTypes.PORTAL, z.pos.x, z.pos.y + 1, z.pos.z, 25, z.radius * 0.5, 1.0, z.radius * 0.5, 0.5);
            }
            case GLACIAL -> {
                for (LivingEntity e : foes) {
                    Combat.magic(owner, e, 1.5f * pw);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 50, 2));
                    e.setFrozenTicks(Math.min(e.getMinFreezeDamageTicks() + 40, e.getFrozenTicks() + 30));
                }
                for (LivingEntity f : friends) f.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 30, 1, true, false, true));
                w.spawnParticles(ParticleTypes.SNOWFLAKE, z.pos.x, z.pos.y + 1, z.pos.z, 30, z.radius * 0.5, 1.0, z.radius * 0.5, 0.02);
            }
            case NATUREZA -> {
                for (LivingEntity e : foes) {
                    Combat.magic(owner, e, 1.0f * pw);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 40, 1));
                }
                for (LivingEntity f : friends) {
                    f.heal(1.5f * pw);
                    f.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 40, 0, true, false, true));
                }
                w.spawnParticles(ParticleTypes.HAPPY_VILLAGER, z.pos.x, z.pos.y + 0.8, z.pos.z, 14, z.radius * 0.5, 0.8, z.radius * 0.5, 0.0);
            }
            case DIVINO -> {
                for (LivingEntity e : foes) {
                    if (e.isUndead()) {
                        Combat.magic(owner, e, 6.0f * pw);
                        e.setOnFireFor(4);
                    } else {
                        Combat.magic(owner, e, 1.5f * pw);
                    }
                }
                for (LivingEntity f : friends) f.heal(2.0f * pw);
                w.spawnParticles(ParticleTypes.END_ROD, z.pos.x, z.pos.y + 1, z.pos.z, 16, z.radius * 0.5, 1.2, z.radius * 0.5, 0.02);
            }
            case COSMICO -> {
                for (LivingEntity e : foes) {
                    Vec3d d = z.pos.subtract(e.getPos());
                    Vec3d pull = new Vec3d(d.x, 0, d.z).normalize().multiply(0.35 * Math.min(1.0, 0.4 + pw * 0.3));
                    e.addVelocity(pull.x, 0.06, pull.z);
                    e.velocityModified = true;
                    Combat.magic(owner, e, 2.0f * pw);
                }
                w.spawnParticles(ParticleTypes.REVERSE_PORTAL, z.pos.x, z.pos.y + 1, z.pos.z, 30, z.radius * 0.5, 1.0, z.radius * 0.5, 0.1);
                w.spawnParticles(ParticleTypes.ENCHANT, z.pos.x, z.pos.y + 1.5, z.pos.z, 24, z.radius * 0.5, 1.0, z.radius * 0.5, 0.5);
            }
            case SANGUINEO -> {
                int n = 0;
                for (LivingEntity e : foes) {
                    if (Combat.magic(owner, e, 2.0f * pw)) n++;
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 40, 0));
                }
                if (n > 0) owner.heal(0.8f * n * pw);
                w.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, z.pos.x, z.pos.y + 1, z.pos.z, 8, z.radius * 0.4, 0.8, z.radius * 0.4, 0.0);
                w.spawnParticles(ParticleTypes.CRIMSON_SPORE, z.pos.x, z.pos.y + 1, z.pos.z, 25, z.radius * 0.5, 1.0, z.radius * 0.5, 0.02);
            }
        }
    }
}

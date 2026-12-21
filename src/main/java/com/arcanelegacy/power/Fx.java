package com.arcanelegacy.power;

import com.arcanelegacy.ModParticles;
import net.minecraft.particle.DustColorTransitionParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

/** Efeitos visuais e sonoros server-side (vistos por todos os jogadores próximos). */
public final class Fx {
    private Fx() {}

    public static void spark(ServerWorld w, PowerClass c, Vec3d p, int n, double spread, double speed) {
        w.spawnParticles(ModParticles.SPARK[c.ordinal()], p.x, p.y, p.z, n, spread, spread, spread, speed);
    }

    public static void dust(ServerWorld w, PowerClass c, Vec3d p, int n, double spread, float size) {
        w.spawnParticles(new DustParticleEffect(c.rgb(), size), p.x, p.y, p.z, n, spread, spread, spread, 0.02);
    }

    public static void dust2(ServerWorld w, PowerClass c, Vec3d p, int n, double spread, float size) {
        w.spawnParticles(new DustColorTransitionParticleEffect(c.rgb(), c.accentRgb(), size), p.x, p.y, p.z, n, spread, spread, spread, 0.02);
    }

    public static void particle(ServerWorld w, ParticleEffect e, Vec3d p, int n, double spread, double speed) {
        w.spawnParticles(e, p.x, p.y, p.z, n, spread, spread, spread, speed);
    }

    /** Anel horizontal de partículas. */
    public static void ring(ServerWorld w, PowerClass c, Vec3d center, double radius, int points, double y) {
        for (int i = 0; i < points; i++) {
            double a = (Math.PI * 2 * i) / points;
            Vec3d p = center.add(Math.cos(a) * radius, y, Math.sin(a) * radius);
            w.spawnParticles(ModParticles.SPARK[c.ordinal()], p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.01);
            if ((i & 1) == 0) w.spawnParticles(new DustParticleEffect(c.rgb(), 1.2f), p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    /** Explosão esférica de faíscas. */
    public static void burst(ServerWorld w, PowerClass c, Vec3d p, int n, double speed) {
        w.spawnParticles(ModParticles.SPARK[c.ordinal()], p.x, p.y, p.z, n, 0.15, 0.15, 0.15, speed);
        w.spawnParticles(new DustColorTransitionParticleEffect(c.rgb(), c.accentRgb(), 1.6f), p.x, p.y, p.z, n / 2, 0.3, 0.3, 0.3, speed * 0.4);
    }

    /** Coluna de luz. */
    public static void column(ServerWorld w, PowerClass c, Vec3d base, double height, double radius) {
        for (double y = 0; y < height; y += 0.35) {
            w.spawnParticles(ModParticles.SPARK[c.ordinal()], base.x, base.y + y, base.z, 2, radius, 0.05, radius, 0.0);
        }
    }

    /** Linha de partículas entre dois pontos. */
    public static void line(ServerWorld w, PowerClass c, Vec3d a, Vec3d b, double step) {
        Vec3d d = b.subtract(a);
        double len = d.length();
        if (len < 0.01) return;
        Vec3d s = d.multiply(step / len);
        Vec3d p = a;
        for (double t = 0; t < len; t += step) {
            w.spawnParticles(ModParticles.SPARK[c.ordinal()], p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
            w.spawnParticles(new DustParticleEffect(c.rgb(), 1.0f), p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
            p = p.add(s);
        }
    }

    public static void sound(ServerWorld w, Vec3d p, SoundEvent s, float vol, float pitch) {
        w.playSound(null, p.x, p.y, p.z, s, SoundCategory.PLAYERS, vol, pitch);
    }

    public static SoundEvent castSound(PowerClass c) {
        return switch (c) {
            case INFERNAL -> SoundEvents.ITEM_FIRECHARGE_USE;
            case TEMPESTADE -> SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER;
            case ABISMO -> SoundEvents.ENTITY_ENDERMAN_TELEPORT;
            case GLACIAL -> SoundEvents.BLOCK_GLASS_BREAK;
            case NATUREZA -> SoundEvents.BLOCK_AZALEA_LEAVES_BREAK;
            case DIVINO -> SoundEvents.BLOCK_BEACON_ACTIVATE;
            case COSMICO -> SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE;
            case SANGUINEO -> SoundEvents.ENTITY_WITHER_SHOOT;
        };
    }

    public static SoundEvent impactSound(PowerClass c) {
        return switch (c) {
            case INFERNAL -> SoundEvents.ENTITY_GENERIC_EXPLODE;
            case TEMPESTADE -> SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT;
            case ABISMO -> SoundEvents.ENTITY_PHANTOM_BITE;
            case GLACIAL -> SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK;
            case NATUREZA -> SoundEvents.BLOCK_GRASS_BREAK;
            case DIVINO -> SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK;
            case COSMICO -> SoundEvents.ENTITY_ENDER_EYE_DEATH;
            case SANGUINEO -> SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP;
        };
    }
}

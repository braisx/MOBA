package com.arcanelegacy.power;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Utilidades de combate: alvos, aliados, dano mágico. */
public final class Combat {
    private Combat() {}

    /** Verdadeiro se {@code t} pode ser atingido por magias de {@code owner}. */
    public static boolean isEnemy(LivingEntity owner, LivingEntity t) {
        if (t == owner || !t.isAlive() || t.isSpectator() || t instanceof ArmorStandEntity) return false;
        if (owner instanceof PlayerEntity) {
            if (t instanceof PlayerEntity) {
                return t.getServer() != null && t.getServer().isPvpEnabled() && !((PlayerEntity) t).isCreative();
            }
            if (t instanceof MerchantEntity) return false;
            if (t instanceof TameableEntity te && owner.getUuid().equals(te.getOwnerUuid())) return false;
            if (t instanceof IronGolemEntity g && g.isPlayerCreated()) return false;
            return true;
        }
        // dono é um monstro (chefe): ataca jogadores e seus aliados
        if (t instanceof PlayerEntity p) return !p.isCreative();
        if (t instanceof TameableEntity te) return te.getOwnerUuid() != null;
        if (t instanceof IronGolemEntity g) return g.isPlayerCreated();
        return false;
    }

    public static List<LivingEntity> enemies(ServerWorld w, LivingEntity owner, Vec3d c, double r) {
        Box box = new Box(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r);
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, box, x -> true)) {
            if (isEnemy(owner, e) && e.getPos().squaredDistanceTo(c) <= r * r + 1.5) out.add(e);
        }
        return out;
    }

    /** Aliados: o próprio dono e jogadores próximos (quando o dono é jogador). */
    public static List<LivingEntity> allies(ServerWorld w, LivingEntity owner, Vec3d c, double r) {
        List<LivingEntity> out = new ArrayList<>();
        if (owner == null) return out;
        out.add(owner);
        if (owner instanceof PlayerEntity) {
            for (PlayerEntity p : w.getPlayers(pl -> pl != owner && pl.isAlive() && !pl.isSpectator() && pl.getPos().squaredDistanceTo(c) <= r * r)) {
                out.add(p);
            }
        }
        return out;
    }

    /** Dano mágico que ignora frames de invulnerabilidade (para efeitos contínuos). */
    public static boolean magic(LivingEntity owner, LivingEntity target, float amount) {
        if (amount <= 0) return false;
        target.timeUntilRegen = 0;
        return target.damage(owner.getDamageSources().indirectMagic(owner, owner), amount);
    }

    public static void strike(ServerWorld w, Vec3d pos) {
        LightningEntity b = EntityType.LIGHTNING_BOLT.create(w);
        if (b == null) return;
        b.refreshPositionAfterTeleport(pos.x, pos.y, pos.z);
        b.setCosmetic(true);
        w.spawnEntity(b);
    }
}

package com.arcanelegacy.entity;

import com.arcanelegacy.power.ArcaneManager;
import com.arcanelegacy.power.Combat;
import com.arcanelegacy.power.Fx;
import com.arcanelegacy.power.PowerClass;
import com.arcanelegacy.world.ZoneManager;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/** Chefe arcano com 3 fases e ataques próprios por tipo. */
public class ArcaneBossEntity extends HostileEntity {
    public final BossKind kind;
    private final ServerBossBar bossBar;
    private int phase = 1;
    private int specialCd = 60;

    public ArcaneBossEntity(EntityType<? extends HostileEntity> type, World world, BossKind kind) {
        super(type, world);
        this.kind = kind;
        this.experiencePoints = 500;
        this.bossBar = new ServerBossBar(Text.translatable("entity.arcane_legacy." + kind.entityPath()), kind.barColor, BossBar.Style.NOTCHED_10);
        this.bossBar.setDarkenSky(false);
        setPersistent();
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.add(5, new WanderAroundFarGoal(this, 0.8));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 24.0f));
        goalSelector.add(7, new LookAroundGoal(this));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    protected float getActiveEyeHeight(EntityPose pose, EntityDimensions dims) {
        return dims.height * 0.9f;
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity p) {
        super.onStartedTrackingBy(p);
        bossBar.addPlayer(p);
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity p) {
        super.onStoppedTrackingBy(p);
        bossBar.removePlayer(p);
    }

    @Override
    public boolean canImmediatelyDespawn(double d) {
        return false;
    }

    @Override
    protected int getXpToDrop() {
        return 500;
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        bossBar.setPercent(getHealth() / getMaxHealth());
        if (!(getWorld() instanceof ServerWorld sw)) return;

        float frac = getHealth() / getMaxHealth();
        int np = frac > 0.66f ? 1 : frac > 0.33f ? 2 : 3;
        if (np != phase) {
            phase = np;
            phaseShift(sw);
        }

        if (age % 4 == 0) {
            Vec3d c = getPos().add(0, getHeight() * 0.5, 0);
            Fx.spark(sw, kind.cls, c, 3, getWidth() * 0.5, 0.02);
            if (age % 20 == 0) Fx.ring(sw, kind.cls, getPos(), getWidth() * 1.4, 24, 0.1);
        }

        LivingEntity t = getTarget();
        if (t == null || !t.isAlive()) return;
        if (--specialCd <= 0) {
            special(sw, t);
            specialCd = Math.max(25, 95 - phase * 20) + random.nextInt(12);
        }
    }

    private void phaseShift(ServerWorld w) {
        Fx.burst(w, kind.cls, getPos().add(0, getHeight() * 0.5, 0), 120, 0.9);
        Fx.ring(w, kind.cls, getPos(), 9, 60, 0.2);
        Fx.sound(w, getPos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 3f, 0.7f);
        for (LivingEntity e : Combat.enemies(w, this, getPos(), 10)) {
            Vec3d d = e.getPos().subtract(getPos()).normalize().multiply(1.4);
            e.addVelocity(d.x, 0.5, d.z);
            e.velocityModified = true;
            Combat.magic(this, e, 8);
        }
        heal(getMaxHealth() * 0.03f);
        if (phase == 2) addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 600, 0, false, false));
        if (phase == 3) addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 600, 1, false, false));
        for (PlayerEntity p : w.getPlayers(pl -> pl.squaredDistanceTo(this) < 48 * 48)) {
            p.sendMessage(Text.translatable("boss.arcane_legacy.phase", phase).formatted(Formatting.BOLD, Formatting.LIGHT_PURPLE), true);
        }
    }

    // ===== ataques =====
    private void volley(ServerWorld w, LivingEntity t, PowerClass c, int count, double spreadDeg, float dmg) {
        Vec3d from = getEyePos();
        Vec3d dir = t.getEyePos().subtract(from).normalize();
        for (int i = 0; i < count; i++) {
            double off = count == 1 ? 0 : (i - (count - 1) / 2.0) * Math.toRadians(spreadDeg);
            Vec3d d = new Vec3d(dir.x * Math.cos(off) - dir.z * Math.sin(off), dir.y, dir.x * Math.sin(off) + dir.z * Math.cos(off));
            ArcaneBoltEntity b = new ArcaneBoltEntity(w, this, from, d, 1.1, c, dmg);
            b.maxLife = 90;
            w.spawnEntity(b);
        }
        Fx.sound(w, getPos(), Fx.castSound(c), 1.5f, 0.8f);
    }

    private void zone(ServerWorld w, Vec3d pos, double r, int ticks, PowerClass c, float power) {
        Fx.ring(w, c, pos, r, 40, 0.2);
        ZoneManager.add(new ZoneManager.Zone(w, pos, r, ticks, c, getUuid(), power));
    }

    private void meteors(ServerWorld w, Vec3d center, PowerClass c, int n, float dmg) {
        for (int i = 0; i < n; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = 1 + random.nextDouble() * 6;
            Vec3d ground = center.add(Math.cos(a) * r, 0, Math.sin(a) * r);
            Fx.ring(w, c, ground, 1.6, 14, 0.1);
            ZoneManager.later(18 + i * 5, () -> {
                if (!isAlive()) return;
                ArcaneBoltEntity b = new ArcaneBoltEntity(w, this, ground.add(0, 22, 0), new Vec3d(0, -1, 0), 1.5, c, dmg);
                b.maxLife = 40;
                w.spawnEntity(b);
            });
        }
    }

    private void nova(ServerWorld w, PowerClass c, double r, float dmg, boolean lift) {
        Fx.ring(w, c, getPos(), r, 70, 0.2);
        Fx.burst(w, c, getPos().add(0, 1, 0), 80, 0.7);
        Fx.sound(w, getPos(), Fx.impactSound(c), 2f, 0.6f);
        for (LivingEntity e : Combat.enemies(w, this, getPos(), r)) {
            Combat.magic(this, e, dmg);
            Vec3d d = e.getPos().subtract(getPos()).normalize().multiply(0.9);
            e.addVelocity(d.x, lift ? 0.8 : 0.3, d.z);
            e.velocityModified = true;
            if (c == PowerClass.GLACIAL) e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 2));
        }
    }

    private void special(ServerWorld w, LivingEntity t) {
        float d = (float) kind.damage * 0.45f;
        PowerClass c = kind.cls;
        switch (kind) {
            case GUARDIAO -> {
                if (phase == 1) volley(w, t, c, 3, 12, d);
                else if (phase == 2) {
                    if (random.nextBoolean()) volley(w, t, c, 5, 10, d);
                    else zone(w, t.getPos(), 4, 120, c, 1.5f);
                } else {
                    meteors(w, t.getPos(), c, 7, d * 1.4f);
                    volley(w, t, c, 3, 14, d);
                }
            }
            case REI -> {
                if (phase == 1) volley(w, t, c, 3, 10, d);
                else if (phase == 2) {
                    if (random.nextBoolean()) nova(w, c, 8, d, false);
                    else zone(w, t.getPos(), 5, 140, c, 1.4f);
                } else {
                    zone(w, getPos(), 10, 160, c, 1.6f);
                    volley(w, t, c, 5, 9, d);
                }
            }
            case DRAGAO -> {
                if (phase == 1) volley(w, t, c, 3, 11, d);
                else if (phase == 2) {
                    Vec3d back = t.getPos().subtract(t.getRotationVec(1).multiply(2.5, 0, 2.5));
                    Fx.burst(w, c, getPos().add(0, 2, 0), 40, 0.4);
                    requestTeleport(back.x, t.getY(), back.z);
                    Fx.burst(w, c, getPos().add(0, 2, 0), 40, 0.4);
                    Combat.magic(this, t, d * 1.6f);
                    t.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 100, 0));
                } else {
                    zone(w, t.getPos(), 6, 140, c, 1.6f);
                    volley(w, t, c, 5, 10, d);
                }
            }
            case TITA -> {
                if (phase == 1) {
                    for (LivingEntity e : Combat.enemies(w, this, getPos(), 18)) {
                        Vec3d p = getPos().subtract(e.getPos()).normalize().multiply(0.9);
                        e.addVelocity(p.x, 0.2, p.z);
                        e.velocityModified = true;
                    }
                    volley(w, t, c, 2, 8, d);
                } else if (phase == 2) nova(w, c, 9, d * 1.3f, true);
                else {
                    zone(w, getPos(), 12, 160, c, 1.5f);
                    volley(w, t, c, 5, 9, d);
                }
            }
            case DEVORADOR -> {
                PowerClass rc = PowerClass.values()[random.nextInt(8)];
                volley(w, t, rc, phase == 1 ? 3 : 5, 10, d);
                if (phase >= 2) heal(getMaxHealth() * 0.01f);
                if (phase == 3 && random.nextInt(3) == 0) zone(w, t.getPos(), 5, 120, PowerClass.values()[random.nextInt(8)], 1.4f);
                if (phase >= 2 && random.nextInt(4) == 0) nova(w, rc, 8, d, true);
            }
        }
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (getWorld() instanceof ServerWorld w) {
            Fx.burst(w, kind.cls, getPos().add(0, getHeight() * 0.5, 0), 300, 1.2);
            Fx.column(w, kind.cls, getPos(), 14, 0.6);
            Fx.sound(w, getPos(), SoundEvents.ENTITY_WITHER_DEATH, 3f, 0.6f);
            bossBar.clearPlayers();
            for (ServerPlayerEntity p : w.getPlayers(pl -> pl.squaredDistanceTo(this) < 64 * 64)) {
                ArcaneManager.addXp(p, kind.xp);
                p.sendMessage(Text.translatable("boss.arcane_legacy.defeated", Text.translatable("entity.arcane_legacy." + kind.entityPath())).formatted(Formatting.GOLD), false);
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_WITHER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.ENTITY_WITHER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_WITHER_DEATH;
    }
}

package com.arcanelegacy.entity;

import com.arcanelegacy.ModParticles;
import com.arcanelegacy.power.Fx;
import com.arcanelegacy.power.Impact;
import com.arcanelegacy.power.PowerClass;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Projétil mágico genérico; o visual é todo feito por partículas coloridas da classe. */
public class ArcaneBoltEntity extends ProjectileEntity {
    private static final TrackedData<Integer> CLS = DataTracker.registerData(ArcaneBoltEntity.class, TrackedDataHandlerRegistry.INTEGER);
    public float damage = 6f;
    private int life = 0;
    public int maxLife = 70;

    public ArcaneBoltEntity(EntityType<? extends ArcaneBoltEntity> type, World world) {
        super(type, world);
    }

    public ArcaneBoltEntity(World world, LivingEntity owner, Vec3d from, Vec3d dir, double speed, PowerClass cls, float damage) {
        this(ModEntities.BOLT, world);
        setOwner(owner);
        setPosition(from);
        setVelocity(dir.normalize().multiply(speed));
        setCls(cls);
        this.damage = damage;
    }

    @Override
    protected void initDataTracker() {
        dataTracker.startTracking(CLS, 0);
    }

    public void setCls(PowerClass c) {
        dataTracker.set(CLS, c.ordinal());
    }

    public PowerClass getCls() {
        PowerClass c = PowerClass.byId(dataTracker.get(CLS));
        return c == null ? PowerClass.ABISMO : c;
    }

    @Override
    public boolean hasNoGravity() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3d vel = getVelocity();
        HitResult hit = ProjectileUtil.getCollision(this, this::canHit);
        if (hit.getType() != HitResult.Type.MISS) {
            onCollision(hit);
            if (isRemoved()) return;
        }
        Vec3d start = getPos();
        setPosition(start.add(vel));
        if (getWorld().isClient) {
            PowerClass c = getCls();
            for (int i = 0; i < 3; i++) {
                Vec3d p = start.add(vel.multiply(i / 3.0));
                getWorld().addParticle(ModParticles.SPARK[c.ordinal()], p.x, p.y, p.z, 0, 0, 0);
            }
            getWorld().addParticle(ModParticles.SPARK[c.ordinal()], getX(), getY(), getZ(), random.nextGaussian() * 0.02, random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
        } else if (++life > maxLife) {
            discard();
        }
    }

    @Override
    protected void onEntityHit(EntityHitResult r) {
        if (getWorld() instanceof ServerWorld sw && getOwner() instanceof LivingEntity o && r.getEntity() instanceof LivingEntity t) {
            if (!com.arcanelegacy.power.Combat.isEnemy(o, t)) return;
            Impact.hit(sw, o, getCls(), r.getPos(), t, damage);
            discard();
        }
    }

    @Override
    protected void onBlockHit(BlockHitResult r) {
        if (getWorld() instanceof ServerWorld sw && getOwner() instanceof LivingEntity o) {
            Impact.hit(sw, o, getCls(), r.getPos(), null, damage * 0.5f);
        }
        discard();
    }

    @Override
    protected boolean canHit(net.minecraft.entity.Entity e) {
        if (getOwner() instanceof LivingEntity o && e instanceof LivingEntity t) return super.canHit(e) && com.arcanelegacy.power.Combat.isEnemy(o, t);
        return super.canHit(e);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("Cls", getCls().ordinal());
        nbt.putFloat("Dmg", damage);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        dataTracker.set(CLS, nbt.getInt("Cls"));
        damage = nbt.getFloat("Dmg");
    }
}

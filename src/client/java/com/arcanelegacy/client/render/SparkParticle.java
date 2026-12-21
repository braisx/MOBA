package com.arcanelegacy.client.render;

import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.world.ClientWorld;

/** Faísca luminosa tingida pela cor da classe. */
public class SparkParticle extends SpriteBillboardParticle {
    private final float baseScale;

    public SparkParticle(ClientWorld world, double x, double y, double z, double vx, double vy, double vz, SpriteProvider sp, int color) {
        super(world, x, y, z);
        this.velocityX = vx + (random.nextDouble() - 0.5) * 0.02;
        this.velocityY = vy + (random.nextDouble() - 0.3) * 0.02;
        this.velocityZ = vz + (random.nextDouble() - 0.5) * 0.02;
        this.maxAge = 14 + random.nextInt(14);
        this.baseScale = 0.1f + random.nextFloat() * 0.1f;
        this.scale = baseScale;
        this.collidesWithWorld = false;
        this.gravityStrength = -0.002f;
        float br = 0.85f + random.nextFloat() * 0.15f;
        setColor(((color >> 16) & 255) / 255f * br, ((color >> 8) & 255) / 255f * br, (color & 255) / 255f * br);
        setSprite(sp.getSprite(random));
    }

    @Override
    public void tick() {
        super.tick();
        float f = (float) age / maxAge;
        this.alpha = 1f - f * f;
        this.scale = baseScale * (1f - f * 0.6f);
        this.velocityX *= 0.94;
        this.velocityY *= 0.94;
        this.velocityZ *= 0.94;
    }

    @Override
    protected int getBrightness(float tint) {
        return 15728880;
    }

    @Override
    public ParticleTextureSheet getType() {
        return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
    }
}

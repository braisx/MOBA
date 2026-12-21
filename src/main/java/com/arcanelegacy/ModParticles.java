package com.arcanelegacy;

import com.arcanelegacy.power.PowerClass;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.particle.DefaultParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModParticles {
    /** Uma partícula "faísca" luminosa por classe (colorida no cliente). */
    public static final DefaultParticleType[] SPARK = new DefaultParticleType[PowerClass.values().length];

    public static void register() {
        for (PowerClass c : PowerClass.values()) {
            SPARK[c.ordinal()] = FabricParticleTypes.simple(true);
            Registry.register(Registries.PARTICLE_TYPE, new Identifier("arcane_legacy", "spark_" + c.id), SPARK[c.ordinal()]);
        }
    }
}

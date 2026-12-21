package com.arcanelegacy.effect;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModEffects {
    /** amplificador = id da classe */
    public static final StatusEffect MARK = new ArcaneEffect(0x8A2BE2);
    /** amplificador = classe * 10 + estágio (1..4) */
    public static final StatusEffect TRANSFORM = new ArcaneEffect(0xFFFFFF);

    public static void register() {
        Registry.register(Registries.STATUS_EFFECT, new Identifier("arcane_legacy", "mark"), MARK);
        Registry.register(Registries.STATUS_EFFECT, new Identifier("arcane_legacy", "transform"), TRANSFORM);
    }
}

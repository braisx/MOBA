package com.arcanelegacy.effect;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/** Efeito "marcador" sem lógica própria: o amplificador carrega dados visuais (classe/estágio) para outros clientes. */
public class ArcaneEffect extends StatusEffect {
    public ArcaneEffect(int color) {
        super(StatusEffectCategory.NEUTRAL, color);
    }
}

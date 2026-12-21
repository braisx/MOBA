package com.arcanelegacy.power;

import net.minecraft.text.Text;

/** Atributos distribuíveis. */
public enum Attr {
    FORCA, VELOCIDADE, DEFESA, INTELIGENCIA, ENERGIA;

    public Text displayName() {
        return Text.translatable("attr.arcane_legacy." + name().toLowerCase());
    }

    public Text description() {
        return Text.translatable("attr.arcane_legacy." + name().toLowerCase() + ".desc");
    }
}

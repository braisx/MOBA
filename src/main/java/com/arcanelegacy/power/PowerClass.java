package com.arcanelegacy.power;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.joml.Vector3f;

/** As 8 classes de poder do Arcane Legacy. */
public enum PowerClass {
    INFERNAL("infernal", 0xFF5A1A, 0xFFC247),
    TEMPESTADE("tempestade", 0x55D8FF, 0xF5FBFF),
    ABISMO("abismo", 0x7A2CFF, 0xD29BFF),
    GLACIAL("glacial", 0xAEEBFF, 0xFFFFFF),
    NATUREZA("natureza", 0x4CD964, 0xC6FF8A),
    DIVINO("divino", 0xFFE27A, 0xFFFFFF),
    COSMICO("cosmico", 0xFF4FD8, 0x6D7BFF),
    SANGUINEO("sanguineo", 0xC8102E, 0xFF6B6B);

    public final String id;
    public final int color;
    public final int accent;

    PowerClass(String id, int color, int accent) {
        this.id = id;
        this.color = color;
        this.accent = accent;
    }

    public static PowerClass byId(int i) {
        PowerClass[] v = values();
        return (i >= 0 && i < v.length) ? v[i] : null;
    }

    public Text displayName() {
        return Text.translatable("class.arcane_legacy." + id);
    }

    public Text description() {
        return Text.translatable("class.arcane_legacy." + id + ".desc");
    }

    public Vector3f rgb() {
        return new Vector3f(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f);
    }

    public Vector3f accentRgb() {
        return new Vector3f(((accent >> 16) & 255) / 255f, ((accent >> 8) & 255) / 255f, (accent & 255) / 255f);
    }

    public Identifier emblem() {
        return new Identifier("arcane_legacy", "textures/gui/emblem/" + id + ".png");
    }

    public Identifier sigil() {
        return new Identifier("arcane_legacy", "textures/gui/sigil/" + id + ".png");
    }

    public Identifier abilityIcon(int slot) {
        return new Identifier("arcane_legacy", "textures/gui/ability/" + id + "_" + slot + ".png");
    }
}

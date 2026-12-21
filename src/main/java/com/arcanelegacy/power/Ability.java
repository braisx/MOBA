package com.arcanelegacy.power;

import net.minecraft.text.Text;

/** Uma habilidade (slot 0..4) de uma classe. */
public record Ability(PowerClass cls, int slot, int levelReq, int mana, int cooldown, boolean passive) {

    public static final int[] LEVELS = {1, 10, 25, 50, 100};
    public static final int[] MANA = {12, 28, 48, 0, 130};
    public static final int[] COOLDOWNS = {16, 140, 360, 0, 3600};

    public static Ability of(PowerClass cls, int slot) {
        return new Ability(cls, slot, LEVELS[slot], MANA[slot], COOLDOWNS[slot], slot == 3);
    }

    public Text name() {
        return Text.translatable("ability.arcane_legacy." + cls.id + "." + slot);
    }

    public Text description() {
        return Text.translatable("ability.arcane_legacy." + cls.id + "." + slot + ".desc");
    }
}

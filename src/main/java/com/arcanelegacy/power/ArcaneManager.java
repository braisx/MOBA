package com.arcanelegacy.power;

import com.arcanelegacy.effect.ModEffects;
import com.arcanelegacy.net.ModNet;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.World;

import java.util.UUID;

/** Lógica central do RPG: XP, níveis, atributos, mana, despertar e transformações. */
public final class ArcaneManager {
    private ArcaneManager() {}

    private static final UUID ID_FORCA = UUID.fromString("7c1d9a10-0000-4a00-9000-000000000001");
    private static final UUID ID_VEL = UUID.fromString("7c1d9a10-0000-4a00-9000-000000000002");
    private static final UUID ID_VEL_ATK = UUID.fromString("7c1d9a10-0000-4a00-9000-000000000003");
    private static final UUID ID_ARM = UUID.fromString("7c1d9a10-0000-4a00-9000-000000000004");
    private static final UUID ID_HP = UUID.fromString("7c1d9a10-0000-4a00-9000-000000000005");
    private static final UUID ID_TOUGH = UUID.fromString("7c1d9a10-0000-4a00-9000-000000000006");

    public static ArcaneData data(ServerPlayerEntity p) {
        return ArcaneState.of(p);
    }

    public static int titleIndex(int level) {
        if (level >= 100) return 5;
        if (level >= 75) return 4;
        if (level >= 50) return 3;
        if (level >= 25) return 2;
        if (level >= 10) return 1;
        return 0;
    }

    public static Text title(int level) {
        return Text.translatable("title.arcane_legacy." + titleIndex(level));
    }

    // ===== Despertar =====
    public static PowerClass chooseClass(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        double[] wt = new double[8];
        java.util.Arrays.fill(wt, 1.0);
        BlockPos pos = p.getBlockPos();
        RegistryEntry<Biome> biome = w.getBiome(pos);
        if (w.getRegistryKey() == World.NETHER) wt[PowerClass.INFERNAL.ordinal()] += 6;
        if (w.getRegistryKey() == World.END) { wt[PowerClass.COSMICO.ordinal()] += 6; wt[PowerClass.ABISMO.ordinal()] += 2; }
        if (w.isThundering()) wt[PowerClass.TEMPESTADE.ordinal()] += 5;
        else if (w.isRaining()) wt[PowerClass.TEMPESTADE.ordinal()] += 2;
        if (biome.value().getTemperature() <= 0.15f) wt[PowerClass.GLACIAL.ordinal()] += 4;
        if (biome.isIn(BiomeTags.IS_FOREST) || biome.isIn(BiomeTags.IS_JUNGLE)) wt[PowerClass.NATUREZA.ordinal()] += 4;
        if (w.isDay() && w.isSkyVisible(pos)) wt[PowerClass.DIVINO.ordinal()] += 3;
        if (pos.getY() < 30) wt[PowerClass.ABISMO.ordinal()] += 3;
        if (p.getHealth() <= 8) wt[PowerClass.SANGUINEO.ordinal()] += 4;
        if (p.isOnFire()) wt[PowerClass.INFERNAL.ordinal()] += 3;
        double sum = 0;
        for (double x : wt) sum += x;
        double r = w.random.nextDouble() * sum;
        for (int i = 0; i < 8; i++) {
            r -= wt[i];
            if (r <= 0) return PowerClass.values()[i];
        }
        return PowerClass.INFERNAL;
    }

    public static void awaken(ServerPlayerEntity p, PowerClass cls) {
        ArcaneData d = data(p);
        d.classId = cls.ordinal();
        d.level = 1;
        d.xp = 0;
        d.points = 0;
        d.attrs = new int[]{1, 1, 1, 1, 1};
        d.mana = d.maxMana();
        ServerWorld w = p.getServerWorld();
        Vec3d pos = p.getPos();
        Fx.column(w, cls, pos, 8, 0.5);
        Fx.ring(w, cls, pos, 3.0, 60, 0.1);
        Fx.ring(w, cls, pos, 1.6, 40, 1.0);
        Fx.burst(w, cls, pos.add(0, 1, 0), 200, 0.9);
        Combat.strike(w, pos);
        Fx.sound(w, pos, SoundEvents.BLOCK_END_PORTAL_SPAWN, 0.8f, 1.4f);
        Fx.sound(w, pos, SoundEvents.ITEM_TOTEM_USE, 1f, 0.8f);
        p.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 70, 30));
        p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.translatable("awaken.arcane_legacy.subtitle", title(1).copy().formatted(Formatting.GRAY)).copy().styled(s -> s.withColor(cls.accent))));
        p.networkHandler.sendPacket(new TitleS2CPacket(cls.displayName().copy().styled(s -> s.withColor(cls.color).withBold(true))));
        p.sendMessage(Text.translatable("awaken.arcane_legacy.msg", cls.displayName()).styled(s -> s.withColor(cls.color)), false);
        applyAttributes(p);
        refreshMark(p, true);
        ModNet.sendAwaken(p, cls.ordinal());
        ModNet.sync(p);
        ArcaneState.dirty(p.getServer());
    }

    public static void refreshMark(ServerPlayerEntity p, boolean force) {
        ArcaneData d = data(p);
        if (!d.awakened()) return;
        StatusEffectInstance cur = p.getStatusEffect(ModEffects.MARK);
        if (force || cur == null || cur.getAmplifier() != d.classId || cur.getDuration() < 1000000) {
            p.removeStatusEffect(ModEffects.MARK);
            p.addStatusEffect(new StatusEffectInstance(ModEffects.MARK, StatusEffectInstance.INFINITE, d.classId, true, false, false));
        }
    }

    // ===== XP =====
    public static void addXp(ServerPlayerEntity p, int amount) {
        ArcaneData d = data(p);
        if (!d.awakened() || amount <= 0 || d.level >= ArcaneData.MAX_LEVEL) return;
        d.xp += amount;
        boolean up = false;
        while (d.level < ArcaneData.MAX_LEVEL && d.xp >= ArcaneData.xpForNext(d.level)) {
            d.xp -= ArcaneData.xpForNext(d.level);
            d.level++;
            d.points += ArcaneData.POINTS_PER_LEVEL;
            up = true;
            onLevelUp(p, d);
        }
        if (d.level >= ArcaneData.MAX_LEVEL) d.xp = 0;
        if (up) {
            applyAttributes(p);
            d.mana = d.maxMana();
        }
        ArcaneState.dirty(p.getServer());
        ModNet.sync(p);
    }

    private static void onLevelUp(ServerPlayerEntity p, ArcaneData d) {
        PowerClass c = d.cls();
        ServerWorld w = p.getServerWorld();
        Fx.column(w, c, p.getPos(), 4, 0.4);
        Fx.ring(w, c, p.getPos(), 1.8, 36, 0.1);
        Fx.sound(w, p.getPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, 1f, 1f);
        p.sendMessage(Text.translatable("levelup.arcane_legacy", d.level).styled(s -> s.withColor(c.color)), true);
        for (int i = 0; i < Ability.LEVELS.length; i++) {
            if (Ability.LEVELS[i] == d.level && i > 0) {
                p.sendMessage(Text.translatable("unlock.arcane_legacy.ability", Ability.of(c, i).name()).formatted(Formatting.GOLD), false);
                p.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            }
        }
        int[] marks = {10, 25, 50, 75, 100};
        for (int m : marks) {
            if (m == d.level) {
                p.networkHandler.sendPacket(new TitleFadeS2CPacket(5, 50, 20));
                p.networkHandler.sendPacket(new SubtitleS2CPacket(Text.translatable("levelup.arcane_legacy.title_unlocked")));
                p.networkHandler.sendPacket(new TitleS2CPacket(title(d.level).copy().styled(s -> s.withColor(c.color).withBold(true))));
            }
        }
        if (d.level == 25 || d.level == 50 || d.level == 75) {
            p.sendMessage(Text.translatable("unlock.arcane_legacy.transform").formatted(Formatting.LIGHT_PURPLE), false);
        }
    }

    // ===== Atributos =====
    private static void mod(ServerPlayerEntity p, EntityAttribute attr, UUID id, String name, double value, EntityAttributeModifier.Operation op) {
        EntityAttributeInstance inst = p.getAttributeInstance(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        if (value != 0) inst.addTemporaryModifier(new EntityAttributeModifier(id, name, value, op));
    }

    public static void applyAttributes(ServerPlayerEntity p) {
        ArcaneData d = data(p);
        if (!d.awakened()) {
            mod(p, EntityAttributes.GENERIC_ATTACK_DAMAGE, ID_FORCA, "arcane_f", 0, EntityAttributeModifier.Operation.ADDITION);
            mod(p, EntityAttributes.GENERIC_MOVEMENT_SPEED, ID_VEL, "arcane_v", 0, EntityAttributeModifier.Operation.MULTIPLY_BASE);
            mod(p, EntityAttributes.GENERIC_ATTACK_SPEED, ID_VEL_ATK, "arcane_v2", 0, EntityAttributeModifier.Operation.MULTIPLY_BASE);
            mod(p, EntityAttributes.GENERIC_ARMOR, ID_ARM, "arcane_d", 0, EntityAttributeModifier.Operation.ADDITION);
            mod(p, EntityAttributes.GENERIC_MAX_HEALTH, ID_HP, "arcane_d2", 0, EntityAttributeModifier.Operation.ADDITION);
            mod(p, EntityAttributes.GENERIC_ARMOR_TOUGHNESS, ID_TOUGH, "arcane_d3", 0, EntityAttributeModifier.Operation.ADDITION);
            return;
        }
        int f = d.attr(Attr.FORCA) - 1, v = d.attr(Attr.VELOCIDADE) - 1, df = d.attr(Attr.DEFESA) - 1;
        mod(p, EntityAttributes.GENERIC_ATTACK_DAMAGE, ID_FORCA, "arcane_f", Math.min(40, 0.3 * f), EntityAttributeModifier.Operation.ADDITION);
        mod(p, EntityAttributes.GENERIC_MOVEMENT_SPEED, ID_VEL, "arcane_v", Math.min(0.9, 0.008 * v), EntityAttributeModifier.Operation.MULTIPLY_BASE);
        mod(p, EntityAttributes.GENERIC_ATTACK_SPEED, ID_VEL_ATK, "arcane_v2", Math.min(1.0, 0.01 * v), EntityAttributeModifier.Operation.MULTIPLY_BASE);
        mod(p, EntityAttributes.GENERIC_ARMOR, ID_ARM, "arcane_d", Math.min(20, 0.3 * df), EntityAttributeModifier.Operation.ADDITION);
        mod(p, EntityAttributes.GENERIC_ARMOR_TOUGHNESS, ID_TOUGH, "arcane_d3", Math.min(8, 0.06 * df), EntityAttributeModifier.Operation.ADDITION);
        mod(p, EntityAttributes.GENERIC_MAX_HEALTH, ID_HP, "arcane_d2", Math.min(60, 0.4 * df + (d.level - 1) * 0.15), EntityAttributeModifier.Operation.ADDITION);
    }

    public static void allocate(ServerPlayerEntity p, int attrIdx, int amount) {
        ArcaneData d = data(p);
        if (!d.awakened() || attrIdx < 0 || attrIdx > 4 || amount <= 0) return;
        int n = Math.min(amount, d.points);
        if (n <= 0) return;
        d.attrs[attrIdx] += n;
        d.points -= n;
        applyAttributes(p);
        ArcaneState.dirty(p.getServer());
        ModNet.sync(p);
    }

    public static double spellPower(ServerPlayerEntity p, ArcaneData d) {
        double s = 1 + 0.06 * (d.attr(Attr.INTELIGENCIA) - 1);
        if (isTransformed(p, d)) s *= 1 + 0.18 * d.transformStage;
        if (p.getMainHandStack().getItem() instanceof com.arcanelegacy.item.ArcaneWeaponItem w) s *= w.spellBonus();
        return s;
    }

    public static boolean isTransformed(ServerPlayerEntity p, ArcaneData d) {
        return d.transformEnd > p.getWorld().getTime();
    }

    // ===== Transformações =====
    public static void toggleTransform(ServerPlayerEntity p) {
        ArcaneData d = data(p);
        if (!d.awakened()) return;
        long now = p.getWorld().getTime();
        if (isTransformed(p, d)) {
            endTransform(p, d);
            return;
        }
        int stage = Math.min(3, ArcaneData.stageForLevel(d.level));
        if (stage <= 0) {
            p.sendMessage(Text.translatable("transform.arcane_legacy.locked"), true);
            return;
        }
        if (now < d.transformCooldownEnd) {
            p.sendMessage(Text.translatable("transform.arcane_legacy.cooldown", (d.transformCooldownEnd - now) / 20), true);
            return;
        }
        startTransform(p, d, stage, 20 * (15 + stage * 5));
    }

    public static void startTransform(ServerPlayerEntity p, ArcaneData d, int stage, int ticks) {
        PowerClass c = d.cls();
        d.transformStage = stage;
        d.transformEnd = p.getWorld().getTime() + ticks;
        p.removeStatusEffect(ModEffects.TRANSFORM);
        p.addStatusEffect(new StatusEffectInstance(ModEffects.TRANSFORM, ticks, d.classId * 10 + stage, true, false, false));
        int amp = stage - 1;
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, ticks, amp, true, false, true));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, ticks, Math.min(amp, 2), true, false, true));
        if (stage >= 2) p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, ticks, stage - 2, true, false, true));
        if (stage >= 3) p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, ticks, 1, true, false, true));
        ServerWorld w = p.getServerWorld();
        Fx.column(w, c, p.getPos(), 6, 0.5);
        for (int i = 0; i < 3; i++) Fx.ring(w, c, p.getPos(), 1.2 + i * 0.9, 40, 0.2 + i * 0.8);
        Fx.burst(w, c, p.getPos().add(0, 1, 0), 160, 0.8);
        Fx.sound(w, p.getPos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.5f, 0.6f);
        Fx.sound(w, p.getPos(), SoundEvents.ENTITY_WITHER_SPAWN, 0.4f, 1.8f);
        p.sendMessage(Text.translatable("transform.arcane_legacy.stage." + stage).styled(s -> s.withColor(c.color).withBold(true)), true);
        ModNet.sync(p);
    }

    public static void endTransform(ServerPlayerEntity p, ArcaneData d) {
        d.transformEnd = 0;
        d.transformCooldownEnd = p.getWorld().getTime() + 20 * 45;
        p.removeStatusEffect(ModEffects.TRANSFORM);
        Fx.burst(p.getServerWorld(), d.cls(), p.getPos().add(0, 1, 0), 60, 0.4);
        ModNet.sync(p);
    }

    // ===== Tick =====
    public static void tick(ServerPlayerEntity p) {
        ArcaneData d = data(p);
        if (!d.awakened()) return;
        long now = p.getWorld().getTime();
        double max = d.maxMana();
        boolean tf = d.transformEnd > now;
        if (d.mana < max) d.mana = Math.min(max, d.mana + (0.045 + d.attr(Attr.ENERGIA) * 0.006) * (tf ? 2.0 : 1.0));
        else if (d.mana > max) d.mana = max;
        if (d.transformEnd != 0 && !tf) endTransform(p, d);
        if (tf && p.age % 3 == 0) {
            PowerClass c = d.cls();
            ServerWorld w = p.getServerWorld();
            Vec3d pos = p.getPos();
            double a = p.age * 0.25;
            for (int i = 0; i < 2 + d.transformStage; i++) {
                double ang = a + i * (Math.PI * 2 / (2 + d.transformStage));
                Fx.spark(w, c, pos.add(Math.cos(ang) * 0.9, (p.age % 40) / 20.0, Math.sin(ang) * 0.9), 1, 0.02, 0.0);
            }
            Fx.dust2(w, c, pos.add(0, 1, 0), 3, 0.4, 1.4f);
            if (p.age % 12 == 0) Fx.ring(w, c, pos, 1.5, 22, 0.05);
        }
        if (p.age % 100 == 0) refreshMark(p, false);
        if (p.age % 5 == 0) ModNet.sync(p);
    }

    public static String formatTitle(int level) {
        return title(level).getString();
    }
}

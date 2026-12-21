package com.arcanelegacy.item;

import com.arcanelegacy.entity.ArcaneBoltEntity;
import com.arcanelegacy.net.ModNet;
import com.arcanelegacy.power.*;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.recipe.Ingredient;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Arma mágica com raridade, evolução (até +10) e habilidade ativa por clique direito. */
public class ArcaneWeaponItem extends SwordItem {
    public static final int MAX_UPGRADE = 10;
    public final WeaponType type;
    public final WeaponRarity rarity;

    private record Mat(WeaponRarity r) implements ToolMaterial {
        public int getDurability() { return r.durability; }
        public float getMiningSpeedMultiplier() { return 4f; }
        public float getAttackDamage() { return 0; }
        public int getMiningLevel() { return 0; }
        public int getEnchantability() { return 10 + r.ordinal() * 3; }
        public Ingredient getRepairIngredient() { return Ingredient.ofItems(Items.AMETHYST_SHARD); }
    }

    public ArcaneWeaponItem(WeaponType type, WeaponRarity rarity) {
        super(new Mat(rarity), 0, type.attackSpeed, new FabricItemSettings().maxCount(1));
        this.type = type;
        this.rarity = rarity;
    }

    public static int upgrade(ItemStack s) {
        return s.hasNbt() ? s.getNbt().getInt("Upgrade") : 0;
    }

    public float weaponPower(ItemStack s) {
        return type.baseDamage + rarity.damageBonus + upgrade(s) * 0.8f;
    }

    public double spellBonus() {
        return 1 + (type == WeaponType.STAFF ? 0.08 : 0.03) * (rarity.ordinal() + 1);
    }

    @Override
    public Multimap<EntityAttribute, EntityAttributeModifier> getAttributeModifiers(ItemStack stack, EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getAttributeModifiers(slot);
        ImmutableMultimap.Builder<EntityAttribute, EntityAttributeModifier> b = ImmutableMultimap.builder();
        b.put(EntityAttributes.GENERIC_ATTACK_DAMAGE, new EntityAttributeModifier(ATTACK_DAMAGE_MODIFIER_ID, "Weapon modifier", weaponPower(stack), EntityAttributeModifier.Operation.ADDITION));
        b.put(EntityAttributes.GENERIC_ATTACK_SPEED, new EntityAttributeModifier(ATTACK_SPEED_MODIFIER_ID, "Weapon modifier", type.attackSpeed, EntityAttributeModifier.Operation.ADDITION));
        return b.build();
    }

    @Override
    public Text getName(ItemStack stack) {
        Text base = Text.translatable("weapon.arcane_legacy." + type.id, Text.translatable("rarity.arcane_legacy." + rarity.id));
        int up = upgrade(stack);
        return base.copy().formatted(rarity.color).append(up > 0 ? Text.literal(" +" + up).formatted(Formatting.YELLOW) : Text.empty());
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return rarity.ordinal() >= WeaponRarity.EPIC.ordinal() || upgrade(stack) >= 5;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tip, TooltipContext ctx) {
        tip.add(Text.translatable("rarity.arcane_legacy." + rarity.id).formatted(rarity.color, Formatting.ITALIC));
        tip.add(Text.translatable("tooltip.arcane_legacy.damage", String.format("%.1f", 1 + weaponPower(stack))).formatted(Formatting.BLUE));
        tip.add(Text.translatable("tooltip.arcane_legacy.upgrade", upgrade(stack), MAX_UPGRADE).formatted(Formatting.YELLOW));
        tip.add(Text.translatable("tooltip.arcane_legacy.weapon." + type.id).formatted(Formatting.GRAY));
        tip.add(Text.translatable("tooltip.arcane_legacy.weapon." + type.id + ".desc").formatted(Formatting.DARK_GRAY));
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack st = user.getStackInHand(hand);
        if (world.isClient || !(user instanceof ServerPlayerEntity p)) return TypedActionResult.success(st);
        if (user.getItemCooldownManager().isCoolingDown(this)) return TypedActionResult.fail(st);
        ArcaneData d = ArcaneManager.data(p);
        PowerClass c = d.awakened() ? d.cls() : PowerClass.ABISMO;
        int cost = 15;
        if (d.awakened()) {
            if (d.mana < cost) {
                p.sendMessage(Text.translatable("cast.arcane_legacy.nomana"), true);
                return TypedActionResult.fail(st);
            }
            d.mana -= cost;
        }
        float pw = d.awakened() ? (float) ArcaneManager.spellPower(p, d) : 1f;
        float dmg = (weaponPower(st) + 3) * pw;
        ServerWorld w = p.getServerWorld();
        Vec3d look = p.getRotationVec(1f);
        Vec3d horiz = new Vec3d(look.x, 0, look.z).normalize();
        switch (type) {
            case BLADE -> {
                p.setVelocity(horiz.x * 1.8, 0.12, horiz.z * 1.8);
                p.velocityModified = true;
                Vec3d s = p.getPos();
                Fx.line(w, c, s.add(0, 1, 0), s.add(horiz.multiply(6)).add(0, 1, 0), 0.4);
                for (LivingEntity e : Combat.enemies(w, p, s.add(horiz.multiply(3)), 4.5)) {
                    Vec3d rel = e.getPos().subtract(s);
                    double along = rel.dotProduct(horiz);
                    if (along > -0.5 && along < 6.5 && rel.subtract(horiz.multiply(along)).length() < 1.7) Combat.magic(p, e, dmg);
                }
                Fx.sound(w, s, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.7f);
                p.getItemCooldownManager().set(this, 50);
            }
            case SPEAR -> {
                Vec3d from = p.getEyePos();
                Vec3d end = from.add(look.multiply(7));
                Fx.line(w, c, from.add(0, -0.3, 0), end, 0.3);
                for (LivingEntity e : Combat.enemies(w, p, from.add(look.multiply(3.5)), 5)) {
                    if (e.getBoundingBox().expand(0.5).raycast(from, end).isPresent()) {
                        Combat.magic(p, e, dmg * 1.2f);
                        Vec3d k = look.multiply(0.8);
                        e.addVelocity(k.x, 0.2, k.z);
                        e.velocityModified = true;
                        Fx.burst(w, c, e.getPos().add(0, 1, 0), 20, 0.3);
                    }
                }
                Fx.sound(w, p.getPos(), SoundEvents.ITEM_TRIDENT_THROW, 1f, 1.2f);
                p.getItemCooldownManager().set(this, 35);
            }
            case STAFF -> {
                ArcaneBoltEntity b = new ArcaneBoltEntity(w, p, p.getEyePos().add(look.multiply(0.6)).add(0, -0.15, 0), look, 1.7, c, dmg * 1.1f);
                w.spawnEntity(b);
                Fx.sound(w, p.getPos(), Fx.castSound(c), 0.8f, 1.4f);
                p.getItemCooldownManager().set(this, 14);
            }
        }
        ModNet.sync(p);
        return TypedActionResult.consume(st);
    }

    /** Evolui a arma na mão principal gastando Essência Arcana (e Corações de Chefe a partir de +5). */
    public static void tryUpgrade(ServerPlayerEntity p) {
        ItemStack st = p.getMainHandStack();
        if (!(st.getItem() instanceof ArcaneWeaponItem)) {
            p.sendMessage(Text.translatable("upgrade.arcane_legacy.nohold"), true);
            return;
        }
        int lvl = upgrade(st);
        if (lvl >= MAX_UPGRADE) {
            p.sendMessage(Text.translatable("upgrade.arcane_legacy.max"), true);
            return;
        }
        int ess = (lvl + 1) * 2;
        int hearts = lvl >= 5 ? 1 : 0;
        if (!p.isCreative()) {
            if (count(p, ModItems.ESSENCE) < ess || count(p, ModItems.BOSS_HEART) < hearts) {
                p.sendMessage(Text.translatable("upgrade.arcane_legacy.missing", ess, hearts), true);
                return;
            }
            take(p, ModItems.ESSENCE, ess);
            take(p, ModItems.BOSS_HEART, hearts);
        }
        st.getOrCreateNbt().putInt("Upgrade", lvl + 1);
        ServerWorld w = p.getServerWorld();
        PowerClass c = ArcaneManager.data(p).awakened() ? ArcaneManager.data(p).cls() : PowerClass.DIVINO;
        Fx.burst(w, c, p.getPos().add(0, 1.2, 0), 60, 0.5);
        Fx.sound(w, p.getPos(), SoundEvents.BLOCK_SMITHING_TABLE_USE, 1f, 1f);
        Fx.sound(w, p.getPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, 0.6f, 1.6f);
        p.sendMessage(Text.translatable("upgrade.arcane_legacy.done", lvl + 1).formatted(Formatting.GOLD), true);
        ModNet.sync(p);
    }

    public static int count(PlayerEntity p, Item item) {
        int n = 0;
        for (ItemStack s : p.getInventory().main) if (s.isOf(item)) n += s.getCount();
        return n;
    }

    private static void take(PlayerEntity p, Item item, int n) {
        for (ItemStack s : p.getInventory().main) {
            if (n <= 0) return;
            if (s.isOf(item)) {
                int t = Math.min(n, s.getCount());
                s.decrement(t);
                n -= t;
            }
        }
    }
}

package com.arcanelegacy.item;

import com.arcanelegacy.entity.BossKind;
import com.arcanelegacy.entity.ModEntities;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class ModItems {
    public static Item CORE, ESSENCE, BOSS_HEART;
    public static final List<ArcaneWeaponItem> WEAPONS = new ArrayList<>();
    public static final Map<BossKind, BossSealItem> SEALS = new EnumMap<>(BossKind.class);
    public static final List<SpawnEggItem> EGGS = new ArrayList<>();
    public static ItemGroup GROUP;

    private static <T extends Item> T reg(String id, T item) {
        return Registry.register(Registries.ITEM, new Identifier("arcane_legacy", id), item);
    }

    public static void register() {
        CORE = reg("arcane_core", new ArcaneCoreItem());
        ESSENCE = reg("arcane_essence", new Item(new FabricItemSettings().rarity(Rarity.UNCOMMON)));
        BOSS_HEART = reg("boss_heart", new Item(new FabricItemSettings().rarity(Rarity.EPIC).fireproof()));
        for (WeaponType t : WeaponType.values()) {
            for (WeaponRarity r : WeaponRarity.values()) {
                WEAPONS.add(reg(t.id + "_" + r.id, new ArcaneWeaponItem(t, r)));
            }
        }
        for (BossKind k : BossKind.values()) {
            SEALS.put(k, reg("seal_" + k.id, new BossSealItem(k)));
            EGGS.add(reg("boss_" + k.id + "_spawn_egg", new SpawnEggItem(ModEntities.BOSSES.get(k), k.eggPrimary, k.eggSecondary, new FabricItemSettings())));
        }
        GROUP = Registry.register(Registries.ITEM_GROUP, new Identifier("arcane_legacy", "main"),
                FabricItemGroup.builder().icon(() -> new ItemStack(CORE)).displayName(Text.translatable("itemGroup.arcane_legacy.main"))
                        .entries((ctx, e) -> {
                            e.add(CORE);
                            e.add(ESSENCE);
                            e.add(BOSS_HEART);
                            WEAPONS.forEach(e::add);
                            SEALS.values().forEach(e::add);
                            EGGS.forEach(e::add);
                        }).build());
    }
}

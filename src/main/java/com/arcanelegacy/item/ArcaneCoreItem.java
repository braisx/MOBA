package com.arcanelegacy.item;

import com.arcanelegacy.power.*;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Núcleo Arcano: concentre-se por 2 segundos para despertar seu poder. */
public class ArcaneCoreItem extends Item {
    public ArcaneCoreItem() {
        super(new FabricItemSettings().maxCount(1).rarity(Rarity.EPIC).fireproof());
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.BOW;
    }

    @Override
    public int getMaxUseTime(ItemStack stack) {
        return 50;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack st = user.getStackInHand(hand);
        if (!world.isClient && user instanceof ServerPlayerEntity p && ArcaneManager.data(p).awakened()) {
            p.sendMessage(Text.translatable("core.arcane_legacy.already"), true);
            return TypedActionResult.fail(st);
        }
        user.setCurrentHand(hand);
        return TypedActionResult.consume(st);
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remaining) {
        if (world instanceof ServerWorld w) {
            int t = getMaxUseTime(stack) - remaining;
            double a = t * 0.4;
            double r = 1.8 - t * 0.03;
            Vec3d c = user.getPos();
            for (int i = 0; i < 3; i++) {
                double ang = a + i * (Math.PI * 2 / 3);
                Vec3d p = c.add(Math.cos(ang) * r, t * 0.035, Math.sin(ang) * r);
                PowerClass pc = PowerClass.values()[(t / 4 + i) % 8];
                Fx.spark(w, pc, p, 1, 0.02, 0.0);
            }
            if (t % 10 == 0) Fx.sound(w, c, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.6f + t * 0.02f);
        }
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!world.isClient && user instanceof ServerPlayerEntity p) {
            ArcaneData d = ArcaneManager.data(p);
            if (!d.awakened()) {
                ArcaneManager.awaken(p, ArcaneManager.chooseClass(p));
                if (!p.isCreative()) stack.decrement(1);
            }
        }
        return stack;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tip, TooltipContext ctx) {
        tip.add(Text.translatable("item.arcane_legacy.arcane_core.tip1").formatted(Formatting.LIGHT_PURPLE));
        tip.add(Text.translatable("item.arcane_legacy.arcane_core.tip2").formatted(Formatting.GRAY));
    }
}

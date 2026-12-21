package com.arcanelegacy.item;

import com.arcanelegacy.entity.ArcaneBossEntity;
import com.arcanelegacy.entity.BossKind;
import com.arcanelegacy.entity.ModEntities;
import com.arcanelegacy.power.Combat;
import com.arcanelegacy.power.Fx;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Selo de invocação de um chefe. */
public class BossSealItem extends Item {
    public final BossKind kind;

    public BossSealItem(BossKind kind) {
        super(new FabricItemSettings().maxCount(1).rarity(Rarity.RARE));
        this.kind = kind;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack st = user.getStackInHand(hand);
        if (world instanceof ServerWorld w) {
            Vec3d look = user.getRotationVec(1f);
            Vec3d pos = user.getPos().add(new Vec3d(look.x, 0, look.z).normalize().multiply(7));
            ArcaneBossEntity boss = ModEntities.BOSSES.get(kind).create(w);
            if (boss == null) return TypedActionResult.fail(st);
            boss.refreshPositionAndAngles(pos.x, pos.y, pos.z, user.getYaw() + 180, 0);
            w.spawnEntity(boss);
            Combat.strike(w, pos);
            Fx.column(w, kind.cls, pos, 12, 1.0);
            Fx.ring(w, kind.cls, pos, 5, 60, 0.2);
            Fx.sound(w, pos, SoundEvents.ENTITY_WITHER_SPAWN, 2f, 0.8f);
            if (!user.isCreative()) st.decrement(1);
        }
        return TypedActionResult.success(st, world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tip, TooltipContext ctx) {
        tip.add(Text.translatable("tooltip.arcane_legacy.seal").formatted(Formatting.GRAY));
    }
}

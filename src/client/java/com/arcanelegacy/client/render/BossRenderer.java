package com.arcanelegacy.client.render;

import com.arcanelegacy.entity.ArcaneBossEntity;
import com.arcanelegacy.entity.BossKind;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.feature.EyesFeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.ZombieEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Chefes: modelo humanoide gigante com pele própria e camada emissiva (runas e olhos brilhando no escuro). */
public class BossRenderer extends BipedEntityRenderer<ArcaneBossEntity, ZombieEntityModel<ArcaneBossEntity>> {
    private final Identifier texture;
    private final float scale;

    public BossRenderer(EntityRendererFactory.Context ctx, BossKind kind) {
        super(ctx, new ZombieEntityModel<>(ctx.getPart(EntityModelLayers.ZOMBIE)), 0.5f * kind.scale);
        this.texture = new Identifier("arcane_legacy", "textures/entity/boss_" + kind.id + ".png");
        this.scale = kind.scale;
        Identifier glow = new Identifier("arcane_legacy", "textures/entity/boss_" + kind.id + "_glow.png");
        addFeature(new Glow(this, glow));
    }

    @Override
    public Identifier getTexture(ArcaneBossEntity entity) {
        return texture;
    }

    @Override
    protected void scale(ArcaneBossEntity entity, MatrixStack matrices, float amount) {
        matrices.scale(scale, scale, scale);
    }

    private static class Glow extends EyesFeatureRenderer<ArcaneBossEntity, ZombieEntityModel<ArcaneBossEntity>> {
        private final RenderLayer layer;

        Glow(FeatureRendererContext<ArcaneBossEntity, ZombieEntityModel<ArcaneBossEntity>> ctx, Identifier tex) {
            super(ctx);
            this.layer = RenderLayer.getEyes(tex);
        }

        @Override
        public RenderLayer getEyesTexture() {
            return layer;
        }
    }
}

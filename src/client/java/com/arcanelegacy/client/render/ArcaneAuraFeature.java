package com.arcanelegacy.client.render;

import com.arcanelegacy.effect.ModEffects;
import com.arcanelegacy.power.PowerClass;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Visual dos jogadores despertos (visível para todos):
 * - sigilo mágico girando às costas (a "marca" da classe);
 * - aura de energia envolvendo o corpo durante transformações;
 * - halo flutuante nas formas Ascendida, Soberana e Lendária.
 */
public class ArcaneAuraFeature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    private static final Identifier SWIRL = new Identifier("arcane_legacy", "textures/entity/aura_swirl.png");
    private static final Identifier HALO = new Identifier("arcane_legacy", "textures/gui/halo.png");

    private final PlayerEntityModel<AbstractClientPlayerEntity> auraModel;

    public ArcaneAuraFeature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> ctx) {
        super(ctx);
        this.auraModel = new PlayerEntityModel<>(TexturedModelData.of(PlayerEntityModel.getTexturedModelData(new Dilation(0.4f), false), 64, 64).createModel(), false);
    }

    @Override
    public void render(MatrixStack m, VertexConsumerProvider vcp, int light, AbstractClientPlayerEntity p, float limbAngle,
                       float limbDistance, float tickDelta, float anim, float headYaw, float headPitch) {
        if (p.isInvisible()) return;
        StatusEffectInstance mark = p.getStatusEffect(ModEffects.MARK);
        StatusEffectInstance tf = p.getStatusEffect(ModEffects.TRANSFORM);
        if (mark == null && tf == null) return;
        float t = p.age + tickDelta;

        PowerClass c;
        int stage = 0;
        if (tf != null) {
            c = PowerClass.byId(tf.getAmplifier() / 10);
            stage = tf.getAmplifier() % 10;
        } else {
            c = PowerClass.byId(mark.getAmplifier());
        }
        if (c == null) return;
        Vector3f col = c.rgb();
        Vector3f acc = c.accentRgb();

        // === aura envolvendo o corpo ===
        if (stage > 0) {
            getContextModel().copyStateTo(auraModel);
            auraModel.animateModel(p, limbAngle, limbDistance, tickDelta);
            auraModel.setAngles(p, limbAngle, limbDistance, anim, headYaw, headPitch);
            VertexConsumer vc = vcp.getBuffer(RenderLayer.getEnergySwirl(SWIRL, (t * 0.008f) % 1f, (t * 0.02f) % 1f));
            float pulse = 0.75f + 0.25f * (float) Math.sin(t * 0.2f);
            float a = Math.min(1f, (0.45f + stage * 0.12f) * pulse);
            auraModel.render(m, vc, 15728880, OverlayTexture.DEFAULT_UV, col.x, col.y, col.z, a);
        }

        VertexConsumer glow = vcp.getBuffer(RenderLayer.getEyes(c.sigil()));
        // === sigilo às costas ===
        m.push();
        getContextModel().body.rotate(m);
        m.translate(0, 0.05, 0.42);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(t * (stage > 0 ? 4f : 1.6f)));
        float size = stage > 0 ? 0.62f + 0.06f * stage : 0.46f;
        quad(m, glow, size, col, mark != null || tf != null ? 0.85f : 0f);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-t * (stage > 0 ? 9f : 3.2f)));
        quad(m, glow, size * 0.62f, acc, 0.9f);
        m.pop();

        // === halo ===
        if (stage >= 2) {
            VertexConsumer hv = vcp.getBuffer(RenderLayer.getEyes(HALO));
            m.push();
            getContextModel().head.rotate(m);
            m.translate(0, -0.62 - 0.04 * Math.sin(t * 0.1), 0);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(t * 2.5f));
            quad(m, hv, 0.36f + 0.05f * stage, acc, 1f);
            m.pop();
        }
        // === asas de luz (formas Soberana e Lendária) ===
        if (stage >= 3) {
            VertexConsumer wv = vcp.getBuffer(RenderLayer.getEyes(c.sigil()));
            for (int side = -1; side <= 1; side += 2) {
                m.push();
                getContextModel().body.rotate(m);
                m.translate(side * 0.28, 0.1, 0.2);
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (35 + 8 * (float) Math.sin(t * 0.15f))));
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -20 + t * side * 0.0f));
                quad(m, wv, 0.5f, col, 0.55f);
                m.pop();
            }
        }
    }

    private static void quad(MatrixStack m, VertexConsumer vc, float h, Vector3f c, float a) {
        Matrix4f pm = m.peek().getPositionMatrix();
        Matrix3f nm = m.peek().getNormalMatrix();
        float[][] v = {{-h, -h, 0, 0}, {-h, h, 0, 1}, {h, h, 1, 1}, {h, -h, 1, 0}};
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < 4; i++) {
                float[] q = v[side == 0 ? i : 3 - i];
                vc.vertex(pm, q[0], q[1] * (side == 0 ? 1 : 1), 0f).color(c.x, c.y, c.z, a).texture(q[2], q[3])
                        .overlay(OverlayTexture.DEFAULT_UV).light(15728880).normal(nm, 0f, 0f, side == 0 ? 1f : -1f).next();
            }
        }
    }
}

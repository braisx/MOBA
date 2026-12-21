package com.arcanelegacy.client;

import com.arcanelegacy.power.Ability;
import com.arcanelegacy.power.ArcaneData;
import com.arcanelegacy.power.ArcaneManager;
import com.arcanelegacy.power.PowerClass;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

public final class HudRenderer {
    private HudRenderer() {}

    public static void render(DrawContext g, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        awakening(g, mc, tickDelta);
        if (!ClientState.awakened()) return;
        PowerClass c = ClientState.powerClass();
        TextRenderer tr = mc.textRenderer;
        int sw = g.getScaledWindowWidth(), sh = g.getScaledWindowHeight();
        float s = MathHelper.clamp((sw / 2f - 100) / 150f, 0.55f, 1f);
        MatrixStack m = g.getMatrices();
        m.push();
        m.translate(6, sh - 6, 0);
        m.scale(s, s, 1);
        long now = ClientState.now();
        float time = (now + tickDelta);

        int baseY = -2;
        // slots
        for (int i = 0; i < 5; i++) {
            int x = i * 28;
            int y = baseY - 26;
            boolean unlocked = ClientState.level >= Ability.LEVELS[i];
            boolean passive = i == 3;
            int frame = unlocked ? c.color : 0x444455;
            g.fill(x - 1, y - 1, x + 25, y + 25, 0xFF000000 | Gfx.mul(frame, 0.5f));
            g.fill(x, y, x + 24, y + 24, 0xDD0D0816);
            if (unlocked) {
                Gfx.tex(g, c.abilityIcon(i), x + 2, y + 2, 20, 20, 64);
            } else {
                Gfx.tint(g, 0x555566, 0.5f);
                Gfx.tex(g, c.abilityIcon(i), x + 2, y + 2, 20, 20, 64);
                Gfx.untint(g);
            }
            int left = ClientState.cooldownLeft(i);
            if (left > 0 && unlocked) {
                float f = Math.min(1f, left / (float) Math.max(1, ClientState.cdTotal[i]));
                g.fill(x + 2, y + 2, x + 22, y + 2 + (int) (20 * f), 0xAA000000);
                String t = left >= 20 ? String.valueOf(left / 20) : String.format("%.1f", left / 20f);
                g.drawText(tr, t, x + 12 - tr.getWidth(t) / 2, y + 8, 0xFFFFFFFF, true);
            } else if (unlocked && !passive) {
                float pulse = 0.5f + 0.5f * MathHelper.sin(time * 0.1f + i);
                boolean enough = ClientState.mana >= Ability.MANA[i];
                g.drawBorder(x, y, 24, 24, Gfx.argb(enough ? c.accent : 0x777777, (int) (60 + 90 * pulse)));
            }
            if (!unlocked) g.drawText(tr, "Lv" + Ability.LEVELS[i], x + 12 - tr.getWidth("Lv" + Ability.LEVELS[i]) / 2, y + 8, 0xFFAAAAAA, true);
            String key = KeyBinds.CAST[i].getBoundKeyLocalizedText().getString();
            g.drawText(tr, key, x + 2, y + 15, 0xFFE8E0FF, true);
            if (passive && unlocked) g.drawText(tr, "P", x + 17, y + 3, 0xFFFFD27A, true);
        }
        // mana
        int by = baseY - 36;
        Gfx.bar(g, 0, by, 136, 7, ClientState.mana / Math.max(1f, ClientState.maxMana), Gfx.mul(c.color, 0.55f), c.accent);
        String mt = (int) ClientState.mana + "/" + (int) ClientState.maxMana;
        g.drawText(tr, mt, 68 - tr.getWidth(mt) / 2, by - 0, 0xFFFFFFFF, true);
        // xp
        int xy = by - 6;
        float xf = ClientState.level >= 100 ? 1f : ClientState.xp / (float) ArcaneData.xpForNext(ClientState.level);
        Gfx.bar(g, 0, xy, 136, 3, xf, 0x6A3CFF, 0xD7A8FF);
        // título
        Text head = Text.literal("Lv " + ClientState.level + "  ").append(ArcaneManager.title(ClientState.level));
        Gfx.glowText(g, tr, head, 0, xy - 11, c.accent);
        if (ClientState.points > 0) {
            String pts = "+" + ClientState.points;
            g.drawText(tr, pts, 136 - tr.getWidth(pts), xy - 11, 0xFFFFE066, true);
        }
        // transformação
        int tw = 136;
        if (ClientState.transformed()) {
            long left = ClientState.transformEnd - now;
            int total = Math.max(1, 20 * (15 + Math.min(3, ClientState.transformStage) * 5));
            float f = Math.min(1f, left / (float) (ClientState.transformStage >= 4 ? 600 : total));
            Gfx.bar(g, 0, xy - 18, tw, 2, f, c.color, 0xFFFFFF);
        }
        m.pop();
    }

    private static void awakening(DrawContext g, MinecraftClient mc, float td) {
        if (ClientState.awakenCls < 0) return;
        float t = (ClientState.now() - ClientState.awakenStart) + td;
        float dur = 110f;
        if (t > dur) {
            ClientState.awakenCls = -1;
            return;
        }
        PowerClass c = PowerClass.byId(ClientState.awakenCls);
        int sw = g.getScaledWindowWidth(), sh = g.getScaledWindowHeight();
        float flash = t < 12 ? 1f - t / 12f : 0f;
        if (flash > 0) g.fill(0, 0, sw, sh, Gfx.argb(0xFFFFFF, (int) (flash * 200)));
        float fadeIn = Math.min(1f, t / 15f), fadeOut = t > dur - 30 ? (dur - t) / 30f : 1f;
        float a = Math.min(fadeIn, fadeOut);
        float grow = 0.4f + 1.4f * MathHelper.sqrt(Math.min(1f, t / 60f));
        int size = (int) (Math.min(sw, sh) * 0.9f * grow);
        MatrixStack m = g.getMatrices();
        // vinheta colorida
        g.fillGradient(0, 0, sw, sh / 3, Gfx.argb(c.color, (int) (70 * a)), 0);
        g.fillGradient(0, sh * 2 / 3, sw, sh, 0, Gfx.argb(c.color, (int) (70 * a)));
        Gfx.additive();
        for (int k = 0; k < 2; k++) {
            m.push();
            m.translate(sw / 2f, sh / 2f, 0);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((k == 0 ? 1 : -1) * t * 2.2f));
            float sz = size * (k == 0 ? 1f : 0.62f);
            Gfx.tint(g, k == 0 ? c.color : c.accent, a * 0.9f);
            Gfx.tex(g, c.sigil(), (int) (-sz / 2), (int) (-sz / 2), (int) sz, (int) sz, 128);
            Gfx.untint(g);
            m.pop();
        }
        Gfx.normalBlend();
        // emblema
        int es = (int) (Math.min(sw, sh) * 0.22f);
        Gfx.tint(g, 0xFFFFFF, a);
        Gfx.tex(g, c.emblem(), sw / 2 - es / 2, sh / 2 - es / 2 - 6, es, es, 128);
        Gfx.untint(g);
    }
}

package com.arcanelegacy.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** Helpers de desenho para HUD e telas. */
public final class Gfx {
    private Gfx() {}

    public static int argb(int rgb, int a) {
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    public static int lerp(int c1, int c2, float t) {
        int r = (int) MathHelper.lerp(t, (c1 >> 16) & 255, (c2 >> 16) & 255);
        int g = (int) MathHelper.lerp(t, (c1 >> 8) & 255, (c2 >> 8) & 255);
        int b = (int) MathHelper.lerp(t, c1 & 255, c2 & 255);
        return (r << 16) | (g << 8) | b;
    }

    public static int mul(int c, float f) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * f));
        int g = Math.min(255, (int) (((c >> 8) & 255) * f));
        int b = Math.min(255, (int) ((c & 255) * f));
        return (r << 16) | (g << 8) | b;
    }

    /** Textura quadrada de tamanho conhecido, desenhada em w x h. */
    public static void tex(DrawContext g, Identifier id, int x, int y, int w, int h, int texSize) {
        RenderSystem.enableBlend();
        g.drawTexture(id, x, y, w, h, 0, 0, texSize, texSize, texSize, texSize);
    }

    public static void tint(DrawContext g, int rgb, float a) {
        g.setShaderColor(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f, a);
    }

    public static void untint(DrawContext g) {
        g.setShaderColor(1f, 1f, 1f, 1f);
    }

    public static void additive() {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SrcFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DstFactor.ONE);
    }

    public static void normalBlend() {
        RenderSystem.defaultBlendFunc();
    }

    /** Barra com gradiente horizontal. */
    public static void bar(DrawContext g, int x, int y, int w, int h, float frac, int c1, int c2) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF05030A);
        g.fill(x, y, x + w, y + h, 0xFF1A1426);
        int fw = (int) (w * MathHelper.clamp(frac, 0f, 1f));
        for (int i = 0; i < fw; i += 2) {
            int c = lerp(c1, c2, w <= 1 ? 0 : (float) i / w);
            g.fill(x + i, y, Math.min(x + fw, x + i + 2), y + h, 0xFF000000 | c);
        }
        if (fw > 0) g.fillGradient(x, y, x + fw, y + h / 2, 0x55FFFFFF, 0x00FFFFFF);
    }

    /** Painel "vidro arcano" com borda colorida e cantos ornamentados. */
    public static void panel(DrawContext g, int x, int y, int w, int h, int accent, int alpha) {
        g.fillGradient(x, y, x + w, y + h, argb(0x120B22, alpha), argb(0x05030C, alpha));
        int line = argb(accent, 210);
        g.fill(x, y, x + w, y + 1, line);
        g.fill(x, y + h - 1, x + w, y + h, argb(accent, 120));
        g.fill(x, y, x + 1, y + h, argb(accent, 170));
        g.fill(x + w - 1, y, x + w, y + h, argb(accent, 170));
        int o = 0xFFFFFFFF;
        // cantos
        g.fill(x - 1, y - 1, x + 5, y, o);
        g.fill(x - 1, y - 1, x, y + 5, o);
        g.fill(x + w - 5, y - 1, x + w + 1, y, o);
        g.fill(x + w, y - 1, x + w + 1, y + 5, o);
        g.fill(x - 1, y + h, x + 5, y + h + 1, o);
        g.fill(x - 1, y + h - 5, x, y + h + 1, o);
        g.fill(x + w - 5, y + h, x + w + 1, y + h + 1, o);
        g.fill(x + w, y + h - 5, x + w + 1, y + h + 1, o);
    }

    public static void centered(DrawContext g, TextRenderer tr, Text t, int cx, int y, int color) {
        g.drawText(tr, t, cx - tr.getWidth(t) / 2, y, color, true);
    }

    public static void glowText(DrawContext g, TextRenderer tr, Text t, int x, int y, int color) {
        g.drawText(tr, t, x + 1, y + 1, argb(Gfx.mul(color, 0.35f), 160), false);
        g.drawText(tr, t, x, y, 0xFF000000 | color, false);
    }
}

package com.arcanelegacy.client;

import com.arcanelegacy.item.ArcaneWeaponItem;
import com.arcanelegacy.item.ModItems;
import com.arcanelegacy.item.WeaponRarity;
import com.arcanelegacy.net.ModNet;
import com.arcanelegacy.power.*;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Menu principal do mod (tecla K): 5 abas. */
public class ArcaneScreen extends Screen {
    private static final int W = 400, H = 250;
    private static int lastTab = 0;

    private int tab = lastTab;
    private float scale;
    private int ox, oy;
    private int vmx, vmy;
    private float time;
    private int selSkill = 0, selPower = -1, selAttr = 0;

    private record Btn(int x, int y, int w, int h, Runnable action) {
        boolean hit(int mx, int my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    private final List<Btn> buttons = new ArrayList<>();

    public ArcaneScreen() {
        super(Text.translatable("screen.arcane_legacy.title"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (KeyBinds.MENU.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_5) {
            tab = lastTab = keyCode - GLFW.GLFW_KEY_1;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private PowerClass cls() {
        return ClientState.powerClass();
    }

    private int accent() {
        return cls() != null ? cls().color : 0x9B6BFF;
    }

    private void sendPlain(net.minecraft.util.Identifier id) {
        ClientPlayNetworking.send(id, PacketByteBufs.create());
    }

    private void click() {
        MinecraftClient.getInstance().getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.2f));
    }

    private void button(DrawContext g, int x, int y, int w, int h, Text label, boolean enabled, Runnable r) {
        boolean hov = enabled && vmx >= x && vmy >= y && vmx < x + w && vmy < y + h;
        int a = accent();
        g.fill(x, y, x + w, y + h, enabled ? Gfx.argb(hov ? Gfx.mul(a, 0.6f) : Gfx.mul(a, 0.32f), 235) : 0xAA222230);
        g.fillGradient(x, y, x + w, y + h / 2, 0x33FFFFFF, 0x00FFFFFF);
        g.drawBorder(x, y, w, h, enabled ? Gfx.argb(hov ? 0xFFFFFF : a, 255) : 0xFF444455);
        Gfx.centered(g, textRenderer, label, x + w / 2, y + (h - 8) / 2 + 1, enabled ? 0xFFFFFFFF : 0xFF777788);
        if (enabled) buttons.add(new Btn(x, y, w, h, r));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn == 0) {
            int x = (int) ((mx - ox) / scale), y = (int) ((my - oy) / scale);
            for (Btn b : new ArrayList<>(buttons)) {
                if (b.hit(x, y)) {
                    click();
                    b.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        time = (MinecraftClient.getInstance().world != null ? MinecraftClient.getInstance().world.getTime() : 0) + delta;
        scale = MathHelper.clamp(Math.min(width / (W + 14f), height / (H + 10f)), 0.5f, 2.0f);
        ox = (int) ((width - W * scale) / 2);
        oy = (int) ((height - H * scale) / 2);
        vmx = (int) ((mouseX - ox) / scale);
        vmy = (int) ((mouseY - oy) / scale);
        buttons.clear();
        int a = accent();

        // fundo
        g.fillGradient(0, 0, width, height, 0xDD05020C, 0xEE12081F);
        MatrixStack m = g.getMatrices();
        // sigilo gigante de fundo
        if (cls() != null) {
            m.push();
            m.translate(width / 2f, height / 2f, 0);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(time * 0.35f));
            int big = (int) (Math.min(width, height) * 1.15f);
            Gfx.additive();
            Gfx.tint(g, a, 0.13f);
            Gfx.tex(g, cls().sigil(), -big / 2, -big / 2, big, big, 128);
            Gfx.untint(g);
            Gfx.normalBlend();
            m.pop();
        }

        m.push();
        m.translate(ox, oy, 0);
        m.scale(scale, scale, 1f);

        Gfx.panel(g, 0, 0, W, H, a, 235);
        header(g, a);
        tabs(g, a);
        int cy = 58;
        switch (tab) {
            case 0 -> tabCharacter(g, cy);
            case 1 -> tabPowers(g, cy);
            case 2 -> tabSkills(g, cy);
            case 3 -> tabArsenal(g, cy);
            default -> tabEvolution(g, cy);
        }
        Gfx.centered(g, textRenderer, Text.translatable("screen.arcane_legacy.hint"), W / 2, H - 11, 0xFF7C7090);
        m.pop();
    }

    private void header(DrawContext g, int a) {
        PowerClass c = cls();
        if (c != null) Gfx.tex(g, c.emblem(), 8, 5, 26, 26, 128);
        Gfx.glowText(g, textRenderer, Text.translatable("screen.arcane_legacy.title"), 40, 8, a);
        Text sub = c != null
                ? Text.literal("").append(c.displayName()).append(" • Lv " + ClientState.level + " • ").append(ArcaneManager.title(ClientState.level))
                : Text.translatable("screen.arcane_legacy.sleeping");
        g.drawText(textRenderer, sub, 40, 19, 0xFFBFB2E0, false);
        if (ClientState.points > 0) {
            Text p = Text.translatable("screen.arcane_legacy.points", ClientState.points);
            g.drawText(textRenderer, p, W - 10 - textRenderer.getWidth(p), 12, 0xFFFFE066, true);
        }
        g.fill(8, 34, W - 8, 35, Gfx.argb(a, 120));
    }

    private void tabs(DrawContext g, int a) {
        String[] keys = {"character", "powers", "skills", "arsenal", "evolution"};
        int tw = 74, gap = 4, x0 = (W - (tw * 5 + gap * 4)) / 2;
        for (int i = 0; i < 5; i++) {
            int x = x0 + i * (tw + gap), y = 38;
            boolean act = i == tab;
            boolean hov = vmx >= x && vmx < x + tw && vmy >= y && vmy < y + 16;
            g.fill(x, y, x + tw, y + 16, act ? Gfx.argb(Gfx.mul(a, 0.55f), 240) : Gfx.argb(0x1A1230, hov ? 235 : 190));
            if (act) g.fill(x, y + 15, x + tw, y + 16, 0xFFFFFFFF);
            g.drawBorder(x, y, tw, 16, Gfx.argb(act ? a : 0x4A3F6A, 255));
            Text t = Text.translatable("tab.arcane_legacy." + keys[i]);
            Gfx.centered(g, textRenderer, t, x + tw / 2, y + 4, act ? 0xFFFFFFFF : 0xFFA89CC8);
            final int idx = i;
            buttons.add(new Btn(x, y, tw, 16, () -> tab = lastTab = idx));
        }
    }

    private void wrap(DrawContext g, Text t, int x, int y, int w, int color, int maxLines) {
        List<OrderedText> lines = textRenderer.wrapLines(t, w);
        for (int i = 0; i < Math.min(lines.size(), maxLines); i++) g.drawText(textRenderer, lines.get(i), x, y + i * 10, color, false);
    }

    // ===== Aba 0: Personagem =====
    private void tabCharacter(DrawContext g, int y) {
        PowerClass c = cls();
        int a = accent();
        Gfx.panel(g, 12, y, 150, 176, a, 200);
        if (c == null) {
            Gfx.centered(g, textRenderer, Text.translatable("screen.arcane_legacy.no_class"), 87, y + 70, 0xFFE0D8FF);
            wrap(g, Text.translatable("screen.arcane_legacy.no_class.desc"), 22, y + 88, 130, 0xFFA89CC8, 6);
            return;
        }
        float bob = MathHelper.sin(time * 0.06f) * 3;
        Gfx.additive();
        MatrixStack m = g.getMatrices();
        m.push();
        m.translate(87, y + 62 + bob, 0);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(time * 0.8f));
        Gfx.tint(g, a, 0.55f);
        Gfx.tex(g, c.sigil(), -62, -62, 124, 124, 128);
        Gfx.untint(g);
        m.pop();
        Gfx.normalBlend();
        Gfx.tex(g, c.emblem(), 87 - 36, (int) (y + 62 + bob - 36), 72, 72, 128);
        Gfx.glowText(g, textRenderer, c.displayName(), 87 - textRenderer.getWidth(c.displayName()) / 2, y + 112, a);
        wrap(g, c.description(), 22, y + 126, 130, 0xFFB9ACD8, 5);

        // lado direito
        int x = 172;
        Gfx.panel(g, x, y, 216, 176, a, 200);
        Text title = ArcaneManager.title(ClientState.level);
        Gfx.glowText(g, textRenderer, Text.literal("Lv " + ClientState.level + " — ").append(title), x + 10, y + 8, a);
        float xf = ClientState.level >= 100 ? 1f : ClientState.xp / (float) ArcaneData.xpForNext(ClientState.level);
        Gfx.bar(g, x + 10, y + 24, 196, 7, xf, 0x6A3CFF, 0xD7A8FF);
        String xt = ClientState.level >= 100 ? "MAX" : ClientState.xp + " / " + ArcaneData.xpForNext(ClientState.level) + " XP";
        g.drawText(textRenderer, xt, x + 108 - textRenderer.getWidth(xt) / 2, y + 33, 0xFFD8CCFF, true);
        Gfx.bar(g, x + 10, y + 46, 196, 6, ClientState.mana / Math.max(1f, ClientState.maxMana), Gfx.mul(c.color, 0.5f), c.accent);
        g.drawText(textRenderer, Text.translatable("stat.arcane_legacy.mana", (int) ClientState.mana, (int) ClientState.maxMana), x + 10, y + 55, 0xFF9FD3FF, true);

        // atributos
        Attr[] at = Attr.values();
        int[] cols = {0xFFB84A, 0x6AF0FF, 0x9AA8FF, 0xD96BFF, 0x6BFF9A};
        for (int i = 0; i < 5; i++) {
            int yy = y + 72 + i * 14;
            g.drawText(textRenderer, at[i].displayName(), x + 10, yy, 0xFFE4DAFF, false);
            Gfx.bar(g, x + 80, yy + 1, 100, 6, Math.min(1f, ClientState.attrs[i] / 100f), Gfx.mul(cols[i], 0.5f), cols[i]);
            g.drawText(textRenderer, String.valueOf(ClientState.attrs[i]), x + 186, yy, 0xFFFFFFFF, true);
        }
        // transformação
        int stage = ArcaneData.stageForLevel(ClientState.level);
        Text ts = stage <= 0 ? Text.translatable("screen.arcane_legacy.transform.locked")
                : Text.translatable("screen.arcane_legacy.transform.stage", Text.translatable("transform.arcane_legacy.name." + stage));
        g.drawText(textRenderer, ts, x + 10, y + 146, stage > 0 ? 0xFFFFD27A : 0xFF8A7FAA, true);
        Text st = ClientState.transformed()
                ? Text.translatable("screen.arcane_legacy.transform.active", (ClientState.transformEnd - ClientState.now()) / 20)
                : (stage > 0 ? Text.translatable("screen.arcane_legacy.transform.press", KeyBinds.TRANSFORM.getBoundKeyLocalizedText()) : Text.empty());
        g.drawText(textRenderer, st, x + 10, y + 158, ClientState.transformed() ? 0xFF7CFFB0 : 0xFFBFB2E0, false);
    }

    // ===== Aba 1: Poderes =====
    private void tabPowers(DrawContext g, int y) {
        PowerClass[] all = PowerClass.values();
        int cw = 94, ch = 66, gx = 6, x0 = 12;
        int hover = -1;
        for (int i = 0; i < 8; i++) {
            int x = x0 + (i % 4) * (cw + gx), yy = y + (i / 4) * (ch + 6);
            PowerClass c = all[i];
            boolean mine = ClientState.cls == i;
            boolean hov = vmx >= x && vmx < x + cw && vmy >= yy && vmy < yy + ch;
            if (hov) hover = i;
            Gfx.panel(g, x, yy, cw, ch, mine ? 0xFFFFFF : (hov ? c.color : Gfx.mul(c.color, 0.45f)), mine ? 245 : 200);
            if (mine) {
                Gfx.additive();
                Gfx.tint(g, c.color, 0.35f + 0.15f * MathHelper.sin(time * 0.1f));
                g.fill(x + 1, yy + 1, x + cw - 1, yy + ch - 1, Gfx.argb(c.color, 40));
                Gfx.untint(g);
                Gfx.normalBlend();
            }
            if (!mine && ClientState.awakened()) Gfx.tint(g, 0x888899, 0.7f);
            Gfx.tex(g, c.emblem(), x + cw / 2 - 18, yy + 5, 36, 36, 128);
            Gfx.untint(g);
            Text n = c.displayName();
            g.drawText(textRenderer, n, x + cw / 2 - textRenderer.getWidth(n) / 2, yy + 45, mine ? 0xFFFFFFFF : 0xFFCFC4EE, true);
            Text sub = Text.translatable("class.arcane_legacy." + c.id + ".tag");
            g.drawText(textRenderer, sub, x + cw / 2 - textRenderer.getWidth(sub) / 2, yy + 55, Gfx.argb(c.color, 255), false);
        }
        if (hover >= 0) selPower = hover;
        int py = y + 2 * (ch + 6);
        Gfx.panel(g, 12, py, W - 24, 176 - 2 * (ch + 6), accent(), 200);
        PowerClass sel = selPower >= 0 ? all[selPower] : (cls() != null ? cls() : null);
        if (sel != null) {
            Gfx.glowText(g, textRenderer, sel.displayName(), 20, py + 6, sel.color);
            wrap(g, sel.description(), 20, py + 18, W - 40, 0xFFD2C8F0, 2);
            if (ClientState.awakened() && selPower != ClientState.cls)
                g.drawText(textRenderer, Text.translatable("screen.arcane_legacy.one_class"), 20, py + 40, 0xFFFF8A8A, false);
        } else {
            wrap(g, Text.translatable("screen.arcane_legacy.powers.hint"), 20, py + 8, W - 40, 0xFFD2C8F0, 3);
        }
    }

    // ===== Aba 2: Habilidades =====
    private void tabSkills(DrawContext g, int y) {
        PowerClass c = cls();
        int a = accent();
        PowerClass show = c != null ? c : PowerClass.ABISMO;
        Gfx.panel(g, 12, y, W - 24, 176, a, 200);
        Text head = Text.translatable("screen.arcane_legacy.skill_tree", show.displayName());
        Gfx.glowText(g, textRenderer, head, 22, y + 6, show.color);
        int nodeY = y + 52, step = 74, x0 = 50;
        // linhas
        for (int i = 0; i < 4; i++) {
            boolean ok = c != null && ClientState.level >= Ability.LEVELS[i + 1];
            int x1 = x0 + i * step + 22, x2 = x0 + (i + 1) * step - 22;
            g.fill(x1, nodeY + 21, x2, nodeY + 23, ok ? Gfx.argb(show.color, 255) : 0xFF3A3250);
            if (ok) {
                float p = (time * 0.04f + i * 0.2f) % 1f;
                int px = (int) (x1 + (x2 - x1) * p);
                g.fill(px - 1, nodeY + 20, px + 2, nodeY + 24, 0xFFFFFFFF);
            }
        }
        for (int i = 0; i < 5; i++) {
            int nx = x0 + i * step - 22;
            boolean unlocked = c != null && ClientState.level >= Ability.LEVELS[i];
            boolean sel = selSkill == i;
            boolean hov = vmx >= nx && vmx < nx + 44 && vmy >= nodeY && vmy < nodeY + 44;
            if (hov) selSkill = i;
            int fc = unlocked ? show.color : 0x4A4560;
            if (unlocked) {
                Gfx.additive();
                Gfx.tint(g, show.color, 0.25f + 0.15f * MathHelper.sin(time * 0.1f + i));
                Gfx.tex(g, show.sigil(), nx - 10, nodeY - 10, 64, 64, 128);
                Gfx.untint(g);
                Gfx.normalBlend();
            }
            g.fill(nx - 2, nodeY - 2, nx + 46, nodeY + 46, 0xFF000000 | Gfx.mul(fc, 0.55f));
            g.fill(nx, nodeY, nx + 44, nodeY + 44, 0xFF0C0716);
            if (!unlocked) Gfx.tint(g, 0x555566, 0.6f);
            Gfx.tex(g, show.abilityIcon(i), nx + 2, nodeY + 2, 40, 40, 64);
            Gfx.untint(g);
            if (sel) g.drawBorder(nx - 3, nodeY - 3, 50, 50, 0xFFFFFFFF);
            Text n = Ability.of(show, i).name();
            List<OrderedText> lines = textRenderer.wrapLines(n, 70);
            for (int l = 0; l < Math.min(2, lines.size()); l++) {
                int lw = textRenderer.getWidth(lines.get(l));
                g.drawText(textRenderer, lines.get(l), nx + 22 - lw / 2, nodeY + 52 + l * 9, unlocked ? 0xFFFFFFFF : 0xFF8A7FAA, true);
            }
            Text lv = Text.literal("Lv " + Ability.LEVELS[i]);
            g.drawText(textRenderer, lv, nx + 22 - textRenderer.getWidth(lv) / 2, nodeY - 12, unlocked ? 0xFFFFE066 : 0xFF77708F, true);
        }
        // detalhes
        Ability ab = Ability.of(show, selSkill);
        int dy = y + 126;
        g.fill(18, dy - 4, W - 18, dy - 3, Gfx.argb(show.color, 110));
        Gfx.glowText(g, textRenderer, ab.name(), 22, dy, show.color);
        Text meta = ab.passive() ? Text.translatable("screen.arcane_legacy.passive")
                : Text.translatable("screen.arcane_legacy.cost", selSkill == 0 && show == PowerClass.SANGUINEO ? Text.translatable("screen.arcane_legacy.blood").getString() : String.valueOf(ab.mana()), String.format("%.1f", ab.cooldown() / 20f))
                .copy().append(Text.literal("   [" + KeyBinds.CAST[selSkill].getBoundKeyLocalizedText().getString() + "]"));
        g.drawText(textRenderer, meta, W - 22 - textRenderer.getWidth(meta), dy, 0xFF9FD3FF, true);
        wrap(g, ab.description(), 22, dy + 12, W - 48, 0xFFD2C8F0, 3);
    }

    // ===== Aba 3: Arsenal =====
    private void tabArsenal(DrawContext g, int y) {
        int a = accent();
        MinecraftClient mc = MinecraftClient.getInstance();
        ItemStack st = mc.player.getMainHandStack();
        Gfx.panel(g, 12, y, 200, 176, a, 200);
        if (st.getItem() instanceof ArcaneWeaponItem w) {
            MatrixStack m = g.getMatrices();
            m.push();
            m.translate(24, y + 12, 0);
            m.scale(3.5f, 3.5f, 1f);
            g.drawItem(st, 0, 0);
            m.pop();
            Text name = st.getName();
            g.drawText(textRenderer, name, 90, y + 12, 0xFFFFFFFF, true);
            g.drawText(textRenderer, Text.translatable("rarity.arcane_legacy." + w.rarity.id).formatted(w.rarity.color), 90, y + 24, 0xFFFFFFFF, true);
            g.drawText(textRenderer, Text.translatable("tooltip.arcane_legacy.damage", String.format("%.1f", 1 + w.weaponPower(st))), 90, y + 36, 0xFF8FB8FF, true);
            int up = ArcaneWeaponItem.upgrade(st);
            g.drawText(textRenderer, Text.translatable("tooltip.arcane_legacy.upgrade", up, ArcaneWeaponItem.MAX_UPGRADE), 90, y + 48, 0xFFFFE066, true);
            Gfx.bar(g, 24, y + 72, 176, 6, up / (float) ArcaneWeaponItem.MAX_UPGRADE, 0xAA6A00, 0xFFE066);
            wrap(g, Text.translatable("tooltip.arcane_legacy.weapon." + w.type.id + ".desc"), 24, y + 86, 176, 0xFFC9BCEB, 3);
            int ess = (up + 1) * 2, hearts = up >= 5 ? 1 : 0;
            boolean max = up >= ArcaneWeaponItem.MAX_UPGRADE;
            int haveE = ArcaneWeaponItem.count(mc.player, ModItems.ESSENCE), haveH = ArcaneWeaponItem.count(mc.player, ModItems.BOSS_HEART);
            boolean can = !max && (mc.player.isCreative() || (haveE >= ess && haveH >= hearts));
            if (!max) {
                g.drawText(textRenderer, Text.translatable("screen.arcane_legacy.cost_essence", ess, haveE), 24, y + 124, haveE >= ess ? 0xFF9FFFB8 : 0xFFFF8A8A, true);
                if (hearts > 0) g.drawText(textRenderer, Text.translatable("screen.arcane_legacy.cost_heart", hearts, haveH), 24, y + 135, haveH >= hearts ? 0xFF9FFFB8 : 0xFFFF8A8A, true);
            }
            button(g, 24, y + 150, 176, 18, max ? Text.translatable("screen.arcane_legacy.upgrade_max") : Text.translatable("screen.arcane_legacy.upgrade"), can, () -> sendPlain(ModNet.UPGRADE));
        } else {
            Gfx.centered(g, textRenderer, Text.translatable("screen.arcane_legacy.hold_weapon"), 112, y + 70, 0xFFE0D8FF);
            wrap(g, Text.translatable("screen.arcane_legacy.hold_weapon.desc"), 24, y + 90, 176, 0xFFA89CC8, 5);
        }
        // raridades
        Gfx.panel(g, 222, y, 166, 176, a, 200);
        Gfx.glowText(g, textRenderer, Text.translatable("screen.arcane_legacy.rarities"), 232, y + 7, a);
        WeaponRarity[] rs = WeaponRarity.values();
        for (int i = 0; i < rs.length; i++) {
            int yy = y + 24 + i * 24;
            int col = 0xFF000000 | (rs[i].color.getColorValue() == null ? 0xFFFFFF : rs[i].color.getColorValue());
            g.fill(232, yy, 234, yy + 18, col);
            g.fillGradient(234, yy, 378, yy + 18, Gfx.argb(col, 70), 0x00000000);
            g.drawText(textRenderer, Text.translatable("rarity.arcane_legacy." + rs[i].id), 240, yy + 2, col, true);
            g.drawText(textRenderer, Text.translatable("screen.arcane_legacy.rarity_stats", String.format("%.1f", rs[i].damageBonus), rs[i].durability), 240, yy + 10, 0xFFA89CC8, false);
        }
        g.drawText(textRenderer, Text.translatable("screen.arcane_legacy.arsenal_note"), 232, y + 166, 0xFF7C7090, false);
    }

    // ===== Aba 4: Evolução =====
    private void tabEvolution(DrawContext g, int y) {
        int a = accent();
        Gfx.panel(g, 12, y, 212, 176, a, 200);
        Gfx.glowText(g, textRenderer, Text.translatable("screen.arcane_legacy.attributes"), 22, y + 7, a);
        Text pt = Text.translatable("screen.arcane_legacy.points", ClientState.points);
        g.drawText(textRenderer, pt, 214 - textRenderer.getWidth(pt), y + 7, ClientState.points > 0 ? 0xFFFFE066 : 0xFF8A7FAA, true);
        Attr[] at = Attr.values();
        int[] cols = {0xFFB84A, 0x6AF0FF, 0x9AA8FF, 0xD96BFF, 0x6BFF9A};
        for (int i = 0; i < 5; i++) {
            int yy = y + 24 + i * 22;
            boolean hov = vmx >= 18 && vmx < 220 && vmy >= yy - 2 && vmy < yy + 20;
            if (hov) selAttr = i;
            if (selAttr == i) g.fill(16, yy - 3, 220, yy + 19, Gfx.argb(cols[i], 30));
            g.drawText(textRenderer, at[i].displayName(), 22, yy, 0xFFFFFFFF, true);
            Gfx.bar(g, 22, yy + 11, 100, 5, Math.min(1f, ClientState.attrs[i] / 100f), Gfx.mul(cols[i], 0.5f), cols[i]);
            g.drawText(textRenderer, String.valueOf(ClientState.attrs[i]), 128, yy + 8, 0xFFFFFFFF, true);
            final int idx = i;
            boolean can = ClientState.points > 0 && ClientState.awakened();
            button(g, 156, yy + 1, 28, 15, Text.literal("+1"), can, () -> send(idx, 1));
            button(g, 187, yy + 1, 28, 15, Text.literal("+5"), can, () -> send(idx, 5));
        }
        wrap(g, at[selAttr].description(), 22, y + 138, 196, 0xFFC9BCEB, 4);

        // títulos
        Gfx.panel(g, 232, y, 156, 176, a, 200);
        Gfx.glowText(g, textRenderer, Text.translatable("screen.arcane_legacy.titles"), 242, y + 7, a);
        int[] lv = {1, 10, 25, 50, 75, 100};
        for (int i = 0; i < 6; i++) {
            int yy = y + 22 + i * 16;
            boolean reached = ClientState.level >= lv[i];
            boolean cur = ArcaneManager.titleIndex(ClientState.level) == i;
            if (cur) g.fill(236, yy - 2, 384, yy + 12, Gfx.argb(a, 60));
            g.fill(240, yy + 2, 246, yy + 8, reached ? 0xFFFFE066 : 0xFF3A3250);
            g.drawText(textRenderer, Text.translatable("title.arcane_legacy." + i), 252, yy, reached ? 0xFFFFFFFF : 0xFF7C7090, true);
            Text l = Text.literal("Lv " + lv[i]);
            g.drawText(textRenderer, l, 380 - textRenderer.getWidth(l), yy, reached ? 0xFFFFE066 : 0xFF6A6285, false);
        }
        int stage = ArcaneData.stageForLevel(ClientState.level);
        g.fill(240, y + 120, 380, y + 121, Gfx.argb(a, 100));
        g.drawText(textRenderer, Text.translatable("screen.arcane_legacy.transformations"), 242, y + 126, 0xFFFFD27A, true);
        String[] n = {"25", "50", "75", "100"};
        for (int i = 0; i < 4; i++) {
            boolean ok = stage > i;
            g.drawText(textRenderer, Text.translatable("transform.arcane_legacy.name." + (i + 1)).copy().append(" (" + n[i] + ")"), 242, y + 138 + i * 9, ok ? 0xFF9FFFB8 : 0xFF6A6285, false);
        }
        boolean can = ClientState.awakened() && Math.min(3, stage) > 0;
        button(g, 242, y + 164 - 0, 136, 10, ClientState.transformed() ? Text.translatable("screen.arcane_legacy.deactivate") : Text.translatable("screen.arcane_legacy.activate"), can, () -> sendPlain(ModNet.TRANSFORM));
    }

    private void send(int attr, int amount) {
        PacketByteBuf b = PacketByteBufs.create();
        b.writeVarInt(attr);
        b.writeVarInt(amount);
        ClientPlayNetworking.send(ModNet.ALLOC, b);
    }
}

package com.arcanelegacy.client;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class KeyBinds {
    private KeyBinds() {}

    public static final String CAT = "category.arcane_legacy";
    public static KeyBinding MENU, TRANSFORM;
    public static final KeyBinding[] CAST = new KeyBinding[5];

    private static KeyBinding k(String name, int key) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.arcane_legacy." + name, InputUtil.Type.KEYSYM, key, CAT));
    }

    public static void register() {
        MENU = k("menu", GLFW.GLFW_KEY_K);
        TRANSFORM = k("transform", GLFW.GLFW_KEY_G);
        int[] keys = {GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V, GLFW.GLFW_KEY_B};
        for (int i = 0; i < 5; i++) CAST[i] = k("cast" + (i + 1), keys[i]);
    }
}

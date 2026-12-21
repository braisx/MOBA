package com.arcanelegacy.client;

import com.arcanelegacy.ModParticles;
import com.arcanelegacy.client.render.ArcaneAuraFeature;
import com.arcanelegacy.client.render.BossRenderer;
import com.arcanelegacy.client.render.SparkParticle;
import com.arcanelegacy.entity.BossKind;
import com.arcanelegacy.entity.ModEntities;
import com.arcanelegacy.net.ModNet;
import com.arcanelegacy.power.PowerClass;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.EmptyEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;

public class ArcaneLegacyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyBinds.register();

        ClientPlayNetworking.registerGlobalReceiver(ModNet.SYNC, (client, handler, buf, sender) -> ClientState.read(buf));
        ClientPlayNetworking.registerGlobalReceiver(ModNet.AWAKEN, (client, handler, buf, sender) -> {
            int c = buf.readVarInt();
            client.execute(() -> {
                ClientState.awakenCls = c;
                ClientState.awakenStart = ClientState.now();
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> {
            ClientState.cls = -1;
            ClientState.level = 1;
        });

        HudRenderCallback.EVENT.register(HudRenderer::render);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            while (KeyBinds.MENU.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new ArcaneScreen());
            }
            if (!ClientState.awakened() || client.currentScreen != null) {
                for (var k : KeyBinds.CAST) while (k.wasPressed()) { }
                while (KeyBinds.TRANSFORM.wasPressed()) { }
                return;
            }
            for (int i = 0; i < 5; i++) {
                while (KeyBinds.CAST[i].wasPressed()) {
                    var b = PacketByteBufs.create();
                    b.writeVarInt(i);
                    ClientPlayNetworking.send(ModNet.CAST, b);
                }
            }
            while (KeyBinds.TRANSFORM.wasPressed()) ClientPlayNetworking.send(ModNet.TRANSFORM, PacketByteBufs.create());
        });

        // entidades
        EntityRendererRegistry.register(ModEntities.BOLT, EmptyEntityRenderer::new);
        for (BossKind k : BossKind.values()) {
            EntityRendererRegistry.register(ModEntities.BOSSES.get(k), ctx -> new BossRenderer(ctx, k));
        }

        // partículas
        for (PowerClass c : PowerClass.values()) {
            final int color = c.color;
            ParticleFactoryRegistry.getInstance().register(ModParticles.SPARK[c.ordinal()],
                    sprites -> (type, world, x, y, z, vx, vy, vz) -> new SparkParticle(world, x, y, z, vx, vy, vz, sprites, color));
        }

        // aura/sigilo nos jogadores
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof PlayerEntityRenderer pr) helper.register(new ArcaneAuraFeature(pr));
        });
    }
}

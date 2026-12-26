package com.skybomb.client;

import com.skybomb.BlastPayload;
import com.skybomb.SkyBomb;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;

public class SkyBombClient implements ClientModInitializer {
    private static final int TIME = 100;
    private static int ticks;
    private static float strength;
    private static float lastYaw, lastPitch;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(BlastPayload.TYPE, (payload, context) -> {
            strength = payload.strength();
            ticks = TIME;
        });

        // هزة الشاشة
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                ticks = 0;
                lastYaw = lastPitch = 0;
                return;
            }
            float yaw = 0, pitch = 0;
            if (ticks > 0) {
                ticks--;
                float power = 6f * strength * ticks / TIME;
                yaw = (float) (Math.random() * 2 - 1) * power;
                pitch = (float) (Math.random() * 2 - 1) * power;
            }
            client.player.setYRot(client.player.getYRot() - lastYaw + yaw);
            client.player.setXRot(client.player.getXRot() - lastPitch + pitch);
            lastYaw = yaw;
            lastPitch = pitch;
        });

        // الومضة البيضا ثم البرتقالية
        HudElementRegistry.addLast(SkyBomb.id("flash"), (graphics, delta) -> {
            if (ticks <= 0) return;
            float t = ticks / (float) TIME;
            boolean white = t > 0.8f;
            int alpha = (int) (255 * strength * (white ? (t - 0.8f) * 5 : t * 0.45f));
            if (t > 0.6f && !white) alpha = (int) (255 * strength * 0.35f);
            int color = white ? 0xFFFFFF : 0xFF6A00;
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), (Math.min(255, alpha) << 24) | color);
        });
    }
}

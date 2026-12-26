package com.skybomb;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Strikes {
    private static final int FALL = 200;      // 10 ثواني
    private static final int CLOUD = 240;
    private static final double HEIGHT = 120;
    private static final List<Strike> ACTIVE = new ArrayList<>();
    private static int nextId;

    private static class Strike {
        ServerLevel level;
        Vec3 target;
        String tag;
        int age;
    }

    public static void launch(ServerLevel level, Vec3 target) {
        Strike s = new Strike();
        s.level = level;
        s.target = target;
        s.tag = "skybomb_" + System.currentTimeMillis() + "_" + nextId++;
        ACTIVE.add(s);
        Vec3 top = target.add(0, HEIGHT, 0);
        part(s, top, "iron_block", -0.75f, 0f, -0.75f, 1.5f, 4f, 1.5f);
        part(s, top, "tnt", -0.5f, -1.2f, -0.5f, 1f, 1.2f, 1f);
        part(s, top, "red_concrete", -1.6f, 3f, -0.15f, 3.2f, 1.4f, 0.3f);
        part(s, top, "red_concrete", -0.15f, 3f, -1.6f, 0.3f, 1.4f, 3.2f);
        sound(level, target, SoundEvents.BEACON_ACTIVATE, 8f, 0.5f);
    }

    private static void part(Strike s, Vec3 p, String block, float x, float y, float z, float sx, float sy, float sz) {
        command(s, String.format(Locale.ROOT,
                "summon minecraft:block_display %.2f %.2f %.2f {Tags:[\"%s\"],teleport_duration:2,view_range:8.0f,"
                        + "brightness:{sky:15,block:15},block_state:{id:\"minecraft:%s\"},transformation:{"
                        + "left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
                        + "translation:[%ff,%ff,%ff],scale:[%ff,%ff,%ff]}}",
                p.x, p.y, p.z, s.tag, block, x, y, z, sx, sy, sz));
    }

    private static void command(Strike s, String cmd) {
        var server = s.level.getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
                "execute in " + s.level.dimension().identifier() + " run " + cmd);
    }

    public static void tick() {
        ACTIVE.removeIf(s -> {
            s.age++;
            if (s.age < FALL) fall(s);
            else if (s.age == FALL) impact(s);
            else cloud(s, s.age - FALL);
            return s.age >= FALL + CLOUD;
        });
    }

    public static void clear() {
        ACTIVE.clear();
    }

    private static void fall(Strike s) {
        double t = s.age / (double) FALL;
        Vec3 p = s.target.add(0, HEIGHT * (1 - t * t), 0);
        command(s, String.format(Locale.ROOT, "tp @e[tag=%s] %.2f %.2f %.2f", s.tag, p.x, p.y, p.z));
        spawn(s.level, ParticleTypes.FLAME, p.add(0, 5, 0), 25, 0.4, 1.0, 0.4, 0.05);
        spawn(s.level, ParticleTypes.CAMPFIRE_COSY_SMOKE, p.add(0, 6, 0), 4, 0.3, 0.5, 0.3, 0.01);
        // دائرة الهدف على الأرض
        if (s.age % 4 == 0) ring(s, ParticleTypes.SOUL_FIRE_FLAME, 0.3, 6 * (1 - t) + 2, 48, 0);
        int gap = s.age < 140 ? 20 : 5;
        if (s.age % gap == 0) sound(s.level, s.target, SoundEvents.NOTE_BLOCK_PLING.value(), 6f, s.age < 140 ? 1f : 1.8f);
        if (s.age % 20 == 1) {
            int left = (FALL - s.age + 19) / 20;
            for (ServerPlayer player : s.level.players()) {
                player.sendOverlayMessage(Component.literal("§c§l☢ الاصطدام بعد " + left + " ☢"));
            }
        }
    }

    private static void impact(Strike s) {
        command(s, "kill @e[tag=" + s.tag + "]");
        Vec3 c = s.target;
        s.level.explode(null, c.x, c.y + 1, c.z, 16f, Level.ExplosionInteraction.TNT);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            s.level.explode(null, c.x + Math.cos(a) * 9, c.y, c.z + Math.sin(a) * 9, 7f, Level.ExplosionInteraction.TNT);
        }
        spawn(s.level, ParticleTypes.EXPLOSION_EMITTER, c.add(0, 3, 0), 20, 6, 3, 6, 0);
        spawn(s.level, ParticleTypes.LAVA, c.add(0, 2, 0), 150, 6, 2, 6, 0);
        sound(s.level, c, SoundEvents.LIGHTNING_BOLT_THUNDER, 20f, 0.5f);
        sound(s.level, c, SoundEvents.GENERIC_EXPLODE.value(), 20f, 0.5f);
        for (ServerPlayer player : s.level.players()) {
            double dist = Math.sqrt(player.distanceToSqr(c));
            if (dist < 250) {
                ServerPlayNetworking.send(player, new BlastPayload((float) Math.max(0.2, 1 - dist / 250)));
            }
        }
    }

    private static void cloud(Strike s, int age) {
        Vec3 c = s.target;
        double rise = Math.min(1, age / 100.0);
        double top = 6 + 30 * rise;
        // موجة الصدمة
        if (age <= 30) ring(s, ParticleTypes.CLOUD, 1, age * 1.6, 90, 0.05);
        if (age % 3 != 0) return;
        // الساق
        for (double y = 0; y < top; y += 2) {
            spawn(s.level, ParticleTypes.CAMPFIRE_COSY_SMOKE, c.add(0, y, 0), 3, 1.6, 0.8, 1.6, 0.005);
            if (age < 100) spawn(s.level, ParticleTypes.FLAME, c.add(0, y, 0), 3, 1.2, 0.8, 1.2, 0.02);
        }
        // راس الفطر
        double radius = 4 + 10 * rise;
        for (double r = radius; r > 1; r -= 3.5) {
            double h = top + (radius - r) * 0.6;
            ring(s, ParticleTypes.LARGE_SMOKE, h, r, (int) (r * 3), 0.02);
            ring(s, ParticleTypes.CAMPFIRE_COSY_SMOKE, h + 1, r, (int) r, 0.005);
            if (age < 120) ring(s, ParticleTypes.FLAME, h - 1, r * 0.8, (int) (r * 2), 0.03);
        }
    }

    private static void ring(Strike s, ParticleOptions type, double height, double radius, int points, double speed) {
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2 / points;
            spawn(s.level, type, s.target.add(Math.cos(a) * radius, height, Math.sin(a) * radius), 1, 0.3, 0.3, 0.3, speed);
        }
    }

    private static void spawn(ServerLevel level, ParticleOptions type, Vec3 p, int count, double dx, double dy, double dz, double speed) {
        level.sendParticles(type, true, true, p.x, p.y, p.z, count, dx, dy, dz, speed);
    }

    private static void sound(ServerLevel level, Vec3 p, net.minecraft.sounds.SoundEvent event, float volume, float pitch) {
        level.playSound(null, p.x, p.y, p.z, event, SoundSource.PLAYERS, volume, pitch);
    }
}

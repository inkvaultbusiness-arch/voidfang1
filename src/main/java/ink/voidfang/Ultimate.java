package ink.voidfang;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import com.geckolib.animatable.GeoItem;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Server side: targeting, timing, particles, sound and damage. */
public final class Ultimate {
    public static final int LENGTH = 180, DETONATE = 150, COOLDOWN = 600;

    private static final class Run {
        LivingEntity target;
        Vec3 pos;
        int age;
    }

    private static final Map<UUID, Run> RUNS = new HashMap<>();
    private static final Map<UUID, Integer> READY_AT = new HashMap<>();
    private static final DustParticleOptions VIOLET = new DustParticleOptions(0x9B3CFF, 2.0f);
    private static final DustParticleOptions CYAN = new DustParticleOptions(0x63E8FF, 1.2f);

    static void register() {
        ServerPlayNetworking.registerGlobalReceiver(Net.Cast.TYPE, (payload, context) -> cast(context.player()));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Iterator<Map.Entry<UUID, Run>> it = RUNS.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Run> e = it.next();
                ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
                if (p == null || !p.isAlive() || tick(p, e.getValue())) {
                    for (ServerLevel level : server.getAllLevels()) SpiritBlades.clear(level, e.getKey());
                    it.remove();
                }
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (ServerLevel level : server.getAllLevels()) RUNS.keySet().forEach(id -> SpiritBlades.clear(level, id));
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> { RUNS.clear(); READY_AT.clear(); });
    }

    private static void cast(ServerPlayer p) {
        if (!p.getMainHandItem().is(Voidfang.KATANA) || p.isSpectator() || RUNS.containsKey(p.getUUID())) return;
        ServerLevel level = (ServerLevel) p.level();
        int now = level.getServer().getTickCount();
        int wait = READY_AT.getOrDefault(p.getUUID(), 0) - now;
        if (wait > 0) {
            p.sendSystemMessage(Component.literal("Voidfang recharging: " + (wait / 20 + 1) + "s"));
            return;
        }
        // Nearest living thing within 24 blocks, roughly where the player is looking. Players are never targeted.
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity best = level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(24),
                        t -> t != p && t.isAlive() && !(t instanceof ServerPlayer) && p.hasLineOfSight(t)
                                && t.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > 0.93)
                .stream().min(Comparator.comparingDouble(t -> t.distanceToSqr(p))).orElse(null);
        if (best == null) {
            p.sendSystemMessage(Component.literal("Voidfang: look at a mob within 24 blocks"));
            return;
        }
        Run run = new Run();
        run.target = best;
        run.pos = best.position();
        RUNS.put(p.getUUID(), run);
        READY_AT.put(p.getUUID(), now + COOLDOWN);
        p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, LENGTH, 4, false, false));
        best.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, DETONATE, 9, false, false));
        Net.Play play = new Net.Play(p.getId(), best.getId());
        ServerPlayNetworking.send(p, play);
        for (ServerPlayer other : PlayerLookup.tracking(p)) if (other != p) ServerPlayNetworking.send(other, play);
        KatanaItem katana = (KatanaItem) Voidfang.KATANA;
        katana.triggerAnim(p, GeoItem.getOrAssignId(p.getMainHandItem(), level), "main", "ult");
    }

    private static boolean tick(ServerPlayer p, Run r) {
        ServerLevel level = (ServerLevel) p.level();
        int t = r.age++;
        if (r.target.isAlive()) {
            r.pos = r.target.position();
            if (t < DETONATE) r.target.setDeltaMovement(Vec3.ZERO);
        }
        Vec3 me = p.position().add(0, 1, 0), foe = r.pos.add(0, 1, 0);

        if (t == 0) level.playSound(null, me.x, me.y, me.z, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 2f, 0.6f);
        if (t < 70) {                       // void vortex tightening around the caster
            double radius = 4.0 - t * 0.045;
            for (int arm = 0; arm < 4; arm++) {
                double a = t * 0.35 + arm * Math.PI / 2;
                spawn(level, VIOLET, me.add(Math.cos(a) * radius, -1 + t * 0.03, Math.sin(a) * radius), 4, 0.1, 0);
                spawn(level, ParticleTypes.REVERSE_PORTAL, me.add(Math.cos(a) * radius, 0, Math.sin(a) * radius), 3, 0.2, 0.02);
            }
        }
        if (t >= 30 && t < DETONATE && t % 4 == 0) bolt(level, me.add(rand(level, 4), 7, rand(level, 4)), me);
        if (t == 40) level.playSound(null, me.x, me.y, me.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2f, 1.4f);
        if (t >= 70 && t < 122 && t % 8 == 6) {   // slashes across the target
            Vec3 d = new Vec3(rand(level, 1), rand(level, 0.7), rand(level, 1)).normalize().scale(3.5);
            line(level, CYAN, foe.subtract(d), foe.add(d), 40);
            line(level, ParticleTypes.END_ROD, foe.subtract(d), foe.add(d), 14);
            spawn(level, ParticleTypes.SWEEP_ATTACK, foe, 2, 0.6, 0);
            level.playSound(null, foe.x, foe.y, foe.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2f, 0.6f + (t - 70) * 0.015f);
        }
        if (t >= 70 && t < 118 && t % 8 == 0) {   // a ring of phantom blades forms one by one
            double a = (t - 70) / 8 * Math.PI / 3;
            SpiritBlades.summon(level, p.getUUID(), "ring", r.pos.add(Math.cos(a) * 4, 3.5, Math.sin(a) * 4), 2.5f);
        }
        if (t == 112) SpiritBlades.summon(level, p.getUUID(), "giant", r.pos.add(0, 20, 0), 12f);
        if (t == 130) SpiritBlades.plunge(level, p.getUUID(), "ring", foe);
        if (t == 144) SpiritBlades.plunge(level, p.getUUID(), "giant", r.pos.add(0, 6, 0));
        if (t == 170) SpiritBlades.clear(level, p.getUUID());
        if (t >= 122 && t < DETONATE) spawn(level, ParticleTypes.SQUID_INK, foe, 6, 1.5, 0);
        if (t == DETONATE) {
            spawn(level, ParticleTypes.EXPLOSION_EMITTER, foe, 3, 1.0, 0);
            spawn(level, ParticleTypes.SONIC_BOOM, foe, 6, 1.2, 0);
            spawn(level, ParticleTypes.END_ROD, foe, 300, 0.3, 0.9);
            spawn(level, ParticleTypes.ELECTRIC_SPARK, foe, 300, 0.5, 1.5);
            for (int i = 0; i < 10; i++) bolt(level, foe.add(rand(level, 8), 12, rand(level, 8)), foe);
            level.playSound(null, foe.x, foe.y, foe.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 4f, 0.6f);
            level.playSound(null, foe.x, foe.y, foe.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 4f, 0.7f);
            // Mobs only, so no friendly fire and no block damage.
            for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, r.target.getBoundingBox().inflate(5),
                    v -> v.isAlive() && !(v instanceof ServerPlayer))) {
                v.hurtServer(level, level.damageSources().playerAttack(p), v == r.target ? 100f : 30f);
            }
        }
        if (t > DETONATE) {                  // expanding shockwave ring
            double radius = (t - DETONATE) * 0.6;
            for (int i = 0; i < 40; i++) {
                double a = i * Math.PI / 20;
                spawn(level, VIOLET, r.pos.add(Math.cos(a) * radius, 0.2, Math.sin(a) * radius), 1, 0.1, 0);
            }
        }
        return r.age >= LENGTH;
    }

    private static double rand(ServerLevel level, double spread) {
        return (level.getRandom().nextDouble() - 0.5) * 2 * spread;
    }

    private static void spawn(ServerLevel level, ParticleOptions type, Vec3 at, int count, double spread, double speed) {
        level.sendParticles(type, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    private static void line(ServerLevel level, ParticleOptions type, Vec3 a, Vec3 b, int steps) {
        for (int i = 0; i <= steps; i++) spawn(level, type, a.lerp(b, i / (double) steps), 1, 0, 0);
    }

    private static void bolt(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 last = from;
        for (int i = 1; i <= 7; i++) {
            Vec3 next = from.lerp(to, i / 7.0);
            if (i < 7) next = next.add(rand(level, 0.8), rand(level, 0.4), rand(level, 0.8));
            line(level, ParticleTypes.ELECTRIC_SPARK, last, next, 6);
            last = next;
        }
    }
}

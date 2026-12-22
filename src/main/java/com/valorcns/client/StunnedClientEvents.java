package com.valorcns.client;

import com.valorcns.ValorCnsMod;
import com.valorcns.effect.AirborneEvents;
import com.valorcns.init.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** Gives every stunned entity near the camera the stars over its head (one StunnedParticle each, which follows it). */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class StunnedClientEvents {
    private static final Map<Integer, Particle> ACTIVE = new HashMap<>();

    private StunnedClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        ACTIVE.values().removeIf(p -> !p.isAlive());
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || !ClientStunnedState.isStunned(living) || !living.isAlive()) continue;
            if (ACTIVE.containsKey(entity.getId())) continue;
            Particle particle = mc.particleEngine.createParticle(ModParticles.STUNNED_PARTICLE.get(),
                    entity.getX(), entity.getY() + entity.getBbHeight() + 0.35D, entity.getZ(), entity.getId(), 0.0D, 0.0D);
            if (particle != null) {
                ACTIVE.put(entity.getId(), particle);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
        ClientStunnedState.clear();
    }
}

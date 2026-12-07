package com.example.examplemod.client;

import com.example.examplemod.entity.MalochEntity;
import com.example.examplemod.init.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

/** Client side of the soul shield: keeps the orbiting souls of Maloch and of the players alive while their shield is up. */
public final class SoulOrbitClient {
    public static final int MAX_SOULS = 3; // one per absorbed soul, 3 at most (more can be absorbed, the shield just stays full)
    private static final Map<Entity, Particle[]> ORBITS = new WeakHashMap<>();

    private SoulOrbitClient() {
    }

    /** Stacks of the soul shield (0 to 3): from the synced shield of Maloch, from the packet for the players. */
    public static int stacksOf(LivingEntity e) {
        if (e instanceof MalochEntity boss) {
            float stack = boss.getMaxHealth() * 0.07F;
            if (stack <= 0.0F || boss.getSoulShield() <= 0.0F) return 0;
            return Math.min(MAX_SOULS, (int) Math.ceil(boss.getSoulShield() / stack - 0.001F));
        }
        return Math.min(MAX_SOULS, ClientSkillState.soulStacks(e.getId()));
    }

    public static void update(LivingEntity e) {
        int souls = e.isAlive() ? stacksOf(e) : 0;
        if (souls <= 0) {
            return;
        }
        double height = e instanceof MalochEntity ? 2.4D : 1.0D;
        Particle[] mine = ORBITS.computeIfAbsent(e, b -> new Particle[MAX_SOULS]);
        for (int i = 0; i < souls; i++) {
            if (mine[i] == null || !mine[i].isAlive()) {
                mine[i] = Minecraft.getInstance().particleEngine.createParticle(ModParticles.SOUL_ORBIT_PARTICLE.get(),
                        e.getX(), e.getY() + height, e.getZ(), e.getId(), i, 0.0D);
            }
        }
    }
}

package com.valorcns.util;

import com.valorcns.ValorCnsMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Chain lightning that hops ONE target at a time (a few ticks per hop), shared by the Thunder Lord's Fist and the Bolt Baron. */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ChainLightning {
    public static final int HOP_INTERVAL_TICKS = 3;
    public static final double HOP_RANGE = 5.0D;

    private static final List<Chain> CHAINS = new ArrayList<>();

    private static final class Chain {
        ServerLevel level;
        LivingEntity from;
        Vec3 fromPos;
        int hopsLeft;
        int timer = HOP_INTERVAL_TICKS;
        Set<LivingEntity> hit;
        Predicate<LivingEntity> valid;
        Consumer<LivingEntity> onHop;
        BiConsumer<Vec3, Vec3> draw;
    }

    private ChainLightning() {
    }

    /**
     * Starts a chain from {@code first} (which was already hit). Every {@code HOP_INTERVAL_TICKS} the bolt jumps to the
     * nearest valid target within 5 blocks of the previous one: {@code onHop} damages it, {@code draw} draws the bolt.
     */
    public static void start(ServerLevel level, LivingEntity first, Set<LivingEntity> alreadyHit, int hops,
                             Predicate<LivingEntity> valid, Consumer<LivingEntity> onHop, BiConsumer<Vec3, Vec3> draw) {
        Chain c = new Chain();
        c.level = level;
        c.from = first;
        c.fromPos = first.position().add(0.0D, first.getBbHeight() * 0.5D, 0.0D);
        c.hopsLeft = hops;
        c.hit = new HashSet<>(alreadyHit);
        c.hit.add(first);
        c.valid = valid;
        c.onHop = onHop;
        c.draw = draw;
        synchronized (CHAINS) {
            CHAINS.add(c);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        synchronized (CHAINS) {
            Iterator<Chain> it = CHAINS.iterator();
            while (it.hasNext()) {
                Chain c = it.next();
                if (--c.timer > 0) continue;
                c.timer = HOP_INTERVAL_TICKS;
                if (c.from.isAlive()) {
                    c.fromPos = c.from.position().add(0.0D, c.from.getBbHeight() * 0.5D, 0.0D);
                }
                LivingEntity next = null;
                double best = HOP_RANGE * HOP_RANGE;
                for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class,
                        new net.minecraft.world.phys.AABB(c.fromPos, c.fromPos).inflate(HOP_RANGE),
                        e -> e.isAlive() && c.valid.test(e) && !c.hit.contains(e))) {
                    double d = e.position().add(0.0D, e.getBbHeight() * 0.5D, 0.0D).distanceToSqr(c.fromPos);
                    if (d <= best) {
                        best = d;
                        next = e;
                    }
                }
                if (next == null) {
                    it.remove();
                    continue;
                }
                c.onHop.accept(next);
                c.draw.accept(c.fromPos, next.position().add(0.0D, next.getBbHeight() * 0.5D, 0.0D));
                c.hit.add(next);
                c.from = next;
                if (--c.hopsLeft <= 0) it.remove();
            }
        }
    }
}

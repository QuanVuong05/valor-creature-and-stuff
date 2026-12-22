package com.valorcns.util;

import com.valorcns.init.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** The jagged spark bolt of the Bolt Baron (visual only), usable by players: same look as the boss' chain lightning. */
public final class BoltEffects {
    /** Distance (blocks) between two squares of a bolt. */
    private static final double SPARK_SPACING = 0.12D;
    /** The squares are 2x bigger (like the awaken chain lightning). */
    private static final double SPARK_SCALE = 2.0D;

    private BoltEffects() {
    }

    /** Two independent jagged paths between the same points, so the bolt looks thicker. */
    public static void draw(ServerLevel level, RandomSource random, Vec3 from, Vec3 to, boolean withForks) {
        path(level, random, from, to, withForks);
        path(level, random, from, to, withForks);
    }

    private static void path(ServerLevel level, RandomSource random, Vec3 from, Vec3 to, boolean withForks) {
        Vec3 axis = to.subtract(from);
        double length = axis.length();
        if (length < 0.1D) return;

        List<Vec3> points = new ArrayList<>();
        points.add(from);
        points.add(to);
        double offset = Math.min(0.9D, length * 0.12D);
        for (int pass = 0; pass < 3; pass++) {
            List<Vec3> next = new ArrayList<>();
            for (int i = 0; i < points.size() - 1; i++) {
                Vec3 a = points.get(i);
                Vec3 b = points.get(i + 1);
                Vec3 mid = a.add(b).scale(0.5D).add(
                        (random.nextDouble() - 0.5D) * 2.0D * offset,
                        (random.nextDouble() - 0.5D) * 2.0D * offset,
                        (random.nextDouble() - 0.5D) * 2.0D * offset);
                next.add(a);
                next.add(mid);
            }
            next.add(points.get(points.size() - 1));
            points = next;
            offset *= 0.5D;
        }

        for (int i = 0; i < points.size() - 1; i++) {
            line(level, points.get(i), points.get(i + 1));
            if (withForks && i > 0 && i < points.size() - 2 && random.nextInt(4) == 0) {
                Vec3 p = points.get(i);
                Vec3 forkEnd = p.add(
                        (random.nextDouble() - 0.5D) * 2.0D,
                        (random.nextDouble() - 0.5D) * 2.0D,
                        (random.nextDouble() - 0.5D) * 2.0D);
                Vec3 forkMid = p.add(forkEnd).scale(0.5D).add(
                        (random.nextDouble() - 0.5D) * 0.4D,
                        (random.nextDouble() - 0.5D) * 0.4D,
                        (random.nextDouble() - 0.5D) * 0.4D);
                line(level, p, forkMid);
                line(level, forkMid, forkEnd);
            }
        }
    }

    private static void line(ServerLevel level, Vec3 a, Vec3 b) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 1.0E-4D) return;
        Vec3 n = d.scale(1.0D / len);
        for (double t = 0.0D; t <= len; t += SPARK_SPACING) {
            Vec3 p = a.add(n.scale(t));
            // count = 0: the offsets become the particle's velocity, which carries the square's size multiplier (xSpeed)
            level.sendParticles(ModParticles.LIGHTNING_SPARK_PARTICLE.get(), p.x, p.y, p.z, 0, SPARK_SCALE, 0.0D, 0.0D, 1.0D);
        }
    }
}

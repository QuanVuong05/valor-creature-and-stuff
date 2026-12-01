package com.example.examplemod.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Airborne (Hat tung). The entity is knocked up in the air for as long as the effect lasts: the launch speed is worked
 * out from the duration so that it comes back to the ground when the effect ends (a longer effect = a higher launch).
 * While it lasts the entity cannot do anything and cannot move sideways (see AirborneEvents for the server side and
 * AirborneClientEvents for the player's own keys). The effect has no levels.
 */
public class AirborneEffect extends MobEffect {
    /** Longest flight the launch is worked out for, in ticks (longer effects keep the entity helpless on the ground). */
    private static final int MAX_FLIGHT_TICKS = 100;

    public AirborneEffect() {
        super(MobEffectCategory.HARMFUL, 0xBFE8FF);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) return;
        // Stand still: only the vertical motion (the launch and the fall) is left
        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(0.0D, motion.y, 0.0D);
        if (entity instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setJumping(false);
            mob.setXxa(0.0F);
            mob.setZza(0.0F);
            mob.setYya(0.0F);
        }
    }

    /** Knocks the entity up, with the speed that makes it fly for about the given number of ticks. */
    public static void launch(LivingEntity entity, int durationTicks) {
        double speed = launchSpeed(Math.min(durationTicks, MAX_FLIGHT_TICKS));
        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(0.0D, speed, 0.0D);
        entity.setOnGround(false);
        entity.hurtMarked = true;
        entity.hasImpulse = true;
    }

    /**
     * Vertical launch speed (blocks per tick) for a flight of the given length. Same motion as a living entity: it moves
     * by its speed, then the speed becomes (speed - 0.08) * 0.98 every tick.
     */
    public static double launchSpeed(int flightTicks) {
        double lo = 0.0D;
        double hi = 8.0D;
        for (int i = 0; i < 40; i++) {
            double mid = (lo + hi) * 0.5D;
            if (flightTicks(mid) < flightTicks) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return hi;
    }

    private static int flightTicks(double speed) {
        double y = 0.0D;
        double v = speed;
        int ticks = 0;
        do {
            y += v;
            v = (v - 0.08D) * 0.98D;
            ticks++;
        } while (y > 0.0D && ticks < 2000);
        return ticks;
    }
}

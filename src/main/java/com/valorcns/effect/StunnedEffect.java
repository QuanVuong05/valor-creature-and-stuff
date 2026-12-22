package com.valorcns.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Stunned (Choang). Like Airborne the entity cannot move, attack, use items or use skills, but it is not launched: it
 * just stays where it is (it still falls if there is no ground under it). The rules are the ones of AirborneEvents
 * (server) and AirborneClientEvents (the player's own keys). The effect has no levels.
 */
public class StunnedEffect extends MobEffect {
    public StunnedEffect() {
        super(MobEffectCategory.HARMFUL, 0xFFC93C);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) return;
        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(0.0D, Math.min(motion.y, 0.0D), 0.0D); // no sideways motion, no jumping
        if (entity instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setJumping(false);
            mob.setXxa(0.0F);
            mob.setZza(0.0F);
            mob.setYya(0.0F);
        }
    }
}

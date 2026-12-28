package com.valorcns.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Resurrecting: the 3 s wait of Nirvana (Blade of Eternity). AirborneEvents.isDisabled counts it, so the entity cannot
 * move, attack, use items or skills, exactly like Stunned; but it is not Stunned (no stun particles, no stun message).
 * Applied without particles and icon; no levels.
 */
public class ResurrectingEffect extends MobEffect {
    public ResurrectingEffect() {
        super(MobEffectCategory.NEUTRAL, 0xFF8A3C);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) return;
        var motion = entity.getDeltaMovement();
        entity.setDeltaMovement(0.0D, Math.min(motion.y, 0.0D), 0.0D);
    }
}

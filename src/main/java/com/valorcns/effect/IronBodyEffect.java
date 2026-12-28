package com.valorcns.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Iron Body (Mien Khong): the entity is immune to Airborne, Stunned, Slowness, Mining Fatigue, Levitation, Blindness,
 * Darkness and Nausea. The immunity itself is in IronBodyEvents; this class only cleans what the entity already had
 * when the effect started (every tick, so nothing slips in by another way). No levels.
 */
public class IronBodyEffect extends MobEffect {
    public IronBodyEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFB030);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide) {
            IronBodyEvents.cleanse(entity);
        }
    }
}

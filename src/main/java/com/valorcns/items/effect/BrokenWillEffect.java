package com.valorcns.items.effect;

import com.valorcns.items.ValorItems;
import com.valorcns.items.registry.ModEffects;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Broken Will (Nhụt Chí): -30% attack speed and -15% movement speed. It has no levels: the values do not depend on the
 * amplifier.
 *
 * <p>Mobs have no attack speed attribute (only players do), so for the entities without it the attack speed loss is
 * applied to their melee hits: 30% of them are cancelled (evenly spread, not random), which cuts their damage output
 * the same way.
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public class BrokenWillEffect extends MobEffect {
    public static final double ATTACK_SPEED_PERCENT = 30.0D;
    public static final double MOVEMENT_SPEED_PERCENT = 15.0D;

    private static final String MISS_TAG = "ValorBrokenWillMiss";

    public BrokenWillEffect() {
        super(MobEffectCategory.HARMFUL, 0x7A5C8E);
        addAttributeModifier(Attributes.ATTACK_SPEED, UUID.fromString("3b1e7c40-5d2a-4e8f-9a63-0c7f2d1b8a54").toString(),
                -ATTACK_SPEED_PERCENT / 100.0D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, UUID.fromString("8f4a2d96-1c3b-4b7e-a5d0-6e9c1f3a7b28").toString(),
                -MOVEMENT_SPEED_PERCENT / 100.0D, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    /** No levels: always the value of the modifier. */
    @Override
    public double getAttributeModifierValue(int amplifier, AttributeModifier modifier) {
        return modifier.getAmount();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)
                || event.getSource().getDirectEntity() != attacker
                || attacker.level().isClientSide
                || attacker.getAttribute(Attributes.ATTACK_SPEED) != null
                || !attacker.hasEffect(ModEffects.BROKEN_WILL.get())) {
            return;
        }
        CompoundTag data = attacker.getPersistentData();
        double missed = data.getDouble(MISS_TAG) + ATTACK_SPEED_PERCENT / 100.0D;
        if (missed >= 1.0D) {
            data.putDouble(MISS_TAG, missed - 1.0D);
            event.setCanceled(true);
        } else {
            data.putDouble(MISS_TAG, missed);
        }
    }
}

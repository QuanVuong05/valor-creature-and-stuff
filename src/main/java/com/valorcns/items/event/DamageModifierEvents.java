package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.registry.ModAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The two multipliers of the mod, from the attributes valor_cns:damage_bonus and valor_cns:damage_reduction (a
 * fraction: 0.10 = 10%):
 * <ul>
 *   <li>damage_bonus of the attacker: the damage he deals is multiplied by (1 + damage_bonus).</li>
 *   <li>damage_reduction of the victim: the damage he takes is multiplied by (1 - damage_reduction), never below 0.</li>
 * </ul>
 * Both work on every kind of damage (melee, projectile, skills, magic, true damage) and before the armor of the target
 * (see ArmorEvents) takes its part. They are independent multipliers of the hit, like the other bonuses of the mod.
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class DamageModifierEvents {
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getAmount() <= 0.0F) {
            return;
        }
        float amount = event.getAmount();
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != victim) {
            double bonus = value(attacker, ModAttributes.DAMAGE_BONUS.get());
            if (bonus > 0.0D) {
                amount = (float) (amount * (1.0D + bonus));
            }
        }
        double reduction = value(victim, ModAttributes.DAMAGE_REDUCTION.get());
        if (reduction > 0.0D) {
            amount = (float) (amount * Math.max(0.0D, 1.0D - reduction));
        }
        event.setAmount(amount);
    }

    private static double value(LivingEntity entity, Attribute attribute) {
        AttributeInstance instance = entity.getAttribute(attribute);
        return instance == null ? 0.0D : instance.getValue();
    }

    private DamageModifierEvents() {}
}

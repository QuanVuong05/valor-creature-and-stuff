package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.item.ShieldOfTheLostItem;
import com.valorcns.items.registry.ModEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Shield of the Lost - "Spirit Bond" (Linh Gac): when the wearer takes damage from a living attacker, the attacker gets
 * the effect Broken Will (-30% attack speed, -15% movement speed) for 3 s; every new hit restarts the 3 s. The effect
 * shows no particles (its icon is kept).
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class ShieldOfTheLostEvents {
    @SubscribeEvent
    public static void onWearerHurt(LivingHurtEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide || event.getAmount() <= 0.0F
                || !(event.getSource().getEntity() instanceof LivingEntity attacker)
                || attacker == wearer || attacker instanceof ArmorStand
                || !ShieldOfTheLostItem.isEquipped(wearer)) {
            return;
        }
        int duration = (int) Math.round(ShieldOfTheLostItem.SPIRIT_BOND_SECONDS * 20.0D);
        // amplifier 0 (no levels), not ambient, no particles (visible = false), icon shown
        attacker.addEffect(new MobEffectInstance(ModEffects.BROKEN_WILL.get(), duration, 0, false, false, true), wearer);
    }

    private ShieldOfTheLostEvents() {}
}

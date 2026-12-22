package com.valorcns.entity;

import com.valorcns.ValorCnsMod;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The shield of the bosses takes the damage at the same moment as valor_cns does for players (HIGH priority of the
 * LivingDamageEvent): after the armor, the magic armor and the other reductions, not for true damage.
 */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BossShieldEvents {
    private BossShieldEvents() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof BoltBaronEntity boss) {
            event.setAmount(boss.absorbWithShield(event.getSource(), event.getAmount()));
        } else if (event.getEntity() instanceof MalochEntity boss) {
            event.setAmount(boss.absorbWithShield(event.getSource(), event.getAmount()));
        }
    }
}

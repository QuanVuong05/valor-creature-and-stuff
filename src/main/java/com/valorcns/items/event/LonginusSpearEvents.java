package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.item.LonginusSpearItem;
import com.valorcns.items.network.ArmorReductionPacket;
import com.valorcns.items.network.ModNetwork;
import com.valorcns.items.registry.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

/**
 * Shatter (Toai Giap) of the Longinus's Spear: damage dealt by the wearer gives the victim a stack of Shattered
 * (-6% armor each, up to 4, refreshed to 5 seconds). The time between two stacks is counted for every target on its
 * own, so damage that hits several targets stacks on all of them at the same time. The stack comes after the damage:
 * the hit that gives it is not reduced by it.
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class LonginusSpearEvents {
    private static final String LAST_STACK_TAG = "ValorShatterLastStack";

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide() || event.getAmount() <= 0.0F) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker) || attacker == target
                || !LonginusSpearItem.isEquipped(attacker)) {
            return;
        }

        long now = target.level().getGameTime();
        long cooldown = Math.max(1L, Math.round(LonginusSpearItem.SHATTER_STACK_COOLDOWN_SECONDS * 20.0D));
        long last = target.getPersistentData().contains(LAST_STACK_TAG)
                ? target.getPersistentData().getLong(LAST_STACK_TAG) : Long.MIN_VALUE / 2;
        if (now - last < cooldown) {
            return; // too soon after the last stack on this target
        }
        target.getPersistentData().putLong(LAST_STACK_TAG, now);

        MobEffectInstance current = target.getEffect(ModEffects.SHATTERED.get());
        int level = current == null ? 0 : current.getAmplifier() + 1;
        level = Math.min(LonginusSpearItem.SHATTER_MAX_STACKS, level + 1);
        int ticks = Math.max(1, (int) Math.round(LonginusSpearItem.SHATTER_DURATION_SECONDS * 20.0D));
        // no particles (visible = false), the icon of the status effect is kept
        target.addEffect(new MobEffectInstance(ModEffects.SHATTERED.get(), ticks, level - 1, false, false, true));
        // the effects of mobs are not sent to the clients, so the icon above the head needs its own packet
        final int shown = level;
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> target),
                new ArmorReductionPacket(target.getId(), shown, ticks));
    }

    private LonginusSpearEvents() {}
}

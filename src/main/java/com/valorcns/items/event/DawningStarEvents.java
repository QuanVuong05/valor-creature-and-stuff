package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.item.DawningStarItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Dawning Star (Pha Than): a normal attack that hits deals 1 additional physical damage (a separate hit with its own
 * damage type, armor applies, never a crit). The passive has a cooldown of 0.2s, shared by all the targets. It is
 * built like the Dragon's Breath of the Fafnir's Talon (see DragonsBreathEvents).
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class DawningStarEvents {
    /** Physical damage of the passive; its data is in data/valor_cns/damage_type. */
    public static final ResourceKey<DamageType> DAWNING_STAR =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(ValorItems.MODID, "dawning_star"));

    private static final String COOLDOWN_END_TAG = "ValorDawningStarCooldownEnd";

    /** Prevents the extra damage from triggering itself. */
    private static boolean applying = false;

    @SubscribeEvent
    public static void onHit(LivingHurtEvent event) {
        if (applying || !(event.getSource().getEntity() instanceof ServerPlayer player)
                || !LifestealEvents.isBasicAttack(event.getSource(), player)) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target == player || !DawningStarItem.isEquipped(player)) {
            return;
        }
        long now = player.level().getGameTime();
        var data = player.getPersistentData();
        if (data.getLong(COOLDOWN_END_TAG) > now) {
            return;
        }
        data.putLong(COOLDOWN_END_TAG,
                now + Math.max(1, (int) Math.round(DawningStarItem.EXTRA_DAMAGE_COOLDOWN_SECONDS * 20.0D)));
        var damageTypes = player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        applying = true;
        try {
            BlitzBladeEvents.dealDamage(target, new DamageSource(damageTypes.getHolderOrThrow(DAWNING_STAR), player),
                    (float) DawningStarItem.EXTRA_PHYSICAL_DAMAGE, false);
        } finally {
            applying = false;
        }
    }

    private DawningStarEvents() {}
}

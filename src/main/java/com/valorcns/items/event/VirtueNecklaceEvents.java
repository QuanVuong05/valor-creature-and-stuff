package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.item.VirtueNecklaceItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Virtue's Necklace: "Wise" (Hien Gia). Once a second, and only one of these (wearing two necklaces does not stack it):
 * <ol>
 *   <li>mana not full: restores 1.5% of the max mana;</li>
 *   <li>mana full, health not full: restores 1% of the max health;</li>
 *   <li>mana and health full: restores 0.5% of the max health (nothing to gain at full health; it only matters if
 *       the health is raised by something else in that moment).</li>
 * </ol>
 * The health goes through the normal healing, so effects such as Soul Prison still reduce it.
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class VirtueNecklaceEvents {
    private static final double EPSILON = 0.01D;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.tickCount % 20 != 0 || !player.isAlive() || player.isSpectator()
                || !VirtueNecklaceItem.isEquipped(player)) {
            return;
        }
        double maxMana = ManaEvents.getMaxMana(player);
        boolean manaFull = ManaEvents.getMana(player) >= maxMana - EPSILON;
        if (!manaFull) {
            ManaEvents.addMana(player, maxMana * VirtueNecklaceItem.WISE_MANA_PERCENT / 100.0D);
            return;
        }
        boolean healthFull = player.getHealth() >= player.getMaxHealth() - EPSILON;
        double percent = healthFull ? VirtueNecklaceItem.WISE_HEALTH_PERCENT_BOTH_FULL
                : VirtueNecklaceItem.WISE_HEALTH_PERCENT_MANA_FULL;
        player.heal((float) (player.getMaxHealth() * percent / 100.0D));
    }

    private VirtueNecklaceEvents() {}
}

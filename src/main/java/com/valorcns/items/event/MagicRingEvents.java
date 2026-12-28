package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.item.MagicRingItem;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Unique passive of the Magic Ring: +5% cooldown reduction, once however many rings are worn (one modifier of a fixed
 * id, checked every 5 ticks).
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class MagicRingEvents {
    private static final ResourceLocation SCR_ID = new ResourceLocation("valor_cns", "scr");
    private static final UUID RING_UUID = UUID.fromString("8e4b7a12-65c3-4d90-a2f8-3b1c9d07e5a6");
    private static final int UPDATE_TICKS = 5;
    /** Right after logging in or respawning the Curios slots may not be loaded yet: nothing is removed in that time. */
    private static final int LOAD_GRACE_TICKS = 100;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.tickCount % UPDATE_TICKS != 0) {
            return;
        }
        Attribute scr = ForgeRegistries.ATTRIBUTES.getValue(SCR_ID);
        AttributeInstance cooldown = scr == null ? null : player.getAttribute(scr);
        if (cooldown == null) {
            return; // the mod of the cooldown reduction is not there
        }
        boolean worn = MagicRingItem.isEquipped(player);
        if (!worn && player.tickCount < LOAD_GRACE_TICKS) {
            return;
        }
        // a fraction (0.05) if the attribute is limited to 0..1, otherwise the number of percent points (5)
        boolean fraction = scr instanceof RangedAttribute ranged && ranged.getMaxValue() <= 1.0D;
        double amount = !worn ? 0.0D : fraction ? MagicRingItem.COOLDOWN_REDUCTION_PERCENT / 100.0D
                : MagicRingItem.COOLDOWN_REDUCTION_PERCENT;

        AttributeModifier current = cooldown.getModifier(RING_UUID);
        if (amount <= 0.0D) {
            if (current != null) {
                cooldown.removeModifier(RING_UUID);
            }
            return;
        }
        if (current != null && Math.abs(current.getAmount() - amount) < 1.0E-9D) {
            return;
        }
        if (current != null) {
            cooldown.removeModifier(RING_UUID);
        }
        cooldown.addTransientModifier(new AttributeModifier(RING_UUID, "valor_cns:magic_ring_cooldown_reduction",
                amount, AttributeModifier.Operation.ADDITION));
    }

    private MagicRingEvents() {}
}

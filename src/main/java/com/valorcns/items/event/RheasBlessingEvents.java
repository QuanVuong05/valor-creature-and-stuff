package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.item.RheasBlessingItem;
import com.valorcns.items.registry.ModAttributes;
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
 * Rhea's Blessing: "Conversion" (Chuyen Hoa). For every 2% of magic lifesteal of the wearer (all of it, whatever item it
 * comes from, the 25% of the item itself included) he gets 1% cooldown reduction (the attribute valor_cns:scr of the
 * other mod). Only complete steps count (5% magic lifesteal = 2 steps = 2% cooldown reduction). It is recalculated every 5
 * ticks, so it follows the magic lifesteal of the wearer. Wearing two of them does not stack it (fixed id).
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class RheasBlessingEvents {
    private static final ResourceLocation SCR_ID = new ResourceLocation("valor_cns", "scr");
    private static final UUID CONVERSION_UUID = UUID.fromString("5d9c2e71-b3a4-4806-9f1e-7a0c64d85b32");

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
        boolean worn = RheasBlessingItem.isEquipped(player);
        if (!worn && player.tickCount < LOAD_GRACE_TICKS) {
            return; // "not worn" may only mean that the slots are not loaded yet
        }

        double percent = 0.0D;
        if (worn) {
            AttributeInstance lifesteal = player.getAttribute(ModAttributes.MAGIC_LIFESTEAL.get());
            double lifestealPercent = lifesteal == null ? 0.0D : lifesteal.getValue() * 100.0D;
            // + a tiny amount so 0.25 * 100 = 25.000000000000004 and 0.14 * 100 = 14.000000000000002 do not lose a step
            double steps = Math.floor(lifestealPercent / RheasBlessingItem.LIFESTEAL_PERCENT_PER_STEP + 1.0E-6D);
            percent = Math.max(0.0D, steps) * RheasBlessingItem.COOLDOWN_REDUCTION_PERCENT_PER_STEP;
        }
        // a fraction (0.12) if the attribute is limited to 0..1, otherwise the number of percent points (12)
        boolean fraction = scr instanceof RangedAttribute ranged && ranged.getMaxValue() <= 1.0D;
        double amount = fraction ? percent / 100.0D : percent;

        AttributeModifier current = cooldown.getModifier(CONVERSION_UUID);
        if (amount <= 0.0D) {
            if (current != null) {
                cooldown.removeModifier(CONVERSION_UUID);
            }
            return;
        }
        if (current != null && Math.abs(current.getAmount() - amount) < 1.0E-9D) {
            return;
        }
        if (current != null) {
            cooldown.removeModifier(CONVERSION_UUID);
        }
        cooldown.addTransientModifier(new AttributeModifier(CONVERSION_UUID, "valor_cns:rheas_blessing_conversion",
                amount, AttributeModifier.Operation.ADDITION));
    }

    private RheasBlessingEvents() {}
}

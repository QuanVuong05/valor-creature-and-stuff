package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.item.AstralSpearItem;
import com.valorcns.items.item.LonginusSpearItem;
import com.valorcns.items.registry.ModAttributes;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Armor Reduction (Pha Giap), the unique passive of the Longinus's Spear (+30 lethality) and of the Astral Spear (+60
 * lethality). It is one passive: wearing both does not add them, the best one counts. It is recalculated every 5 ticks
 * with one modifier of a fixed id.
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class ArmorReductionEvents {
    private static final UUID ARMOR_REDUCTION_UUID = UUID.fromString("c3a91f5e-27d4-4b68-8e0a-5f1d7b92a634");
    private static final int UPDATE_TICKS = 5;
    /** Right after logging in or respawning the Curios slots may not be loaded yet: nothing is removed in that time. */
    private static final int LOAD_GRACE_TICKS = 100;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.tickCount % UPDATE_TICKS != 0) {
            return;
        }
        AttributeInstance lethality = player.getAttribute(ModAttributes.LETHALITY.get());
        if (lethality == null) {
            return;
        }
        double amount = 0.0D;
        if (LonginusSpearItem.isEquipped(player)) {
            amount = Math.max(amount, LonginusSpearItem.LETHALITY_BONUS);
        }
        if (AstralSpearItem.isEquipped(player)) {
            amount = Math.max(amount, AstralSpearItem.LETHALITY_BONUS);
        }
        if (amount <= 0.0D && player.tickCount < LOAD_GRACE_TICKS) {
            return; // "not worn" may only mean that the slots are not loaded yet
        }

        AttributeModifier current = lethality.getModifier(ARMOR_REDUCTION_UUID);
        if (amount <= 0.0D) {
            if (current != null) {
                lethality.removeModifier(ARMOR_REDUCTION_UUID);
            }
            return;
        }
        if (current != null && Math.abs(current.getAmount() - amount) < 1.0E-9D) {
            return;
        }
        if (current != null) {
            lethality.removeModifier(ARMOR_REDUCTION_UUID);
        }
        lethality.addTransientModifier(new AttributeModifier(ARMOR_REDUCTION_UUID, "valor_cns:armor_reduction",
                amount, AttributeModifier.Operation.ADDITION));
    }

    private ArmorReductionEvents() {}
}

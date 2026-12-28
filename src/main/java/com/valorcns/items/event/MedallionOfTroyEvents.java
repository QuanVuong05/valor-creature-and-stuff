package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.item.MedallionOfTroyItem;
import com.valorcns.items.registry.ModAttributes;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Medallion of Troy.
 * <ul>
 *   <li>"Rispote": while worn, the magic shield (valor_cns:magic_shield) is at least 40..80 + 7% max health. It stays
 *       until the medallion is taken off. Every 15 s it is refilled, but only when it is damaged (below the full
 *       value); a shield that is not damaged, or bigger than the full value (other sources), is left alone.
 *       The magic damage is absorbed by the same code as the other magic shields (UrielEvents).</li>
 *   <li>"Reconciliation": an armor modifier of 15% of the magic armor value (a different attribute: no loop).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class MedallionOfTroyEvents {
    private static final String NEXT_TAG = "ValorTroyNextRefresh";
    /** The shield value this medallion put in (taken out again when it is removed); 0 = nothing granted. */
    private static final String GRANTED_TAG = "ValorTroyGranted";
    private static final UUID RECONCILE_UUID = UUID.fromString("5b7e2d90-3c14-4a6f-8d21-9e0f6a4c7b53");

    private static double getShield(ServerPlayer player) {
        AttributeInstance attribute = player.getAttribute(ModAttributes.MAGIC_SHIELD.get());
        return attribute == null ? 0.0D : attribute.getBaseValue();
    }

    private static void setShield(ServerPlayer player, double value) {
        AttributeInstance attribute = player.getAttribute(ModAttributes.MAGIC_SHIELD.get());
        if (attribute != null) {
            attribute.setBaseValue(Math.max(0.0D, value));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        var data = player.getPersistentData();
        int level = MedallionOfTroyItem.getEquippedLevel(player);
        updateReconciliation(player, level > 0);
        if (level <= 0) {
            double granted = data.getDouble(GRANTED_TAG);
            if (granted > 0.0D) {
                // taken off: its shield goes away (what other sources added stays)
                setShield(player, getShield(player) - granted);
                data.putDouble(GRANTED_TAG, 0.0D);
            }
            data.putLong(NEXT_TAG, 0L);
            return;
        }
        long now = player.level().getGameTime();
        double full = MedallionOfTroyItem.shieldBase(level)
                + player.getMaxHealth() * MedallionOfTroyItem.SHIELD_HEALTH_PERCENT / 100.0D;
        if (data.getDouble(GRANTED_TAG) <= 0.0D) {
            // just put on (or after respawn / login): the first shield now, then every 15 s
            double shield = getShield(player);
            if (shield < full) {
                setShield(player, full);
            }
            data.putDouble(GRANTED_TAG, full);
            data.putLong(NEXT_TAG, now + MedallionOfTroyItem.SHIELD_REFRESH_SECONDS * 20L);
            return;
        }
        if (now < data.getLong(NEXT_TAG)) {
            return;
        }
        data.putLong(NEXT_TAG, now + MedallionOfTroyItem.SHIELD_REFRESH_SECONDS * 20L);
        double shield = getShield(player);
        if (shield < full) {
            // damaged: refill (never lowers a bigger shield)
            double granted = data.getDouble(GRANTED_TAG);
            setShield(player, full);
            data.putDouble(GRANTED_TAG, Math.max(granted, full));
        }
    }

    /** Reconciliation: armor = 15% of the magic armor (the whole value of the attribute). */
    private static void updateReconciliation(ServerPlayer player, boolean worn) {
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor == null) {
            return;
        }
        if (!worn) {
            armor.removeModifier(RECONCILE_UUID);
            return;
        }
        double amount = Math.max(0.0D,
                player.getAttributeValue(ModAttributes.MAGIC_ARMOR.get()) * MedallionOfTroyItem.CONVERT_PERCENT / 100.0D);
        AttributeModifier current = armor.getModifier(RECONCILE_UUID);
        if (current != null && Math.abs(current.getAmount() - amount) < 1.0E-6D) {
            return;
        }
        armor.removeModifier(RECONCILE_UUID);
        armor.addTransientModifier(new AttributeModifier(RECONCILE_UUID, "valor_cns:reconciliation", amount,
                AttributeModifier.Operation.ADDITION));
    }

    private MedallionOfTroyEvents() {}
}

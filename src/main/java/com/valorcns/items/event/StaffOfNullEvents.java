package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.item.StaffOfNullItem;
import com.valorcns.items.registry.ModAttributes;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Staff of Null "Tranquil Soul": the percentage magic penetration attribute (valor_cns:magic_penetration_percent) from the
 * level of the worn Staff of Null, one modifier with a fixed id (copies do not stack). The armor formula itself is in
 * {@link ArmorEvents}.
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class StaffOfNullEvents {
    private static final UUID TRANQUIL_UUID = UUID.fromString("2f6a9c41-b3d8-4e07-95a2-c7d1e8f40b63");

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        AttributeInstance pen = player.getAttribute(ModAttributes.MAGIC_PENETRATION_PERCENT.get());
        if (pen == null) {
            return;
        }
        int level = StaffOfNullItem.getEquippedLevel(player);
        if (level <= 0) {
            pen.removeModifier(TRANQUIL_UUID);
            return;
        }
        double amount = StaffOfNullItem.getPenetrationPercent(level) / 100.0D;
        AttributeModifier current = pen.getModifier(TRANQUIL_UUID);
        if (current != null && Math.abs(current.getAmount() - amount) < 1.0E-9D) {
            return;
        }
        pen.removeModifier(TRANQUIL_UUID);
        pen.addTransientModifier(new AttributeModifier(TRANQUIL_UUID, "valor_cns:tranquil_soul", amount,
                AttributeModifier.Operation.ADDITION));
    }

    private StaffOfNullEvents() {}
}

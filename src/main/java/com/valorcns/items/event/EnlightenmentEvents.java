package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.config.ValorConfig;
import com.valorcns.items.item.HolyOfHoliesItem;
import com.valorcns.items.registry.ModAttributes;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Holy of Holies: "Enlightenment" (Phap The). For every N points of magic damage of the wearer (10 by default) he gets
 * +0.5% damage_bonus and +0.5% damage_reduction (both attributes, see DamageModifierEvents). Only complete steps count
 * (25 magic damage = 2 steps). The two modifiers are recalculated every 5 ticks, so they follow the magic damage of
 * the wearer. Wearing two books does not stack it (fixed ids).
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class EnlightenmentEvents {
    private static final int UPDATE_TICKS = 5;
    /** Right after logging in or respawning the Curios slots may not be loaded yet: nothing is removed in that time. */
    private static final int LOAD_GRACE_TICKS = 100;

    private static final UUID DAMAGE_BONUS_UUID = UUID.fromString("a41e7d92-5c03-4f68-b9a7-2d6e8c10f375");
    private static final UUID DAMAGE_REDUCTION_UUID = UUID.fromString("6e0b3f58-92d1-4c47-8a3e-f17c5d94b206");

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.tickCount % UPDATE_TICKS != 0) {
            return;
        }
        boolean worn = HolyOfHoliesItem.isEquipped(player);
        if (!worn && player.tickCount < LOAD_GRACE_TICKS) {
            return; // "not worn" may only mean that the slots are not loaded yet
        }
        double steps = 0.0D;
        if (worn) {
            double step = ValorConfig.enlightenmentMagicStep();
            AttributeInstance magic = player.getAttribute(ModAttributes.MAGIC_DAMAGE.get());
            if (step > 0.0D && magic != null) {
                steps = Math.floor(magic.getValue() / step);
            }
        }
        setModifier(player, ModAttributes.DAMAGE_BONUS.get(), DAMAGE_BONUS_UUID,
                "valor_cns:enlightenment_damage_bonus", steps * ValorConfig.enlightenmentDamagePercent() / 100.0D);
        setModifier(player, ModAttributes.DAMAGE_REDUCTION.get(), DAMAGE_REDUCTION_UUID,
                "valor_cns:enlightenment_damage_reduction",
                steps * ValorConfig.enlightenmentDamageReductionPercent() / 100.0D);
    }

    private static void setModifier(ServerPlayer player, Attribute attribute, UUID id, String name, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier current = instance.getModifier(id);
        if (amount <= 0.0D) {
            if (current != null) {
                instance.removeModifier(id);
            }
            return;
        }
        if (current != null && current.getAmount() == amount) {
            return;
        }
        if (current != null) {
            instance.removeModifier(id);
        }
        instance.addTransientModifier(new AttributeModifier(id, name, amount, AttributeModifier.Operation.ADDITION));
    }

    private EnlightenmentEvents() {}
}

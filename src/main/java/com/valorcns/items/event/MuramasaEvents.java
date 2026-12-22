package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.item.DawningStarItem;
import com.valorcns.items.item.MuramasaItem;
import com.valorcns.items.registry.ModAttributes;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * "Piercing": the percentage armor penetration attribute (valor_cns:armor_penetration_percent). The Muramasa (35-40% by
 * level) and the Dawning Star (40%) have this same passive, so it never stacks: there is ONE modifier with a fixed id,
 * and its value comes from the item that was equipped FIRST. While that item stays equipped it keeps being the one in
 * use, even if the other item is equipped later; when it is taken off, the other one (if worn) takes over. The armor
 * formula itself is in {@link ArmorEvents}.
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class MuramasaEvents {
    private static final UUID PIERCING_UUID = UUID.fromString("e4b8d0a2-6c17-4f93-8a5d-1b3f7c9e2d46");

    /** Which item gives the Piercing in use now (kept on the player): "muramasa" or "dawning_star". */
    private static final String SOURCE_TAG = "ValorPiercingSource";
    private static final String SOURCE_MURAMASA = "muramasa";
    private static final String SOURCE_DAWNING_STAR = "dawning_star";

    /** Right after logging in or respawning the Curios slots may not be loaded yet: nothing is removed in that time. */
    private static final int LOAD_GRACE_TICKS = 100;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        AttributeInstance pen = player.getAttribute(ModAttributes.ARMOR_PENETRATION_PERCENT.get());
        if (pen == null) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        int muramasaLevel = MuramasaItem.getEquippedLevel(player);
        boolean dawningStar = DawningStarItem.isEquipped(player);
        if (muramasaLevel <= 0 && !dawningStar) {
            if (player.tickCount < LOAD_GRACE_TICKS) {
                return; // "not worn" may only mean that the slots are not loaded yet
            }
            data.remove(SOURCE_TAG);
            pen.removeModifier(PIERCING_UUID);
            return;
        }

        // the item in use stays in use while it is worn; only if it is gone the other one takes over
        String source = data.getString(SOURCE_TAG);
        boolean stillWorn = (SOURCE_MURAMASA.equals(source) && muramasaLevel > 0)
                || (SOURCE_DAWNING_STAR.equals(source) && dawningStar);
        if (!stillWorn) {
            source = muramasaLevel > 0 ? SOURCE_MURAMASA : SOURCE_DAWNING_STAR;
            data.putString(SOURCE_TAG, source);
        }

        double percent = SOURCE_MURAMASA.equals(source)
                ? MuramasaItem.getPenetrationPercent(muramasaLevel) : DawningStarItem.PIERCING_PERCENT;
        double amount = percent / 100.0D;
        AttributeModifier current = pen.getModifier(PIERCING_UUID);
        if (current != null && Math.abs(current.getAmount() - amount) < 1.0E-9D) {
            return;
        }
        pen.removeModifier(PIERCING_UUID);
        pen.addTransientModifier(new AttributeModifier(PIERCING_UUID, "valor_cns:piercing", amount,
                AttributeModifier.Operation.ADDITION));
    }

    /** Who was equipped first is kept after dying. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        String source = event.getOriginal().getPersistentData().getString(SOURCE_TAG);
        if (!source.isEmpty()) {
            event.getEntity().getPersistentData().putString(SOURCE_TAG, source);
        }
    }

    private MuramasaEvents() {}
}

package com.valorcns.items.item;

import com.valorcns.items.registry.ModItems;
import com.valorcns.items.relic.RelicAbility;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Magic Ring (Nhan Ma Phap) - relic for the "items" Curios slot. It cannot be upgraded.
 *
 * <p>Unique passive: +5% cooldown reduction (valor_cns:scr). It does not stack when several Magic Rings are worn: the
 * attribute is given by MagicRingEvents with one modifier of a fixed id, not by the item.
 */
public class MagicRingItem extends ValorItem {
    public static final String SLOT_ID = "items";
    public static final double COOLDOWN_REDUCTION_PERCENT = 5.0D;

    public MagicRingItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getMaxLevel() {
        return 1;
    }

    @Override
    public int getUpgradeCost(int level) {
        return 0;
    }

    @Override
    public String getSlotId() {
        return SLOT_ID;
    }

    @Override
    public List<RelicAbility> getAbilities() {
        return List.of(new RelicAbility(
                Component.translatable("ability.valor_cns.magic_ring.cooldown_reduction.name"),
                level -> Component.translatable("ability.valor_cns.magic_ring.cooldown_reduction.desc",
                        DeathSickleItem.formatNumber(COOLDOWN_REDUCTION_PERCENT) + "%"),
                false,
                level -> List.of()));
    }

    @Override
    public List<Component> getStatLines() {
        return List.of();
    }

    public static boolean isEquipped(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> !handler.findCurios(ModItems.MAGIC_RING.get()).isEmpty())
                .orElse(false);
    }
}

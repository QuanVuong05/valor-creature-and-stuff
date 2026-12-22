package com.valorcns.items.item;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.valorcns.items.registry.ModAttributes;
import com.valorcns.items.registry.ModItems;
import com.valorcns.items.relic.RelicAbility;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

/**
 * Hecate's Diadem (Vương Miện Hecate) - relic for the "items" Curios slot. It cannot be upgraded and has no level.
 *
 * <p>Passive: +21 magic damage.
 * <p>Unique passive "Warlock" (Thuật Sư): +35% magic damage. It multiplies the whole magic damage of the wearer (the
 * +21 of the diadem and every other bonus), so it is an attribute modifier of the operation MULTIPLY_TOTAL.
 */
public class HecatesDiademItem extends ValorItem {
    public static final String SLOT_ID = "items";

    public static final double MAGIC_DAMAGE_BONUS = 21.0D;

    /** Multiplier of the total magic damage (MULTIPLY_TOTAL): 0.35 = +35%. */
    public static final double MAGIC_DAMAGE_MULTIPLIER = 0.35D;

    /** The relic cannot be upgraded: a single level, no level shown, no upgrade button. */
    private static final int MAX_LEVEL = 1;

    public HecatesDiademItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getMaxLevel() {
        return MAX_LEVEL;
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
                Component.translatable("ability.valor_cns.hecates_diadem.warlock.name"),
                level -> Component.translatable("ability.valor_cns.hecates_diadem.warlock.desc",
                        DeathSickleItem.formatNumber(MAGIC_DAMAGE_MULTIPLIER * 100.0D) + "%"),
                false,
                level -> List.of()));
    }

    @Override
    public List<Component> getStatLines() {
        return List.of(Component.translatable("stat.valor_cns.magic_damage",
                "+" + DeathSickleItem.formatNumber(MAGIC_DAMAGE_BONUS)));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                                        ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        modifiers.put(ModAttributes.MAGIC_DAMAGE.get(), new AttributeModifier(uuid,
                "valor_cns:hecates_diadem_magic_damage", MAGIC_DAMAGE_BONUS,
                AttributeModifier.Operation.ADDITION));
        // Warlock: +35% of the total magic damage (after every addition, also the ones of other relics)
        modifiers.put(ModAttributes.MAGIC_DAMAGE.get(), new AttributeModifier(uuid,
                "valor_cns:hecates_diadem_warlock", MAGIC_DAMAGE_MULTIPLIER,
                AttributeModifier.Operation.MULTIPLY_TOTAL));
        return modifiers;
    }

    public static boolean isEquipped(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> !handler.findCurios(ModItems.HECATES_DIADEM.get()).isEmpty())
                .orElse(false);
    }
}

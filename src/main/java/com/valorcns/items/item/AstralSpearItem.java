package com.valorcns.items.item;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.valorcns.items.registry.ModItems;
import com.valorcns.items.relic.RelicAbility;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

/**
 * Astral Spear (Thuong Dau Si) - relic for the "items" Curios slot. It cannot be upgraded.
 *
 * <p>Passive: +5 attack damage.
 * <p>Unique passive "Armor Reduction" (Pha Giap): +60 lethality. It is the same passive as the one of the Longinus's
 * Spear: it does not stack when both are worn (the best one counts, see ArmorReductionEvents).
 */
public class AstralSpearItem extends ValorItem {
    public static final String SLOT_ID = "items";

    public static final double ATTACK_DAMAGE_BONUS = 5.0D;
    public static final double LETHALITY_BONUS = 60.0D;

    public AstralSpearItem(Properties properties) {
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
                Component.translatable("ability.valor_cns.astral_spear.armor_reduction.name"),
                level -> Component.translatable("ability.valor_cns.astral_spear.armor_reduction.desc",
                        DeathSickleItem.formatNumber(LETHALITY_BONUS)),
                false,
                level -> List.of()));
    }

    @Override
    public List<Component> getStatLines() {
        return List.of(Component.translatable("stat.valor_cns.attack_damage",
                "+" + DeathSickleItem.formatNumber(ATTACK_DAMAGE_BONUS)));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                                        ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        modifiers.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(uuid,
                "valor_cns:astral_spear_attack_damage", ATTACK_DAMAGE_BONUS, AttributeModifier.Operation.ADDITION));
        return modifiers;
    }

    public static boolean isEquipped(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> !handler.findCurios(ModItems.ASTRAL_SPEAR.get()).isEmpty())
                .orElse(false);
    }
}

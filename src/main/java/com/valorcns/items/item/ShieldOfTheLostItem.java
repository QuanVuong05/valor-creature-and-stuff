package com.valorcns.items.item;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.valorcns.items.registry.ModItems;
import com.valorcns.items.relic.RelicAbility;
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
 * Shield of the Lost (Khiên Thất Truyền) - relic for the "items" Curios slot. It cannot be upgraded (one level).
 *
 * <p>Passive: +30 armor, +120 max health.
 * <p>Unique passive "Spirit Bond" (Lính Gác): when the wearer takes damage from a living attacker, the attacker gets
 * the effect Broken Will (-30% attack speed, -15% movement speed) for 3 s (see ShieldOfTheLostEvents).
 */
public class ShieldOfTheLostItem extends ValorItem {
    public static final String SLOT_ID = "items";

    public static final double ARMOR_BONUS = 30.0D;
    public static final double MAX_HEALTH_BONUS = 120.0D;

    // ---- Spirit Bond ----
    public static final double SPIRIT_BOND_ATTACK_SPEED_PERCENT = com.valorcns.items.effect.BrokenWillEffect.ATTACK_SPEED_PERCENT;
    public static final double SPIRIT_BOND_MOVEMENT_SPEED_PERCENT = com.valorcns.items.effect.BrokenWillEffect.MOVEMENT_SPEED_PERCENT;
    public static final double SPIRIT_BOND_SECONDS = 3.0D;

    /** The relic cannot be upgraded: a single level, no level shown, no upgrade button. */
    private static final int MAX_LEVEL = 1;

    public ShieldOfTheLostItem(Properties properties) {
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

    private static String percent(double value) {
        return DeathSickleItem.formatNumber(value) + "%";
    }

    @Override
    public List<RelicAbility> getAbilities() {
        return List.of(new RelicAbility(
                Component.translatable("ability.valor_cns.shield_of_the_lost.spirit_bond.name"),
                level -> Component.translatable("ability.valor_cns.shield_of_the_lost.spirit_bond.desc",
                        percent(SPIRIT_BOND_ATTACK_SPEED_PERCENT),
                        percent(SPIRIT_BOND_MOVEMENT_SPEED_PERCENT),
                        DeathSickleItem.formatNumber(SPIRIT_BOND_SECONDS)),
                false,
                level -> List.of()));
    }

    @Override
    public List<Component> getStatLines() {
        return List.of(
                Component.translatable("stat.valor_cns.armor",
                        "+" + DeathSickleItem.formatNumber(ARMOR_BONUS)),
                Component.translatable("stat.valor_cns.max_health",
                        "+" + DeathSickleItem.formatNumber(MAX_HEALTH_BONUS)));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                                        ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        modifiers.put(Attributes.ARMOR, new AttributeModifier(uuid,
                "valor_cns:shield_of_the_lost_armor", ARMOR_BONUS, AttributeModifier.Operation.ADDITION));
        modifiers.put(Attributes.MAX_HEALTH, new AttributeModifier(uuid,
                "valor_cns:shield_of_the_lost_max_health", MAX_HEALTH_BONUS, AttributeModifier.Operation.ADDITION));
        return modifiers;
    }

    public static boolean isEquipped(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> !handler.findCurios(ModItems.SHIELD_OF_THE_LOST.get()).isEmpty())
                .orElse(false);
    }
}

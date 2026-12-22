package com.valorcns.items.item;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.valorcns.items.config.ValorConfig;
import com.valorcns.items.registry.ModItems;
import com.valorcns.items.relic.RelicAbility;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;

/**
 * Claves Sancti - relic for the "items" Curios slot.
 *
 * <p>Passive: +10 attack damage.
 * <p>Unique passive "Gift of the Swift" (5 levels): movement speed after a critical hit of a ranged weapon.
 * <p>Unique passive "Infinite": crit rate and crit damage (see ClavesSanctiEvents and CombatEvents).
 */
public class ClavesSanctiItem extends ValorItem {
    public static final String SLOT_ID = "items";

    public static final double ATTACK_DAMAGE_BONUS = 10.0D;

    private static final int MAX_LEVEL = 5;
    private static final int[] UPGRADE_COST = {10, 20, 30, 40};

    public ClavesSanctiItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getMaxLevel() {
        return MAX_LEVEL;
    }

    @Override
    public int getUpgradeCost(int level) {
        return UPGRADE_COST[Mth.clamp(level - 1, 0, UPGRADE_COST.length - 1)];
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
        return List.of(
                new RelicAbility(
                        Component.translatable("ability.valor_cns.claves_sancti.swift.name"),
                        level -> Component.translatable("ability.valor_cns.claves_sancti.swift.desc",
                                percent(ValorConfig.swiftPercent(level)),
                                DeathSickleItem.formatNumber(ValorConfig.swiftSeconds())),
                        true,
                        level -> List.of(Component.translatable("ability.valor_cns.claves_sancti.swift.change",
                                percent(ValorConfig.swiftPercent(level)),
                                percent(ValorConfig.swiftPercent(level + 1))))),
                new RelicAbility(
                        Component.translatable("ability.valor_cns.claves_sancti.infinite.name"),
                        level -> Component.translatable("ability.valor_cns.claves_sancti.infinite.desc",
                                percent(ValorConfig.infiniteCritRatePercent()),
                                percent(ValorConfig.infiniteCritDamagePercent()),
                                percent(ValorConfig.infiniteRateStepPercent()),
                                percent(ValorConfig.infiniteDamagePerStepPercent()),
                                percent(ValorConfig.infiniteMaxBonusPercent())),
                        false, level -> List.of()));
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
                "valor_cns:claves_sancti_attack_damage", ATTACK_DAMAGE_BONUS,
                AttributeModifier.Operation.ADDITION));
        return modifiers;
    }

    /** Highest level of the Claves Sancti worn by the entity, 0 if none. */
    public static int getEquippedLevel(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> {
                    int best = 0;
                    for (SlotResult result : handler.findCurios(ModItems.CLAVES_SANCTI.get())) {
                        ItemStack stack = result.stack();
                        if (stack.getItem() instanceof ClavesSanctiItem item) {
                            best = Math.max(best, item.getLevel(stack));
                        }
                    }
                    return best;
                })
                .orElse(0);
    }
}

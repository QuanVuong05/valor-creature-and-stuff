package com.valorcns.items.item;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.valorcns.items.config.ValorConfig;
import com.valorcns.items.registry.ModAttributes;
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
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;

/**
 * Frosty's Revenge (Trượng Băng) - relic for the "items" Curios slot.
 *
 * <p>Passive: +18 magic damage, +50 max health, +7.5% cooldown reduction.
 * <p>Unique passive "Frozen Heart" (Giá Băng): basic attacks and skills that deal damage inflict Slowness II-III
 * (2 stacks) for 1.5 s (up to 2.5 s at level 5).
 * <p>Unique passive "Freezing" (Tê Cóng): hitting an enemy with a skill deals additional magic damage, with a
 * cooldown (see FrostysRevengeEvents).
 */
public class FrostysRevengeItem extends ValorItem {
    public static final String SLOT_ID = "items";

    public static final double MAGIC_DAMAGE_BONUS = 18.0D;
    public static final double MAX_HEALTH_BONUS = 50.0D;

    /** Cooldown reduction in percent, on the attribute valor_cns:scr (another mod; nothing happens if it is absent). */
    public static final double COOLDOWN_REDUCTION_PERCENT = 7.5D;

    private static final int MAX_LEVEL = 5;
    private static final int[] UPGRADE_COST = {10, 20, 30, 40};

    public FrostysRevengeItem(Properties properties) {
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

    @Override
    public double getCooldownReductionPercent() {
        return COOLDOWN_REDUCTION_PERCENT;
    }

    @Override
    public List<RelicAbility> getAbilities() {
        return List.of(
                new RelicAbility(
                        Component.translatable("ability.valor_cns.frostys_revenge.frozen_heart.name"),
                        level -> Component.translatable("ability.valor_cns.frostys_revenge.frozen_heart.desc",
                                DeathSickleItem.formatNumber(ValorConfig.frozenHeartSeconds(level))),
                        true,
                        level -> List.of(Component.translatable(
                                "ability.valor_cns.frostys_revenge.frozen_heart.change",
                                DeathSickleItem.formatNumber(ValorConfig.frozenHeartSeconds(level)),
                                DeathSickleItem.formatNumber(ValorConfig.frozenHeartSeconds(level + 1))))),
                new RelicAbility(
                        Component.translatable("ability.valor_cns.frostys_revenge.freezing.name"),
                        level -> Component.translatable("ability.valor_cns.frostys_revenge.freezing.desc",
                                DeathSickleItem.formatNumber(ValorConfig.freezingDamage(level)),
                                DeathSickleItem.formatNumber(ValorConfig.freezingMagicPercent()) + "%",
                                DeathSickleItem.formatNumber(ValorConfig.freezingCooldownSeconds())),
                        true,
                        level -> List.of(Component.translatable(
                                "ability.valor_cns.frostys_revenge.freezing.change",
                                DeathSickleItem.formatNumber(ValorConfig.freezingDamage(level)),
                                DeathSickleItem.formatNumber(ValorConfig.freezingDamage(level + 1))))));
    }

    @Override
    public List<Component> getStatLines() {
        return List.of(
                Component.translatable("stat.valor_cns.magic_damage",
                        "+" + DeathSickleItem.formatNumber(MAGIC_DAMAGE_BONUS)),
                Component.translatable("stat.valor_cns.max_health",
                        "+" + DeathSickleItem.formatNumber(MAX_HEALTH_BONUS)),
                Component.translatable("stat.valor_cns.cooldown_reduction",
                        "+" + DeathSickleItem.formatNumber(COOLDOWN_REDUCTION_PERCENT) + "%"));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                                        ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        modifiers.put(ModAttributes.MAGIC_DAMAGE.get(), new AttributeModifier(uuid,
                "valor_cns:frostys_revenge_magic_damage", MAGIC_DAMAGE_BONUS,
                AttributeModifier.Operation.ADDITION));
        modifiers.put(Attributes.MAX_HEALTH, new AttributeModifier(uuid,
                "valor_cns:frostys_revenge_max_health", MAX_HEALTH_BONUS,
                AttributeModifier.Operation.ADDITION));
        Attribute scr = ForgeRegistries.ATTRIBUTES.getValue(SCR_ID);
        if (scr != null) {
            // a fraction (0.075) if the attribute is limited to 0..1, otherwise the number of percent points (7.5)
            boolean fraction = scr instanceof RangedAttribute ranged && ranged.getMaxValue() <= 1.0D;
            modifiers.put(scr, new AttributeModifier(uuid, "valor_cns:frostys_revenge_cooldown_reduction",
                    fraction ? COOLDOWN_REDUCTION_PERCENT / 100.0D : COOLDOWN_REDUCTION_PERCENT,
                    AttributeModifier.Operation.ADDITION));
        }
        return modifiers;
    }

    public static boolean isEquipped(LivingEntity entity) {
        return getEquippedLevel(entity) > 0;
    }

    /** Highest level of the Frosty's Revenge worn by the entity, 0 if none. */
    public static int getEquippedLevel(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> {
                    int best = 0;
                    for (SlotResult result : handler.findCurios(ModItems.FROSTYS_REVENGE.get())) {
                        ItemStack stack = result.stack();
                        if (stack.getItem() instanceof FrostysRevengeItem item) {
                            best = Math.max(best, item.getLevel(stack));
                        }
                    }
                    return best;
                })
                .orElse(0);
    }
}

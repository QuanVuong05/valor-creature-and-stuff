package com.valorcns.items.item;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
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
 * Medallion of Troy (Huân Chương Troy) - relic for the "items" Curios slot.
 *
 * <p>Passive: +30 magic armor, +110 max health, +7.5% cooldown reduction.
 * <p>"Rispote" (Hộ Thân): a magic shield (valor_cns:magic_shield) of 40 (lv5: 80) + 7% max health, kept while the
 * medallion is worn. Every 15 s it is refilled, but only if it is damaged (see MedallionOfTroyEvents).
 * <p>"Reconciliation" (Nội Lực): 15% of the magic armor becomes armor.
 */
public class MedallionOfTroyItem extends ValorItem {
    public static final String SLOT_ID = "items";

    public static final double MAGIC_ARMOR_BONUS = 30.0D;
    public static final double MAX_HEALTH_BONUS = 110.0D;
    public static final double COOLDOWN_REDUCTION_PERCENT = 7.5D;

    // ---- Rispote ----
    public static final double SHIELD_BASE_LV1 = 40.0D;
    public static final double SHIELD_BASE_LV5 = 80.0D;
    public static final double SHIELD_HEALTH_PERCENT = 7.0D;
    public static final int SHIELD_REFRESH_SECONDS = 15;

    // ---- Reconciliation ----
    public static final double CONVERT_PERCENT = 15.0D;

    private static final int MAX_LEVEL = 5;
    private static final int[] UPGRADE_COST = {10, 20, 30, 40};

    public MedallionOfTroyItem(Properties properties) {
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

    /** Flat part of the shield: linear from lv1 (40) to lv5 (80). */
    public static double shieldBase(int level) {
        int l = Mth.clamp(level, 1, MAX_LEVEL);
        return SHIELD_BASE_LV1 + (SHIELD_BASE_LV5 - SHIELD_BASE_LV1) * (l - 1) / (MAX_LEVEL - 1);
    }

    private static String percent(double value) {
        return DeathSickleItem.formatNumber(value) + "%";
    }

    @Override
    public List<RelicAbility> getAbilities() {
        return List.of(
                new RelicAbility(
                        Component.translatable("ability.valor_cns.medallion_of_troy.rispote.name"),
                        level -> Component.translatable("ability.valor_cns.medallion_of_troy.rispote.desc",
                                SHIELD_REFRESH_SECONDS,
                                DeathSickleItem.formatNumber(shieldBase(level)),
                                percent(SHIELD_HEALTH_PERCENT)),
                        true,
                        level -> List.of(Component.translatable("ability.valor_cns.medallion_of_troy.rispote.change",
                                DeathSickleItem.formatNumber(shieldBase(level)),
                                DeathSickleItem.formatNumber(shieldBase(level + 1))))),
                new RelicAbility(
                        Component.translatable("ability.valor_cns.medallion_of_troy.reconciliation.name"),
                        level -> Component.translatable("ability.valor_cns.medallion_of_troy.reconciliation.desc",
                                percent(CONVERT_PERCENT)),
                        false,
                        level -> List.of()));
    }

    @Override
    public List<Component> getStatLines() {
        return List.of(
                Component.translatable("stat.valor_cns.magic_armor",
                        "+" + DeathSickleItem.formatNumber(MAGIC_ARMOR_BONUS)),
                Component.translatable("stat.valor_cns.max_health",
                        "+" + DeathSickleItem.formatNumber(MAX_HEALTH_BONUS)),
                Component.translatable("stat.valor_cns.cooldown_reduction",
                        "+" + DeathSickleItem.formatNumber(COOLDOWN_REDUCTION_PERCENT) + "%"));
    }

    @Override
    public double getCooldownReductionPercent() {
        return COOLDOWN_REDUCTION_PERCENT;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                                        ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        modifiers.put(ModAttributes.MAGIC_ARMOR.get(), new AttributeModifier(uuid,
                "valor_cns:medallion_of_troy_magic_armor", MAGIC_ARMOR_BONUS, AttributeModifier.Operation.ADDITION));
        modifiers.put(Attributes.MAX_HEALTH, new AttributeModifier(uuid,
                "valor_cns:medallion_of_troy_max_health", MAX_HEALTH_BONUS, AttributeModifier.Operation.ADDITION));
        Attribute scr = ForgeRegistries.ATTRIBUTES.getValue(SCR_ID);
        if (scr != null) {
            boolean fraction = scr instanceof RangedAttribute ranged && ranged.getMaxValue() <= 1.0D;
            modifiers.put(scr, new AttributeModifier(uuid, "valor_cns:medallion_of_troy_cooldown_reduction",
                    fraction ? COOLDOWN_REDUCTION_PERCENT / 100.0D : COOLDOWN_REDUCTION_PERCENT,
                    AttributeModifier.Operation.ADDITION));
        }
        return modifiers;
    }

    public static boolean isEquipped(LivingEntity entity) {
        return getEquippedLevel(entity) > 0;
    }

    public static int getEquippedLevel(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> {
                    int best = 0;
                    for (SlotResult result : handler.findCurios(ModItems.MEDALLION_OF_TROY.get())) {
                        ItemStack stack = result.stack();
                        if (stack.getItem() instanceof MedallionOfTroyItem item) {
                            best = Math.max(best, item.getLevel(stack));
                        }
                    }
                    return best;
                })
                .orElse(0);
    }
}

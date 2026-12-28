package com.valorcns.items.item;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.valorcns.items.registry.ModAttributes;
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
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

/**
 * Longinus's Spear (Thuong Longinus) - relic for the "items" Curios slot. It cannot be upgraded.
 *
 * <p>Passive: +8 attack damage, +15% cooldown reduction (valor_cns:scr), +50 max health.
 * <p>Unique passive "Armor Reduction" (Pha Giap): +30 lethality (shared with the Astral Spear: the best one counts, see
 * ArmorReductionEvents).
 * <p>Unique passive "Shatter" (Toai Giap): dealing damage takes 6% of the armor of the victim, up to 4 stacks, for 5
 * seconds (0.2s between two stacks on the same target). See LonginusSpearEvents and ShatteredEffect.
 */
public class LonginusSpearItem extends ValorItem {
    public static final String SLOT_ID = "items";

    public static final double ATTACK_DAMAGE_BONUS = 8.0D;
    public static final double MAX_HEALTH_BONUS = 50.0D;
    /** Cooldown reduction in percent, on the attribute valor_cns:scr (another mod; nothing happens if it is absent). */
    public static final double COOLDOWN_REDUCTION_PERCENT = 15.0D;

    // ---- Armor Reduction ----
    public static final double LETHALITY_BONUS = 30.0D;

    // ---- Shatter ----
    /** Percent of the armor taken by every stack. */
    public static final double SHATTER_PERCENT_PER_STACK = 6.0D;
    public static final int SHATTER_MAX_STACKS = 4;
    public static final double SHATTER_DURATION_SECONDS = 5.0D;
    /** Time between two stacks on the same target (a stack can come from damage to several targets at once). */
    public static final double SHATTER_STACK_COOLDOWN_SECONDS = 0.2D;

    /** The relic cannot be upgraded: a single level, no level shown, no upgrade button. */
    private static final int MAX_LEVEL = 1;

    public LonginusSpearItem(Properties properties) {
        super(properties);
    }

    @Override
    public double getCooldownReductionPercent() {
        return COOLDOWN_REDUCTION_PERCENT;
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
        return List.of(
                new RelicAbility(
                        Component.translatable("ability.valor_cns.longinus_spear.armor_reduction.name"),
                        level -> Component.translatable("ability.valor_cns.longinus_spear.armor_reduction.desc",
                                DeathSickleItem.formatNumber(LETHALITY_BONUS)),
                        false,
                        level -> List.of()),
                new RelicAbility(
                        Component.translatable("ability.valor_cns.longinus_spear.shatter.name"),
                        level -> Component.translatable("ability.valor_cns.longinus_spear.shatter.desc",
                                DeathSickleItem.formatNumber(SHATTER_PERCENT_PER_STACK) + "%",
                                SHATTER_MAX_STACKS,
                                DeathSickleItem.formatNumber(SHATTER_DURATION_SECONDS),
                                DeathSickleItem.formatNumber(SHATTER_STACK_COOLDOWN_SECONDS)),
                        false,
                        level -> List.of()));
    }

    @Override
    public List<Component> getStatLines() {
        return List.of(
                Component.translatable("stat.valor_cns.attack_damage",
                        "+" + DeathSickleItem.formatNumber(ATTACK_DAMAGE_BONUS)),
                Component.translatable("stat.valor_cns.cooldown_reduction",
                        "+" + DeathSickleItem.formatNumber(COOLDOWN_REDUCTION_PERCENT) + "%"),
                Component.translatable("stat.valor_cns.max_health",
                        "+" + DeathSickleItem.formatNumber(MAX_HEALTH_BONUS)));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                                        ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        modifiers.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(uuid,
                "valor_cns:longinus_spear_attack_damage", ATTACK_DAMAGE_BONUS, AttributeModifier.Operation.ADDITION));
        modifiers.put(Attributes.MAX_HEALTH, new AttributeModifier(uuid,
                "valor_cns:longinus_spear_max_health", MAX_HEALTH_BONUS, AttributeModifier.Operation.ADDITION));
        // the lethality of "Armor Reduction" is given by ArmorReductionEvents (shared with the Astral Spear, no stacking)
        Attribute scr = ForgeRegistries.ATTRIBUTES.getValue(SCR_ID);
        if (scr != null) {
            // a fraction (0.15) if the attribute is limited to 0..1, otherwise the number of percent points (15)
            boolean fraction = scr instanceof RangedAttribute ranged && ranged.getMaxValue() <= 1.0D;
            modifiers.put(scr, new AttributeModifier(uuid, "valor_cns:longinus_spear_cooldown_reduction",
                    fraction ? COOLDOWN_REDUCTION_PERCENT / 100.0D : COOLDOWN_REDUCTION_PERCENT,
                    AttributeModifier.Operation.ADDITION));
        }
        return modifiers;
    }

    /** The lethality is the "Armor Reduction" passive: it is described there, so its raw line is not repeated. */
    @Override
    public List<Component> getAttributesTooltip(List<Component> tooltips, ItemStack stack) {
        List<Component> shown = super.getAttributesTooltip(tooltips, stack);
        String name = Component.translatable("attribute.valor_cns.lethality").getString();
        List<Component> result = new ArrayList<>();
        for (Component line : shown) {
            if (!line.getString().contains(name)) {
                result.add(line);
            }
        }
        return result;
    }

    public static boolean isEquipped(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> !handler.findCurios(ModItems.LONGINUS_SPEAR.get()).isEmpty())
                .orElse(false);
    }
}

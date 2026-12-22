package com.valorcns.items.item;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.valorcns.items.registry.ModAttributes;
import com.valorcns.items.registry.ModItems;
import com.valorcns.items.relic.RelicAbility;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

/**
 * Dawning Star (Diet Than Cung) - relic for the "items" Curios slot. It cannot be upgraded.
 *
 * <p>Passive: +7.5 attack damage, +30% attack speed, +15% crit rate.
 * <p>Unique passive "Dawning Star" (Pha Than): normal attacks deal 1 additional physical damage, cooldown 0.2s (see
 * DawningStarEvents).
 * <p>Unique passive "Piercing" (Xuyen Thau): +40% armor penetration. It is the same passive as the one of the Muramasa and
 * they do not stack: the one of the item that was equipped first is used (see MuramasaEvents).
 */
public class DawningStarItem extends ValorItem {
    public static final String SLOT_ID = "items";

    public static final double ATTACK_DAMAGE_BONUS = 7.5D;
    /** Attack speed, the way the mod does percentages of it: 0.30 added to the attribute = +30%. */
    public static final double ATTACK_SPEED_BONUS = 0.30D;
    /** Added to the crit rate attribute: 0.15 = 15%. */
    public static final double CRIT_RATE_BONUS = 0.15D;

    // ---- Dawning Star ----
    public static final double EXTRA_PHYSICAL_DAMAGE = 1.0D;
    public static final double EXTRA_DAMAGE_COOLDOWN_SECONDS = 0.2D;

    // ---- Piercing ----
    /** Armor penetration in percent (valor_cns:armor_penetration_percent). */
    public static final double PIERCING_PERCENT = 40.0D;

    /** The relic cannot be upgraded: a single level, no level shown, no upgrade button. */
    private static final int MAX_LEVEL = 1;

    public DawningStarItem(Properties properties) {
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
        return List.of(
                new RelicAbility(
                        Component.translatable("ability.valor_cns.dawning_star.dawning_star.name"),
                        level -> Component.translatable("ability.valor_cns.dawning_star.dawning_star.desc",
                                DeathSickleItem.formatNumber(EXTRA_PHYSICAL_DAMAGE),
                                DeathSickleItem.formatNumber(EXTRA_DAMAGE_COOLDOWN_SECONDS)),
                        false,
                        level -> List.of()),
                new RelicAbility(
                        Component.translatable("ability.valor_cns.dawning_star.piercing.name"),
                        level -> Component.translatable("ability.valor_cns.dawning_star.piercing.desc",
                                DeathSickleItem.formatNumber(PIERCING_PERCENT) + "%"),
                        false,
                        level -> List.of()));
    }

    @Override
    public List<Component> getStatLines() {
        return List.of(
                Component.translatable("stat.valor_cns.attack_damage",
                        "+" + DeathSickleItem.formatNumber(ATTACK_DAMAGE_BONUS)),
                Component.translatable("stat.valor_cns.attack_speed",
                        "+" + DeathSickleItem.formatNumber(ATTACK_SPEED_BONUS * 100.0D) + "%"),
                Component.translatable("stat.valor_cns.crit_rate",
                        "+" + DeathSickleItem.formatNumber(CRIT_RATE_BONUS * 100.0D) + "%"));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                                        ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        modifiers.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(uuid,
                "valor_cns:dawning_star_attack_damage", ATTACK_DAMAGE_BONUS, AttributeModifier.Operation.ADDITION));
        modifiers.put(Attributes.ATTACK_SPEED, new AttributeModifier(uuid,
                "valor_cns:dawning_star_attack_speed", ATTACK_SPEED_BONUS, AttributeModifier.Operation.ADDITION));
        modifiers.put(ModAttributes.CRIT_RATE.get(), new AttributeModifier(uuid,
                "valor_cns:dawning_star_crit_rate", CRIT_RATE_BONUS, AttributeModifier.Operation.ADDITION));
        return modifiers;
    }

    /** Attack speed and crit rate are shown as percents (+30%, +15%) instead of the raw values (+0.3, +0.15). */
    @Override
    public List<Component> getAttributesTooltip(List<Component> tooltips, ItemStack stack) {
        String speedName = Component.translatable(Attributes.ATTACK_SPEED.getDescriptionId()).getString();
        String rateName = Component.translatable("attribute.valor_cns.crit_rate").getString();
        List<Component> result = new ArrayList<>();
        for (Component line : super.getAttributesTooltip(tooltips, stack)) {
            String text = line.getString();
            if (!text.contains(speedName) && !text.contains(rateName)) {
                result.add(line);
            }
        }
        result.add(Component.translatable("stat.valor_cns.attack_speed",
                "+" + DeathSickleItem.formatNumber(ATTACK_SPEED_BONUS * 100.0D) + "%").withStyle(ChatFormatting.BLUE));
        result.add(Component.translatable("stat.valor_cns.crit_rate",
                "+" + DeathSickleItem.formatNumber(CRIT_RATE_BONUS * 100.0D) + "%").withStyle(ChatFormatting.BLUE));
        return result;
    }

    public static boolean isEquipped(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> !handler.findCurios(ModItems.DAWNING_STAR.get()).isEmpty())
                .orElse(false);
    }
}

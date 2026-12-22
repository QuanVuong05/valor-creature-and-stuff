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
 * Rhea's Blessing (Quyen Truong Rhea) - relic for the "items" Curios slot. It cannot be upgraded.
 *
 * <p>Passive: +16 magic damage, +80 max health, +25% magic lifesteal.
 * <p>Unique passive "Conversion" (Chuyen Hoa): every 2% of magic lifesteal (all of it, from any item) gives 1% cooldown
 * reduction (see RheasBlessingEvents). The magic lifesteal is not lost.
 */
public class RheasBlessingItem extends ValorItem {
    public static final String SLOT_ID = "items";

    public static final double MAGIC_DAMAGE_BONUS = 16.0D;
    public static final double MAX_HEALTH_BONUS = 80.0D;
    /** Added to the magic lifesteal attribute: 0.25 = 25%. */
    public static final double MAGIC_LIFESTEAL_BONUS = 0.25D;

    // ---- Conversion ----
    /** Percent of magic lifesteal that makes one step... */
    public static final double LIFESTEAL_PERCENT_PER_STEP = 2.0D;
    /** ...and the percent of cooldown reduction that every step gives. */
    public static final double COOLDOWN_REDUCTION_PERCENT_PER_STEP = 1.0D;

    /** The relic cannot be upgraded: a single level, no level shown, no upgrade button. */
    private static final int MAX_LEVEL = 1;

    public RheasBlessingItem(Properties properties) {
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
                Component.translatable("ability.valor_cns.rheas_blessing.conversion.name"),
                level -> Component.translatable("ability.valor_cns.rheas_blessing.conversion.desc",
                        DeathSickleItem.formatNumber(LIFESTEAL_PERCENT_PER_STEP) + "%",
                        DeathSickleItem.formatNumber(COOLDOWN_REDUCTION_PERCENT_PER_STEP) + "%"),
                false,
                level -> List.of()));
    }

    @Override
    public List<Component> getStatLines() {
        return List.of(
                Component.translatable("stat.valor_cns.magic_damage",
                        "+" + DeathSickleItem.formatNumber(MAGIC_DAMAGE_BONUS)),
                Component.translatable("stat.valor_cns.max_health",
                        "+" + DeathSickleItem.formatNumber(MAX_HEALTH_BONUS)),
                Component.translatable("stat.valor_cns.magic_lifesteal",
                        "+" + DeathSickleItem.formatNumber(MAGIC_LIFESTEAL_BONUS * 100.0D) + "%"));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                                        ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        modifiers.put(ModAttributes.MAGIC_DAMAGE.get(), new AttributeModifier(uuid,
                "valor_cns:rheas_blessing_magic_damage", MAGIC_DAMAGE_BONUS, AttributeModifier.Operation.ADDITION));
        modifiers.put(Attributes.MAX_HEALTH, new AttributeModifier(uuid,
                "valor_cns:rheas_blessing_max_health", MAX_HEALTH_BONUS, AttributeModifier.Operation.ADDITION));
        modifiers.put(ModAttributes.MAGIC_LIFESTEAL.get(), new AttributeModifier(uuid,
                "valor_cns:rheas_blessing_magic_lifesteal", MAGIC_LIFESTEAL_BONUS,
                AttributeModifier.Operation.ADDITION));
        return modifiers;
    }

    /** The magic lifesteal is shown as a percent (+25%) instead of the raw value (+0.25). */
    @Override
    public List<Component> getAttributesTooltip(List<Component> tooltips, ItemStack stack) {
        String name = Component.translatable("attribute.valor_cns.magic_lifesteal").getString();
        List<Component> result = new ArrayList<>();
        for (Component line : super.getAttributesTooltip(tooltips, stack)) {
            if (!line.getString().contains(name)) {
                result.add(line);
            }
        }
        result.add(Component.translatable("stat.valor_cns.magic_lifesteal",
                "+" + DeathSickleItem.formatNumber(MAGIC_LIFESTEAL_BONUS * 100.0D) + "%").withStyle(ChatFormatting.BLUE));
        return result;
    }

    public static boolean isEquipped(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> !handler.findCurios(ModItems.RHEAS_BLESSING.get()).isEmpty())
                .orElse(false);
    }
}

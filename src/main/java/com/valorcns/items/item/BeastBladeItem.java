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
 * Beast Blade (Quy Kiem) - relic for the "items" Curios slot. It cannot be upgraded.
 *
 * <p>Passive: +9 attack damage, +25% lifesteal, +50 max health.
 * <p>Unique passive "Blood Curse" (Huyet Yen): restores health equal to 20% of the physical damage dealt by skills (see
 * BloodCurseEvents). The lifesteal itself only works on normal attacks, so this covers the skills.
 */
public class BeastBladeItem extends ValorItem {
    public static final String SLOT_ID = "items";

    public static final double ATTACK_DAMAGE_BONUS = 9.0D;
    /** Added to the lifesteal attribute: 0.25 = 25%. */
    public static final double LIFESTEAL_BONUS = 0.25D;
    public static final double MAX_HEALTH_BONUS = 50.0D;

    // ---- Blood Curse ----
    /** Part of the physical damage dealt by skills that is healed back, in percent. */
    public static final double BLOOD_CURSE_PERCENT = 20.0D;

    /** The relic cannot be upgraded: a single level, no level shown, no upgrade button. */
    private static final int MAX_LEVEL = 1;

    public BeastBladeItem(Properties properties) {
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
                Component.translatable("ability.valor_cns.beast_blade.blood_curse.name"),
                level -> Component.translatable("ability.valor_cns.beast_blade.blood_curse.desc",
                        DeathSickleItem.formatNumber(BLOOD_CURSE_PERCENT) + "%"),
                false,
                level -> List.of()));
    }

    @Override
    public List<Component> getStatLines() {
        return List.of(
                Component.translatable("stat.valor_cns.attack_damage",
                        "+" + DeathSickleItem.formatNumber(ATTACK_DAMAGE_BONUS)),
                Component.translatable("stat.valor_cns.lifesteal",
                        "+" + DeathSickleItem.formatNumber(LIFESTEAL_BONUS * 100.0D) + "%"),
                Component.translatable("stat.valor_cns.max_health",
                        "+" + DeathSickleItem.formatNumber(MAX_HEALTH_BONUS)));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                                        ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        modifiers.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(uuid,
                "valor_cns:beast_blade_attack_damage", ATTACK_DAMAGE_BONUS, AttributeModifier.Operation.ADDITION));
        modifiers.put(ModAttributes.LIFESTEAL.get(), new AttributeModifier(uuid,
                "valor_cns:beast_blade_lifesteal", LIFESTEAL_BONUS, AttributeModifier.Operation.ADDITION));
        modifiers.put(Attributes.MAX_HEALTH, new AttributeModifier(uuid,
                "valor_cns:beast_blade_max_health", MAX_HEALTH_BONUS, AttributeModifier.Operation.ADDITION));
        return modifiers;
    }

    /** The lifesteal is shown as a percent (+25%) instead of the raw value (+0.25). */
    @Override
    public List<Component> getAttributesTooltip(List<Component> tooltips, ItemStack stack) {
        String name = Component.translatable("attribute.valor_cns.lifesteal").getString();
        List<Component> result = new ArrayList<>();
        for (Component line : super.getAttributesTooltip(tooltips, stack)) {
            if (!line.getString().contains(name)) {
                result.add(line);
            }
        }
        result.add(Component.translatable("stat.valor_cns.lifesteal",
                "+" + DeathSickleItem.formatNumber(LIFESTEAL_BONUS * 100.0D) + "%").withStyle(ChatFormatting.BLUE));
        return result;
    }

    public static boolean isEquipped(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> !handler.findCurios(ModItems.BEAST_BLADE.get()).isEmpty())
                .orElse(false);
    }
}

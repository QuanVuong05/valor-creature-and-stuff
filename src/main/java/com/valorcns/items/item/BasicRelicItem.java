package com.valorcns.items.item;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.valorcns.items.registry.ModAttributes;
import com.valorcns.items.relic.RelicAbility;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;

/**
 * The basic relics for the "items" Curios slot: one stat, no unique passive, no upgrade (one level).
 * Short Sword (+2 attack damage), Dagger (+10% attack speed), Gloves (+8% crit rate),
 * Cleaving Claymore (+7.5 attack damage).
 */
public class BasicRelicItem extends ValorItem {
    public static final String SLOT_ID = "items";

    public enum Stat { ATTACK_DAMAGE, ATTACK_SPEED, CRIT_RATE, LIFESTEAL, MAX_HEALTH, MAX_MANA }

    /** One or two stats. A value is added to the attribute: attack damage in points, the others as fractions (0.1 = 10%). */
    private final List<Stat> stats = new ArrayList<>();
    private final List<Double> values = new ArrayList<>();
    private final String id;

    public BasicRelicItem(Properties properties, String id, Stat stat, double value) {
        super(properties);
        this.id = id;
        stats.add(stat);
        values.add(value);
    }

    public BasicRelicItem(Properties properties, String id, Stat stat, double value, Stat stat2, double value2) {
        this(properties, id, stat, value);
        stats.add(stat2);
        values.add(value2);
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
        return List.of();
    }

    private Component statLine(int i) {
        Stat stat = stats.get(i);
        double value = values.get(i);
        return switch (stat) {
            case ATTACK_DAMAGE -> Component.translatable("stat.valor_cns.attack_damage",
                    "+" + DeathSickleItem.formatNumber(value));
            case ATTACK_SPEED -> Component.translatable("stat.valor_cns.attack_speed",
                    "+" + DeathSickleItem.formatNumber(value * 100.0D) + "%");
            case CRIT_RATE -> Component.translatable("stat.valor_cns.crit_rate",
                    "+" + DeathSickleItem.formatNumber(value * 100.0D) + "%");
            case LIFESTEAL -> Component.translatable("stat.valor_cns.lifesteal",
                    "+" + DeathSickleItem.formatNumber(value * 100.0D) + "%");
            case MAX_HEALTH -> Component.translatable("stat.valor_cns.max_health",
                    "+" + DeathSickleItem.formatNumber(value));
            case MAX_MANA -> Component.translatable("stat.valor_cns.max_mana",
                    "+" + DeathSickleItem.formatNumber(value));
        };
    }

    @Override
    public List<Component> getStatLines() {
        List<Component> lines = new ArrayList<>();
        for (int i = 0; i < stats.size(); i++) {
            lines.add(statLine(i));
        }
        return lines;
    }

    @Override
    protected double getAttackSpeedBonus() {
        double bonus = 0.0D;
        for (int i = 0; i < stats.size(); i++) {
            if (stats.get(i) == Stat.ATTACK_SPEED) {
                bonus += values.get(i);
            }
        }
        return bonus;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                                        ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        for (int i = 0; i < stats.size(); i++) {
            Stat stat = stats.get(i);
            double value = values.get(i);
            // each stat of the item has its own id (the attributes are different, so the same uuid is fine)
            String name = "valor_cns:" + id + "_" + stat.name().toLowerCase();
            Attribute attribute = switch (stat) {
                case ATTACK_DAMAGE -> Attributes.ATTACK_DAMAGE;
                case ATTACK_SPEED -> Attributes.ATTACK_SPEED;
                case CRIT_RATE -> ModAttributes.CRIT_RATE.get();
                case LIFESTEAL -> ModAttributes.LIFESTEAL.get();
                case MAX_HEALTH -> Attributes.MAX_HEALTH;
                case MAX_MANA -> ModAttributes.MAX_MANA.get();
            };
            modifiers.put(attribute, new AttributeModifier(uuid, name, value, AttributeModifier.Operation.ADDITION));
        }
        return modifiers;
    }

    /** The crit rate and the lifesteal are shown as a percent (+8%) instead of the raw value (+0.08). */
    @Override
    public List<Component> getAttributesTooltip(List<Component> tooltips, ItemStack stack) {
        List<Component> shown = super.getAttributesTooltip(tooltips, stack);
        List<Component> result = new ArrayList<>(shown);
        for (int i = 0; i < stats.size(); i++) {
            String attributeName;
            if (stats.get(i) == Stat.CRIT_RATE) {
                attributeName = "attribute.valor_cns.crit_rate";
            } else if (stats.get(i) == Stat.LIFESTEAL) {
                attributeName = "attribute.valor_cns.lifesteal";
            } else {
                continue;
            }
            String name = Component.translatable(attributeName).getString();
            result.removeIf(line -> line.getString().contains(name));
            result.add(statLine(i).copy().withStyle(ChatFormatting.BLUE));
        }
        return result;
    }
}

package com.valorcns.items.item;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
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
 * Muramasa - relic for the "items" Curios slot.
 *
 * <p>Passive: +8 attack damage, +50 max health.
 * <p>Unique passive "Piercing": armor penetration (percent), grows with the level (see MuramasaEvents).
 */
public class MuramasaItem extends ValorItem {
    public static final String SLOT_ID = "items";

    /** Cooldown reduction in percent, on the attribute valor_cns:scr (another mod; nothing happens if it is absent). */
    public static final double COOLDOWN_REDUCTION_PERCENT = 7.5D;

    public static final double ATTACK_DAMAGE_BONUS = 8.0D;
    public static final double MAX_HEALTH_BONUS = 50.0D;

    /** Armor penetration in percent, for levels 1..5. */
    private static final double[] PENETRATION_PERCENT = {35.0, 36.0, 37.0, 38.0, 40.0};
    private static final int[] UPGRADE_COST = {10, 20, 30, 40};

    public MuramasaItem(Properties properties) {
        super(properties);
    }

    public static double getPenetrationPercent(int level) {
        return PENETRATION_PERCENT[Mth.clamp(level - 1, 0, PENETRATION_PERCENT.length - 1)];
    }

    @Override
    public int getMaxLevel() {
        return PENETRATION_PERCENT.length;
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
    public List<RelicAbility> getAbilities() {
        return List.of(new RelicAbility(
                Component.translatable("ability.valor_cns.muramasa.piercing.name"),
                level -> Component.translatable("ability.valor_cns.muramasa.piercing.desc",
                        DeathSickleItem.formatNumber(getPenetrationPercent(level)) + "%"),
                true,
                level -> List.of(Component.translatable("ability.valor_cns.muramasa.piercing.change",
                        DeathSickleItem.formatNumber(getPenetrationPercent(level)) + "%",
                        DeathSickleItem.formatNumber(getPenetrationPercent(level + 1)) + "%"))));
    }

    @Override
    public List<Component> getStatLines() {
        return List.of(
                Component.translatable("stat.valor_cns.attack_damage",
                        "+" + DeathSickleItem.formatNumber(ATTACK_DAMAGE_BONUS)),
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
        modifiers.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(uuid,
                "valor_cns:muramasa_attack_damage", ATTACK_DAMAGE_BONUS, AttributeModifier.Operation.ADDITION));
        modifiers.put(Attributes.MAX_HEALTH, new AttributeModifier(uuid,
                "valor_cns:muramasa_max_health", MAX_HEALTH_BONUS, AttributeModifier.Operation.ADDITION));
        Attribute scr = ForgeRegistries.ATTRIBUTES.getValue(SCR_ID);
        if (scr != null) {
            // a fraction (0.075) if the attribute is limited to 0..1, otherwise the number of percent points (7.5)
            boolean fraction = scr instanceof RangedAttribute ranged && ranged.getMaxValue() <= 1.0D;
            modifiers.put(scr, new AttributeModifier(uuid, "valor_cns:muramasa_cooldown_reduction",
                    fraction ? COOLDOWN_REDUCTION_PERCENT / 100.0D : COOLDOWN_REDUCTION_PERCENT,
                    AttributeModifier.Operation.ADDITION));
        }
        return modifiers;
    }

    /** Highest level of the Muramasa worn by the entity, 0 if none. */
    public static int getEquippedLevel(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> {
                    int best = 0;
                    for (SlotResult result : handler.findCurios(ModItems.MURAMASA.get())) {
                        ItemStack stack = result.stack();
                        if (stack.getItem() instanceof MuramasaItem item) {
                            best = Math.max(best, item.getLevel(stack));
                        }
                    }
                    return best;
                })
                .orElse(0);
    }
}

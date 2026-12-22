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
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;

/**
 * Staff of Null - relic for the "items" Curios slot.
 *
 * <p>Passive: +21 magic damage, +7.5% cooldown reduction (valor_cns:scr).
 * <p>Unique passive "Tranquil Soul": magic penetration (percent), grows with the level (see StaffOfNullEvents).
 */
public class StaffOfNullItem extends ValorItem {
    public static final String SLOT_ID = "items";

    public static final double MAGIC_DAMAGE_BONUS = 21.0D;

    /** Cooldown reduction in percent, on the attribute valor_cns:scr (another mod; nothing happens if it is absent). */
    public static final double COOLDOWN_REDUCTION_PERCENT = 7.5D;

    /** Magic penetration in percent, for levels 1..5. */
    private static final double[] PENETRATION_PERCENT = {40.0, 41.25, 42.5, 43.75, 45.0};
    private static final int[] UPGRADE_COST = {10, 20, 30, 40};

    public StaffOfNullItem(Properties properties) {
        super(properties);
    }

    @Override
    public double getCooldownReductionPercent() {
        return COOLDOWN_REDUCTION_PERCENT;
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
                Component.translatable("ability.valor_cns.staff_of_null.tranquil_soul.name"),
                level -> Component.translatable("ability.valor_cns.staff_of_null.tranquil_soul.desc",
                        DeathSickleItem.formatNumber(getPenetrationPercent(level)) + "%"),
                true,
                level -> List.of(Component.translatable("ability.valor_cns.staff_of_null.tranquil_soul.change",
                        DeathSickleItem.formatNumber(getPenetrationPercent(level)) + "%",
                        DeathSickleItem.formatNumber(getPenetrationPercent(level + 1)) + "%"))));
    }

    @Override
    public List<Component> getStatLines() {
        return List.of(
                Component.translatable("stat.valor_cns.magic_damage",
                        "+" + DeathSickleItem.formatNumber(MAGIC_DAMAGE_BONUS)),
                Component.translatable("stat.valor_cns.cooldown_reduction",
                        "+" + DeathSickleItem.formatNumber(COOLDOWN_REDUCTION_PERCENT) + "%"));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                                        ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        modifiers.put(ModAttributes.MAGIC_DAMAGE.get(), new AttributeModifier(uuid,
                "valor_cns:staff_of_null_magic_damage", MAGIC_DAMAGE_BONUS, AttributeModifier.Operation.ADDITION));
        Attribute scr = ForgeRegistries.ATTRIBUTES.getValue(SCR_ID);
        if (scr != null) {
            // a fraction (0.075) if the attribute is limited to 0..1, otherwise the number of percent points (7.5)
            boolean fraction = scr instanceof RangedAttribute ranged && ranged.getMaxValue() <= 1.0D;
            modifiers.put(scr, new AttributeModifier(uuid, "valor_cns:staff_of_null_cooldown_reduction",
                    fraction ? COOLDOWN_REDUCTION_PERCENT / 100.0D : COOLDOWN_REDUCTION_PERCENT,
                    AttributeModifier.Operation.ADDITION));
        }
        return modifiers;
    }

    /** Highest level of the Staff of Null worn by the entity, 0 if none. */
    public static int getEquippedLevel(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> {
                    int best = 0;
                    for (SlotResult result : handler.findCurios(ModItems.STAFF_OF_NULL.get())) {
                        ItemStack stack = result.stack();
                        if (stack.getItem() instanceof StaffOfNullItem item) {
                            best = Math.max(best, item.getLevel(stack));
                        }
                    }
                    return best;
                })
                .orElse(0);
    }
}

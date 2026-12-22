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
 * Soaring Aura (Gươm Hiền Triết) - relic for the "items" Curios slot.
 *
 * <p>Passive: +14 magic damage, +6 max health.
 * <p>Unique passive "Extermination": Skills and normal attacks hitting an enemy hero/mob increase magic pierce,
 * stacking up to 10 times and lasting for 5 seconds (see ExterminationEvents).
 */
public class SoaringAuraItem extends ValorItem {
    public static final String SLOT_ID = "items";

    /** Cooldown reduction in percent, on the attribute valor_cns:scr (another mod; nothing happens if it is absent). */
    public static final double COOLDOWN_REDUCTION_PERCENT = 10.0D;

    public static final double MAGIC_DAMAGE_BONUS = 14.0D;
    public static final double MAX_HEALTH_BONUS = 60.0D;

    private static final int MAX_LEVEL = 5;
    private static final int[] UPGRADE_COST = {10, 20, 30, 40};

    public SoaringAuraItem(Properties properties) {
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
    public List<RelicAbility> getAbilities() {
        return List.of(new RelicAbility(
                Component.translatable("ability.valor_cns.soaring_aura.extermination.name"),
                level -> Component.translatable("ability.valor_cns.soaring_aura.extermination.desc",
                        DeathSickleItem.formatNumber(ValorConfig.exterminationPierce(level)),
                        ValorConfig.exterminationMaxStacks(),
                        DeathSickleItem.formatNumber(ValorConfig.exterminationSeconds())),
                true,
                level -> List.of(Component.translatable("ability.valor_cns.soaring_aura.extermination.change",
                        DeathSickleItem.formatNumber(ValorConfig.exterminationPierce(level)),
                        DeathSickleItem.formatNumber(ValorConfig.exterminationPierce(level + 1))))));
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
    public double getCooldownReductionPercent() {
        return COOLDOWN_REDUCTION_PERCENT;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                                        ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        modifiers.put(ModAttributes.MAGIC_DAMAGE.get(), new AttributeModifier(uuid,
                "valor_cns:soaring_aura_magic_damage", MAGIC_DAMAGE_BONUS,
                AttributeModifier.Operation.ADDITION));
        modifiers.put(Attributes.MAX_HEALTH, new AttributeModifier(uuid,
                "valor_cns:soaring_aura_max_health", MAX_HEALTH_BONUS,
                AttributeModifier.Operation.ADDITION));
        Attribute scr = ForgeRegistries.ATTRIBUTES.getValue(SCR_ID);
        if (scr != null) {
            // a fraction (0.075) if the attribute is limited to 0..1, otherwise the number of percent points (7.5)
            boolean fraction = scr instanceof RangedAttribute ranged && ranged.getMaxValue() <= 1.0D;
            modifiers.put(scr, new AttributeModifier(uuid, "valor_cns:soaring_aura_cooldown_reduction",
                    fraction ? COOLDOWN_REDUCTION_PERCENT / 100.0D : COOLDOWN_REDUCTION_PERCENT,
                    AttributeModifier.Operation.ADDITION));
        }
        return modifiers;
    }

    public static boolean isEquipped(LivingEntity entity) {
        return getEquippedLevel(entity) > 0;
    }

    /** Highest level of the Soaring Aura worn by the entity, 0 if none. */
    public static int getEquippedLevel(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> {
                    int best = 0;
                    for (SlotResult result : handler.findCurios(ModItems.SOARING_AURA.get())) {
                        ItemStack stack = result.stack();
                        if (stack.getItem() instanceof SoaringAuraItem item) {
                            best = Math.max(best, item.getLevel(stack));
                        }
                    }
                    return best;
                })
                .orElse(0);
    }
}

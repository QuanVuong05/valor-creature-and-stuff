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
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.SlotContext;

/**
 * Blitz Blade - relic for the "items" Curios slot.
 *
 * <p>Passive: +0.35 attack speed and +8% movement speed.
 * <p>Unique passive "Chain Lightning" (Chớp Giật, 5 levels): every basic attack, melee or ranged, deals a little extra
 * magic damage; every 3rd one also strikes for more and the lightning jumps to the enemies around. The damage is a flat
 * number per level (0.45 / 15 at level 1, 0.87 / 43 at level 5).
 */
public class BlitzBladeItem extends ValorItem {
    public static final String SLOT_ID = "items";

    /** Added to the attack speed attribute (ADDITION). */
    public static final double ATTACK_SPEED_BONUS = 0.35D;
    /** Movement speed multiplier on the base value (MULTIPLY_BASE): 0.08 = +8%. */
    public static final double MOVEMENT_SPEED_BONUS = 0.08D;

    /** Extra magic damage of every basic attack, for levels 1..5. */
    private static final double[] BONUS_DAMAGE = {0.45D, 0.555D, 0.66D, 0.765D, 0.87D};
    /** Magic damage of the chain lightning (the 3rd attack, and every enemy it jumps to), for levels 1..5. */
    private static final double[] SPREAD_DAMAGE = {15.0D, 22.0D, 29.0D, 36.0D, 43.0D};
    /** Cooldown of the chain, in ticks (6 ticks = 0.3 seconds). */
    public static final int CHAIN_COOLDOWN_TICKS = 6;
    /** Experience levels to upgrade from level 1->2, 2->3, 3->4, 4->5. */
    private static final int[] UPGRADE_COST = {10, 20, 30, 40};

    public BlitzBladeItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getMaxLevel() {
        return BONUS_DAMAGE.length;
    }

    @Override
    public int getUpgradeCost(int level) {
        return UPGRADE_COST[Mth.clamp(level - 1, 0, UPGRADE_COST.length - 1)];
    }

    @Override
    public String getSlotId() {
        return SLOT_ID;
    }

    public static double getBonusDamage(int level) {
        return BONUS_DAMAGE[Mth.clamp(level, 1, BONUS_DAMAGE.length) - 1];
    }

    public static double getSpreadDamage(int level) {
        return SPREAD_DAMAGE[Mth.clamp(level, 1, SPREAD_DAMAGE.length) - 1];
    }

    @Override
    public List<RelicAbility> getAbilities() {
        return List.of(
                new RelicAbility(
                        Component.translatable("ability.valor_cns.blitz_blade.chain_lightning.name"),
                        level -> Component.translatable("ability.valor_cns.blitz_blade.chain_lightning.desc",
                                DeathSickleItem.formatNumber(getBonusDamage(level)),
                                DeathSickleItem.formatNumber(getSpreadDamage(level)),
                                DeathSickleItem.formatNumber(CHAIN_COOLDOWN_TICKS / 20.0D)),
                        true,
                        level -> List.of(
                                Component.translatable("ability.valor_cns.blitz_blade.chain_lightning.change.bonus",
                                        DeathSickleItem.formatNumber(getBonusDamage(level)),
                                        DeathSickleItem.formatNumber(getBonusDamage(level + 1))),
                                Component.translatable("ability.valor_cns.blitz_blade.chain_lightning.change.spread",
                                        DeathSickleItem.formatNumber(getSpreadDamage(level)),
                                        DeathSickleItem.formatNumber(getSpreadDamage(level + 1))))));
    }

    @Override
    protected double getAttackSpeedBonus() {
        return ATTACK_SPEED_BONUS;
    }

    @Override
    public List<Component> getStatLines() {
        return List.of(
                Component.translatable("stat.valor_cns.attack_speed", "+" + DeathSickleItem.formatNumber(ATTACK_SPEED_BONUS * 100.0D) + "%"),
                Component.translatable("stat.valor_cns.movement_speed",
                        "+" + Math.round(MOVEMENT_SPEED_BONUS * 100) + "%"));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                                        ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        modifiers.put(Attributes.ATTACK_SPEED, new AttributeModifier(uuid,
                "valor_cns:blitz_blade_attack_speed", ATTACK_SPEED_BONUS, AttributeModifier.Operation.ADDITION));
        modifiers.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(uuid,
                "valor_cns:blitz_blade_movement_speed", MOVEMENT_SPEED_BONUS,
                AttributeModifier.Operation.MULTIPLY_BASE));
        return modifiers;
    }

    /**
     * Level of the Blitz Blade worn by the entity, or 0 if none is worn.
     * If several are worn, the highest level is used.
     */
    public static int getEquippedLevel(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> {
                    int best = 0;
                    for (SlotResult result : handler.findCurios(ModItems.BLITZ_BLADE.get())) {
                        ItemStack stack = result.stack();
                        if (stack.getItem() instanceof BlitzBladeItem blade) {
                            best = Math.max(best, blade.getLevel(stack));
                        }
                    }
                    return best;
                })
                .orElse(0);
    }
}

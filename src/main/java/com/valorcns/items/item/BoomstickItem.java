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
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;

/**
 * Boomstick (Trượng Bùng Nổ) - relic for the "items" Curios slot.
 *
 * <p>Passive: +22 magic damage, +7.5% movement speed.
 * <p>Unique passive "Magic Echo" (Vang Vọng): the first target hit by a skill explodes, dealing magic damage to the
 * enemies around it, with a cooldown (see BoomstickEvents).
 */
public class BoomstickItem extends ValorItem {
    public static final String SLOT_ID = "items";

    public static final double MAGIC_DAMAGE_BONUS = 22.0D;

    /** Movement speed multiplier on the base value (MULTIPLY_BASE): 0.075 = +7.5%. */
    public static final double MOVEMENT_SPEED_BONUS = 0.075D;

    private static final int MAX_LEVEL = 5;
    private static final int[] UPGRADE_COST = {10, 20, 30, 40};

    public BoomstickItem(Properties properties) {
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
        return List.of(
                new RelicAbility(
                        Component.translatable("ability.valor_cns.boomstick.magic_echo.name"),
                        level -> Component.translatable("ability.valor_cns.boomstick.magic_echo.desc",
                                DeathSickleItem.formatNumber(ValorConfig.magicEchoDamage(level)),
                                DeathSickleItem.formatNumber(ValorConfig.magicEchoMagicPercent()) + "%",
                                DeathSickleItem.formatNumber(ValorConfig.magicEchoCooldownSeconds())),
                        true,
                        level -> List.of(Component.translatable(
                                "ability.valor_cns.boomstick.magic_echo.change",
                                DeathSickleItem.formatNumber(ValorConfig.magicEchoDamage(level)),
                                DeathSickleItem.formatNumber(ValorConfig.magicEchoDamage(level + 1))))));
    }

    @Override
    public List<Component> getStatLines() {
        return List.of(
                Component.translatable("stat.valor_cns.magic_damage",
                        "+" + DeathSickleItem.formatNumber(MAGIC_DAMAGE_BONUS)),
                Component.translatable("stat.valor_cns.movement_speed",
                        "+" + DeathSickleItem.formatNumber(MOVEMENT_SPEED_BONUS * 100.0D) + "%"));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                                        ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        modifiers.put(ModAttributes.MAGIC_DAMAGE.get(), new AttributeModifier(uuid,
                "valor_cns:boomstick_magic_damage", MAGIC_DAMAGE_BONUS,
                AttributeModifier.Operation.ADDITION));
        modifiers.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(uuid,
                "valor_cns:boomstick_movement_speed", MOVEMENT_SPEED_BONUS,
                AttributeModifier.Operation.MULTIPLY_BASE));
        return modifiers;
    }

    /** Highest level of the Boomstick worn by the entity, 0 if none. */
    public static int getEquippedLevel(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> {
                    int best = 0;
                    for (SlotResult result : handler.findCurios(ModItems.BOOMSTICK.get())) {
                        ItemStack stack = result.stack();
                        if (stack.getItem() instanceof BoomstickItem item) {
                            best = Math.max(best, item.getLevel(stack));
                        }
                    }
                    return best;
                })
                .orElse(0);
    }
}

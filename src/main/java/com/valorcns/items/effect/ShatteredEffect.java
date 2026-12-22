package com.valorcns.items.effect;

import com.valorcns.items.item.LonginusSpearItem;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Shattered (Giap Vo), the effect of Shatter (Longinus's Spear): every level (1 to 4) takes 6% of the armor
 * of the target. The amount of the modifier is multiplied by (amplifier + 1) by the game, so level 4 = -24%.
 * It is applied without particles (see LonginusSpearEvents).
 */
public class ShatteredEffect extends MobEffect {
    public ShatteredEffect() {
        super(MobEffectCategory.HARMFUL, 0xB8B8C8);
        this.addAttributeModifier(Attributes.ARMOR, "7b2f4e19-3c68-4d05-9a71-e0d4c8a65b23",
                -LonginusSpearItem.SHATTER_PERCENT_PER_STACK / 100.0D, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }
}

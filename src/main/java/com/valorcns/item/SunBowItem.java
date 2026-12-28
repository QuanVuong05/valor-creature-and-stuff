package com.valorcns.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import com.valorcns.client.renderer.SunBowRenderer;
import java.util.function.Consumer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;


/**
 * Sun's Bow (ported from valor_weapons). Like Thunder Lord's Fist the attack range is 0 and the basic attack does not hit
 * in melee: every swing shoots a sun bolt (a basic attack: it can crit and triggers the relics), see SunBowCombat.
 * After 4 stacks the next attack fires the arrow burst instead (a special attack, not a skill).
 */
public class SunBowItem extends SwordItem {
    /**
     * Attack damage the weapon grants. Vanilla tooltips add the player's base 1.0 to the main-hand weapon modifier,
     * so 29 is shown as "30 Attack Damage".
     */
    private static final double WEAPON_ATTACK_DAMAGE = 19.0D;
    /** Wanted total attack speed. */
    public static final double TOTAL_ATTACK_SPEED = 1.5D;
    /** The player's base attack speed is 4.0, so the modifier is (wanted - 4.0) = -2.5. */
    private static final double WEAPON_ATTACK_SPEED = TOTAL_ATTACK_SPEED - 4.0D;

    public SunBowItem(Properties properties) {
        super(Tiers.NETHERITE, (int) (WEAPON_ATTACK_DAMAGE - Tiers.NETHERITE.getAttackDamageBonus()), (float) WEAPON_ATTACK_SPEED, properties);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) {
            return super.getDefaultAttributeModifiers(slot);
        }
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE,
                new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", WEAPON_ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED,
                new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", WEAPON_ATTACK_SPEED, AttributeModifier.Operation.ADDITION));
        return builder.build();
    }

    /** No melee damage: the swing only shoots (the click still counts for the attack cooldown). */
    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        player.resetAttackStrengthTicker();
        return true; // vanilla damage cancelled
    }

    /** The flat icon (inventory, ground, item frame) with its glow is drawn by SunBowRenderer. */
    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return SunBowRenderer.INSTANCE;
            }
        });
    }
}

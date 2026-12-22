package com.valorcns.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;

/**
 * Thunder Lord's Fist, the weapon of the Bolt Baron: the basic attack does not hit in melee, every swing shoots the
 * lightning projectile of the Bolt Baron (see FistCombat). Shown in both hands (OffhandFistLayer, FistOffhandFirstPerson).
 */
public class ThunderLordFistItem extends SwordItem {
    private static final double WEAPON_ATTACK_DAMAGE = 19.0D;
    private static final double WEAPON_ATTACK_SPEED = 1.3D - 4.0D;

    public ThunderLordFistItem(Properties properties) {
        super(Tiers.NETHERITE, (int) (WEAPON_ATTACK_DAMAGE - Tiers.NETHERITE.getAttackDamageBonus()), (float) WEAPON_ATTACK_SPEED, properties);
    }

    /** Unbreakable: no durability loss, no durability bar. */
    @Override
    public boolean canBeDepleted() {
        return false;
    }

    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, @javax.annotation.Nullable net.minecraft.world.level.Level level,
                                java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        tooltip.add(net.minecraft.network.chat.Component.translatable("tooltip.valor_cns.demons_cleave.more",
                net.minecraft.network.chat.Component.keybind("key.valor_cns.demons_cleave_upgrade")
                        .withStyle(net.minecraft.ChatFormatting.YELLOW)).withStyle(net.minecraft.ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    /** Damage of a bolt: attack damage + 25% valor_cns:magic_damage (the same formula as valor_weapons). */
    public static float projectileDamage(net.minecraft.world.entity.player.Player player) {
        return com.valorcns.util.FistUtil.boltDamage(player);
    }

    /** No melee damage: the swing only shoots (the click still counts for the attack cooldown). */
    @Override
    public boolean onLeftClickEntity(net.minecraft.world.item.ItemStack stack, net.minecraft.world.entity.player.Player player,
                                     net.minecraft.world.entity.Entity entity) {
        player.resetAttackStrengthTicker();
        return true;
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
}

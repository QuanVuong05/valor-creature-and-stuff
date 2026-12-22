package com.valorcns.util;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

/** Damage numbers and target rules of Thunder Lord's Fist (ported from valor_weapons). */
public final class FistUtil {
    /** Magic attack attribute, registered by the valor_cns mod. */
    public static final ResourceLocation MAGIC_DAMAGE_ID = new ResourceLocation("valor_cns", "magic_damage");

    /** Basic attack (the bolt): 100% attack damage + 25% magic damage. */
    public static final double PHYSICAL_SCALE = 1.0D;
    public static final double MAGIC_SCALE = 0.25D;

    /** Lightning Strike: each strike = 150% attack damage + 50% magic damage, heals 0.7 + 10% of the magic damage. */
    public static final double SKILL_PHYSICAL_SCALE = 1.5D;
    public static final double SKILL_MAGIC_SCALE = 0.5D;
    public static final double SKILL_HEAL_FRACTION = 0.10D;
    public static final double SKILL_HEAL_FLAT = 0.7D;
    /** The strikes deal this part of their damage to every target after the first one they hit. */
    public static final float SKILL_SPLASH_FACTOR = 0.66F;

    private FistUtil() {
    }

    /** Value of valor_cns:magic_damage, 0 when that mod / attribute is missing. */
    public static double getMagicDamage(LivingEntity entity) {
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(MAGIC_DAMAGE_ID);
        if (attribute == null) return 0.0D;
        AttributeInstance instance = entity.getAttribute(attribute);
        return instance == null ? 0.0D : instance.getValue();
    }

    public static float boltDamage(LivingEntity attacker) {
        return (float) (attacker.getAttributeValue(Attributes.ATTACK_DAMAGE) * PHYSICAL_SCALE
                + getMagicDamage(attacker) * MAGIC_SCALE);
    }

    public static float strikeDamage(LivingEntity attacker) {
        return (float) (attacker.getAttributeValue(Attributes.ATTACK_DAMAGE) * SKILL_PHYSICAL_SCALE
                + getMagicDamage(attacker) * SKILL_MAGIC_SCALE);
    }

    /** Health restored by one volley: 0.7 + 10% of the magic damage. */
    public static float strikeHeal(LivingEntity attacker) {
        return (float) (SKILL_HEAL_FLAT + getMagicDamage(attacker) * SKILL_HEAL_FRACTION);
    }

    /** Who the weapon's lightning may hurt. */
    public static boolean isValidTarget(@Nullable Entity owner, LivingEntity entity) {
        if (!entity.isAlive() || entity.isSpectator() || !entity.isAttackable() || entity == owner) return false;
        if (entity instanceof ArmorStand) return false;
        if (owner instanceof Player attacker && entity instanceof Player other && !attacker.canHarmPlayer(other)) return false;
        return !(owner != null && entity instanceof OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID()));
    }
}

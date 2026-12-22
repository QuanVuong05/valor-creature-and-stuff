package com.valorcns.util;

import com.valorcns.ValorCnsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Damage of Sun's Bow (ported from valor_weapons).
 * <ul>
 *   <li>The sun bolt is a basic attack: physical damage ({@code thrown}) dealt by an entity of the tag
 *       valor_cns:basic_projectiles, 100% of the attack damage. It can crit and triggers the relics.</li>
 *   <li>The hits of the arrow burst are physical damage that can crit but are NOT skills (no skill cast, no skill damage
 *       type). Only some of the hits trigger the relics: those use {@link #SUN_ARROW_TYPE} (tag valor_cns:projectile),
 *       the others {@link #SUN_ARROW_HIT_TYPE} (tag valor_cns:crit_only: crit, nothing else).</li>
 * </ul>
 */
public final class SunBowDamage {
    /** Bolt damage = this fraction of the attack damage stat. */
    public static final double SCALE = 1.0D;
    /** Blocks the bolts and the arrows fly before they disappear (and the length of the burst line). */
    public static final double RANGE = 12.0D;
    /** Blocks the arrows of the burst (special attack) fly, and the length of the line where they deal damage. */
    public static final double BURST_RANGE = 14.0D;
    /** Blocks per tick. */
    public static final double PROJECTILE_SPEED = 1.6D;

    /** A hit of the burst that triggers the relics (and can crit): valor_cns:sun_arrow. */
    public static final ResourceKey<DamageType> SUN_ARROW_TYPE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(ValorCnsMod.MODID, "sun_arrow"));
    /** A hit of the burst that can crit but triggers nothing: valor_cns:sun_arrow_hit. */
    public static final ResourceKey<DamageType> SUN_ARROW_HIT_TYPE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(ValorCnsMod.MODID, "sun_arrow_hit"));

    private SunBowDamage() {}

    public static float projectileDamage(LivingEntity attacker) {
        return (float) (attacker.getAttributeValue(Attributes.ATTACK_DAMAGE) * SCALE);
    }

    /** Damage source of one burst hit caused (and dealt directly) by the attacker; {@code triggersRelics} picks the type. */
    public static DamageSource burstSource(Level level, LivingEntity attacker, boolean triggersRelics) {
        return new DamageSource(
                level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(triggersRelics ? SUN_ARROW_TYPE : SUN_ARROW_HIT_TYPE),
                attacker, attacker);
    }
}

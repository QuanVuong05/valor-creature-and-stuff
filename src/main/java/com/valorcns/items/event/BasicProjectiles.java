package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;

/**
 * Which projectiles shot by a player count as his normal (basic) attack, so that critical hits and the effects of the
 * relics work with them: every arrow / trident (AbstractArrow), and any other projectile (or entity with an owner,
 * TraceableEntity) whose entity type is in the tag
 * valor_cns:basic_projectiles (data/valor_cns/tags/entity_types/basic_projectiles.json), for example the
 * projectiles of Sun's Bow.
 */
public final class BasicProjectiles {
    public static final TagKey<EntityType<?>> TAG =
            TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(ValorItems.MODID, "basic_projectiles"));

    /**
     * Same as {@link #TAG}, but these projectiles can never be a critical hit (they still trigger every other effect
     * of the relics). An entity type only needs to be in this tag, not in both.
     */
    public static final TagKey<EntityType<?>> NO_CRIT_TAG =
            TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(ValorItems.MODID, "no_crit_projectiles"));

    // ---- damage type tags (data/valor_cns/tags/damage_type/*.json): the damage types of other mods that count as ----
    /** a projectile attack (like an arrow): triggers the relics and can be a critical hit. */
    public static final TagKey<DamageType> PROJECTILE_DAMAGE = damageTag("projectile");
    /** a projectile attack that can never be a critical hit (it triggers everything else). */
    public static final TagKey<DamageType> PROJECTILE_NO_CRIT_DAMAGE = damageTag("projectile_no_crit");
    /** a melee attack (like a sword hit): triggers the relics and can be a critical hit. */
    public static final TagKey<DamageType> MELEE_DAMAGE = damageTag("melee");
    /** a melee attack that can never be a critical hit. */
    public static final TagKey<DamageType> MELEE_NO_CRIT_DAMAGE = damageTag("melee_no_crit");

    /**
     * Damage that can be a critical hit but is NOT a normal attack: it triggers none of the on hit effects of the relics
     * (e.g. the hits of the arrow burst of Sun's Bow that are not one of its 2 triggering hits).
     */
    public static final TagKey<DamageType> CRIT_ONLY_DAMAGE = damageTag("crit_only");

    private static TagKey<DamageType> damageTag(String name) {
        return TagKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(ValorItems.MODID, name));
    }

    /** > 0 while the mod itself deals extra damage (see BlitzBladeEvents.dealDamage): that damage triggers nothing. */
    private static int internalDepth = 0;

    /** True while the mod itself deals extra damage: that damage must trigger nothing. */
    public static boolean isInternal() {
        return internalDepth > 0;
    }

    public static void enterInternal() {
        internalDepth++;
    }

    public static void exitInternal() {
        internalDepth = Math.max(0, internalDepth - 1);
    }

    /** True if the hit can never be a critical hit (its projectile or its damage type is in a "no crit" tag). */
    public static boolean cannotCrit(DamageSource source) {
        Entity direct = source.getDirectEntity();
        return (direct != null && direct.getType().is(NO_CRIT_TAG))
                || source.is(PROJECTILE_NO_CRIT_DAMAGE) || source.is(MELEE_NO_CRIT_DAMAGE);
    }

    /** True if {@code source} is a melee attack of {@code player}: his own hits, or a damage type of the melee tags. */
    public static boolean isMelee(DamageSource source, Player player) {
        if (source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() == player) {
            return true;
        }
        return internalDepth == 0 && source.getEntity() == player
                && (source.is(MELEE_DAMAGE) || source.is(MELEE_NO_CRIT_DAMAGE));
    }

    /**
     * True if {@code source} is a projectile attack of {@code player}: an arrow / trident, a projectile (or entity
     * with an owner) in the entity tags, or a damage type of the projectile tags.
     */
    public static boolean isProjectile(DamageSource source, Player player) {
        if (isOwnedBasic(source.getDirectEntity(), player)) {
            return true;
        }
        return internalDepth == 0 && source.getEntity() == player
                && (source.is(PROJECTILE_DAMAGE) || source.is(PROJECTILE_NO_CRIT_DAMAGE));
    }

    /** True if {@code source} is damage of {@code player} of the crit_only tag: it can crit, it triggers nothing. */
    public static boolean isCritOnly(DamageSource source, Player player) {
        return internalDepth == 0 && source.getEntity() == player && source.is(CRIT_ONLY_DAMAGE);
    }

    /** Melee or projectile: a normal attack that triggers the relics. */
    public static boolean isBasic(DamageSource source, Player player) {
        return isMelee(source, player) || isProjectile(source, player);
    }

    /** True if {@code direct} is a projectile of {@code player} that counts as his normal attack. */
    public static boolean isOwnedBasic(Entity direct, Player player) {
        if (direct instanceof AbstractArrow arrow) {
            return arrow.getOwner() == player;
        }
        // any entity that knows its owner (projectiles, and custom entities that implement TraceableEntity)
        return direct instanceof net.minecraft.world.entity.TraceableEntity traceable && traceable.getOwner() == player
                && (direct.getType().is(TAG) || direct.getType().is(NO_CRIT_TAG));
    }

    private BasicProjectiles() {}
}

package com.valorcns.util;

import com.valorcns.entity.LightningProjectileEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Damage sources of a "basic attack" and an "empowered basic attack" of the weapons of this mod, so that the relics of
 * Valor Items (on hit effects, critical hits, lifesteal...) trigger from them.
 *
 * Valor Items counts a hit as a basic attack of a player when its direct entity is a projectile / TraceableEntity owned
 * by the player whose entity type is in the tag {@code valor_cns:basic_projectiles} (see
 * data/valor_cns/tags/entity_types/basic_projectiles.json). The damage stays magic damage (indirect magic).
 *
 * For a new weapon: use {@link #of(Entity, Entity)} with its own projectile entity (add the type to the tag and make
 * the entity a TraceableEntity), or {@link #instant(ServerLevel, LivingEntity, Vec3)} for an attack that has no
 * projectile (hit scan, chain lightning...). {@link #plain(ServerLevel, Entity)} is a hit that triggers nothing.
 */
public final class BasicAttack {
    private BasicAttack() {
    }

    /** Basic attack of {@code owner} dealt by {@code carrier}, a tagged entity that is owned by {@code owner}. */
    public static DamageSource of(Entity carrier, Entity owner) {
        return carrier.level().damageSources().indirectMagic(carrier, owner);
    }

    /**
     * Basic attack without a flying projectile (an instant bolt): a carrier entity of the tagged type is created (it is
     * never added to the world) at {@code pos}, only to tell Valor Items that this hit is a basic attack.
     */
    public static DamageSource instant(ServerLevel level, LivingEntity owner, Vec3 pos) {
        LightningProjectileEntity carrier = new LightningProjectileEntity(level, owner, pos, owner.getLookAngle(), 0.0F);
        return of(carrier, owner);
    }

    /** A hit of the weapon that is not a basic attack: no effect of the relics triggers. */
    public static DamageSource plain(ServerLevel level, Entity owner) {
        return SkillDamage.magic(owner);
    }
}

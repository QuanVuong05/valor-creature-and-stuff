package com.valorcns.items.registry;

import com.valorcns.items.ValorItems;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ValorItems.MODID);

    /** The bolt between two enemies. Spawned with count 0: the "speed" is the vector to the next enemy. */
    public static final RegistryObject<SimpleParticleType> CHAIN_LIGHTNING =
            PARTICLES.register("chain_lightning", () -> new SimpleParticleType(false));

    /** The sparks on the enemy that triggers Chain Lightning. Spawned with count 0: the "speed" x is its height. */
    public static final RegistryObject<SimpleParticleType> LIGHTNING_SPARK =
            PARTICLES.register("relic_lightning_spark", () -> new SimpleParticleType(false));

    /** Small flame of Mantle of Ra (6 frames). Spawned with count 0: the "speed" is the velocity. */
    public static final RegistryObject<SimpleParticleType> RA_FIRE =
            PARTICLES.register("ra_fire", () -> new SimpleParticleType(false));

    /** Big swirling flame of Mantle of Ra (6 frames). Spawned with count 0: the "speed" is the velocity. */
    public static final RegistryObject<SimpleParticleType> RA_FLAME =
            PARTICLES.register("ra_flame", () -> new SimpleParticleType(false));

    /** Explosion of the Boomstick (8 frames, camera facing). Spawned with count 1 at the center of the blast. */
    public static final RegistryObject<SimpleParticleType> BOOMSTICK_EXPLOSION =
            PARTICLES.register("boomstick_explosion", () -> new SimpleParticleType(false));

    /** Flat shockwave ring of the Boomstick (10 frames, lies on the ground). Spawned with count 0: the "speed" x is its radius. */
    public static final RegistryObject<SimpleParticleType> BOOMSTICK_SHOCKWAVE =
            PARTICLES.register("boomstick_shockwave", () -> new SimpleParticleType(false));

    /** Resurrection of the Blade of Eternity (12 frames, camera facing). Spawned with count 0: "speed" x = half width. */
    public static final RegistryObject<SimpleParticleType> RESURRECTION =
            PARTICLES.register("resurrection", () -> new SimpleParticleType(false));

    private ModParticles() {}
}

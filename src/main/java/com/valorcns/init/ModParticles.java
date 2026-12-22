package com.valorcns.init;

import com.valorcns.ValorCnsMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ValorCnsMod.MODID);

    public static final RegistryObject<SimpleParticleType> LIGHTNING_BOLT_PARTICLE =
            PARTICLE_TYPES.register("lightning_bolt", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> THUNDER_ORB_EXPLOSION_PARTICLE =
            PARTICLE_TYPES.register("thunder_orb_explosion", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> THUNDER_STRIKE_PARTICLE =
            PARTICLE_TYPES.register("thunder_strike", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> DEMON_SHOCKWAVE_PARTICLE =
            PARTICLE_TYPES.register("demon_shockwave", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> ULT_DEMONS_CLEAVE_PARTICLE =
            PARTICLE_TYPES.register("ult_demons_cleave", () -> new SimpleParticleType(true));

    /** The wind-up of the Demon Cleave (9 frames, demons_cleave_prep_0..8): replaces the old half disc on the ground. */
    public static final RegistryObject<SimpleParticleType> DEMONS_CLEAVE_PREP_PARTICLE =
            PARTICLE_TYPES.register("demons_cleave_prep", () -> new SimpleParticleType(true));

    /** Stars over the head of a stunned entity (8 frames, stunned_0..7), see StunnedParticle. */
    public static final RegistryObject<SimpleParticleType> STUNNED_PARTICLE =
            PARTICLE_TYPES.register("stunned", () -> new SimpleParticleType(false));

    /** Flash where a bolt, a dash or a strike of Thunder Lord's Fist hits (5 frames, lightning_hit_0..4). */
    public static final RegistryObject<SimpleParticleType> LIGHTNING_HIT_PARTICLE =
            PARTICLE_TYPES.register("lightning_hit", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> DEMONS_CLEAVE_PARTICLE =
            PARTICLE_TYPES.register("demons_cleave", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> DEMONSTATE_SLASH_PARTICLE =
            PARTICLE_TYPES.register("demonstate_slash", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> MALOCH_SLASH_PARTICLE =
            PARTICLE_TYPES.register("maloch_slash", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> MALOCH_ULTIMATE_AREA_PARTICLE =
            PARTICLE_TYPES.register("maloch_ultimate_area", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> DOMAIN_RIM_PARTICLE =
            PARTICLE_TYPES.register("domain_rim", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> DOMAIN_DUST_PARTICLE =
            PARTICLE_TYPES.register("domain_dust", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> DOMAIN_DUST_MEDIUM_PARTICLE =
            PARTICLE_TYPES.register("domain_dust_medium", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> DOMAIN_DUST_SMALL_PARTICLE =
            PARTICLE_TYPES.register("domain_dust_small", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> FLAME_HEAT_PARTICLE =
            PARTICLE_TYPES.register("flame_heat", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> DOMAIN_IMPACT_PARTICLE =
            PARTICLE_TYPES.register("domain_impact", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> DOMAIN_SHOCKWAVE_PARTICLE =
            PARTICLE_TYPES.register("domain_shockwave", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> THUNDER_SHOCKWAVE_PARTICLE =
            PARTICLE_TYPES.register("thunder_shockwave", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> DOMAIN_AURA_PARTICLE =
            PARTICLE_TYPES.register("domain_aura", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> ULTIMATE_WARNING_AREA_PARTICLE =
            PARTICLE_TYPES.register("ultimate_warning_area", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> ULTIMATE_WARNING_RING_PARTICLE =
            PARTICLE_TYPES.register("ultimate_warning_ring", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> EXPLOSION_RING_PARTICLE =
            PARTICLE_TYPES.register("explosion_ring", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> LIGHTNING_SPARK_PARTICLE =
            PARTICLE_TYPES.register("lightning_spark", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> DUST_PARTICLE =
            PARTICLE_TYPES.register("dust", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> DUST_MEDIUM_PARTICLE =
            PARTICLE_TYPES.register("dust_medium", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> DUST_SMALL_PARTICLE =
            PARTICLE_TYPES.register("dust_small", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> ELECTRIC_AURA_PARTICLE =
            PARTICLE_TYPES.register("electric_aura", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> THUNDER_LINE_CYAN_PARTICLE =
            PARTICLE_TYPES.register("thunder_line_cyan", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> THUNDER_LINE_BLUE_PARTICLE =
            PARTICLE_TYPES.register("thunder_line_blue", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> TORNADO_DUST_PARTICLE =
            PARTICLE_TYPES.register("tornado_dust", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> EYE_SPARK_PARTICLE =
            PARTICLE_TYPES.register("eye_spark", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> SOUL_TRAIL_PARTICLE =
            PARTICLE_TYPES.register("soul_trail", () -> new SimpleParticleType(true));

    /** Same trail, for the souls the player takes: the ring at the end is smaller. */
    public static final RegistryObject<SimpleParticleType> SOUL_TRAIL_PLAYER_PARTICLE =
            PARTICLE_TYPES.register("soul_trail_player", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> SOUL_ABSORB_RING_PARTICLE =
            PARTICLE_TYPES.register("soul_absorb_ring", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> SOUL_ORBIT_PARTICLE =
            PARTICLE_TYPES.register("soul_orbit", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> ULTIMATE_AREA_PARTICLE =
            PARTICLE_TYPES.register("ultimate_area", () -> new SimpleParticleType(true));
}

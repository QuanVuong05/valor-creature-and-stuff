package com.valorcns.init;

import com.valorcns.ValorCnsMod;
import com.valorcns.effect.AirborneEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ValorCnsMod.MODID);

    /** Airborne (Hat tung): knocked up in the air and unable to act, no levels. */
    public static final RegistryObject<MobEffect> AIRBORNE = EFFECTS.register("airborne", AirborneEffect::new);

    /** Stunned (Choang): cannot move, attack or use skills, but is not knocked up. */
    public static final RegistryObject<MobEffect> STUNNED = EFFECTS.register("stunned", com.valorcns.effect.StunnedEffect::new);

    /** Resurrecting (Blade of Eternity - Nirvana): locked like stunned (no move/attack/skills), but NOT stunned: no stun particles. */
    public static final RegistryObject<MobEffect> RESURRECTING = EFFECTS.register("resurrecting",
            com.valorcns.effect.ResurrectingEffect::new);

    /** Iron Body (Mien Khong): immune to knock up, stun, slowness, mining fatigue, levitation, blindness, darkness, nausea. */
    public static final RegistryObject<MobEffect> IRON_BODY = EFFECTS.register("iron_body",
            com.valorcns.effect.IronBodyEffect::new);

    private ModEffects() {
    }
}

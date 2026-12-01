package com.example.examplemod.init;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.effect.AirborneEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ExampleMod.MODID);

    /** Airborne (Hat tung): knocked up in the air and unable to act, no levels. */
    public static final RegistryObject<MobEffect> AIRBORNE = EFFECTS.register("airborne", AirborneEffect::new);

    private ModEffects() {
    }
}

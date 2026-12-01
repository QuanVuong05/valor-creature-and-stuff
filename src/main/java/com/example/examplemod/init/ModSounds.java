package com.example.examplemod.init;

import com.example.examplemod.ExampleMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Maloch's own sounds (assets/examplemod/sounds/*.ogg, declared in sounds.json). */
public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ExampleMod.MODID);

    /** Basic attack: the swing. */
    public static final RegistryObject<SoundEvent> MALOCH_SLASH = register("maloch_slash");
    /** Basic attack: it hits. */
    public static final RegistryObject<SoundEvent> MALOCH_SLASH_HIT = register("maloch_slash_hit");
    /** Demon cleave: the skill starts. */
    public static final RegistryObject<SoundEvent> MALOCH_DEMONS_CLEAVE = register("maloch_demons_cleave");
    /** Demon cleave: it hits at least one target. */
    public static final RegistryObject<SoundEvent> MALOCH_DEMONS_CLEAVE_HIT = register("maloch_demons_cleave_hit");
    /** Ultimate: the skill starts (7s). */
    public static final RegistryObject<SoundEvent> MALOCH_ULTIMATE = register("maloch_ultimate");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ExampleMod.MODID, name)));
    }
}

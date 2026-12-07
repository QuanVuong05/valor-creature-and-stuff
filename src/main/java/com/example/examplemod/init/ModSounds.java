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
    public static final RegistryObject<SoundEvent> MALOCH_SOULEATER = register("maloch_souleater");
    public static final RegistryObject<SoundEvent> MALOCH_SOULEATER_HIT = register("maloch_souleater_hit");

    /** Weapon screen: hovering a skill, selecting it, and the upgrade. */
    public static final RegistryObject<SoundEvent> WEAPONS_SKILL_HOVER = register("weapons_skill_hover");
    public static final RegistryObject<SoundEvent> WEAPONS_SKILL_SELECT = register("weapons_skill_select");
    /** Upgrade button pressed without enough levels. */
    public static final RegistryObject<SoundEvent> WEAPONS_SKILLS_CANT_UPGRADE = register("weapons_skills_cant_upgrade");
    /** Upgrade: one of two variations (weapons_skill_upgrade_1 / _2), picked at random by sounds.json. */
    public static final RegistryObject<SoundEvent> WEAPONS_SKILL_UPGRADE = register("weapons_skill_upgrade");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ExampleMod.MODID, name)));
    }
}

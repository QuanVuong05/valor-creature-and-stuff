package com.valorcns.items.registry;

import com.valorcns.items.ValorItems;
import com.valorcns.items.effect.BrokenWillEffect;
import com.valorcns.items.effect.ShatteredEffect;
import com.valorcns.items.effect.SoulPrisonEffect;
import com.valorcns.items.effect.TortureEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ValorItems.MODID);

    /** Soul Prison (Tróc Nã): the target recovers less health. */
    public static final RegistryObject<MobEffect> SOUL_PRISON =
            EFFECTS.register("soul_prison", SoulPrisonEffect::new);

    /** Shattered (Giap Vo): -6% armor per level, up to level 4 (Shatter of the Longinus's Spear). */
    public static final RegistryObject<MobEffect> SHATTERED =
            EFFECTS.register("shattered", ShatteredEffect::new);

    /** Torture (Thong Kho): every second 3% of the current health as magic damage (Berith's Agony). */
    public static final RegistryObject<MobEffect> TORTURE =
            EFFECTS.register("torture", TortureEffect::new);

    /** Broken Will (Nhut Chi): -30% attack speed, -15% movement speed, no levels (Shield of the Lost). */
    public static final RegistryObject<MobEffect> BROKEN_WILL =
            EFFECTS.register("broken_will", BrokenWillEffect::new);

    private ModEffects() {}
}

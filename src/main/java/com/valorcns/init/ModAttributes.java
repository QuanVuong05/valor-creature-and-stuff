package com.valorcns.init;

import com.valorcns.ValorCnsMod;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Attributes of this mod, so that other mods can read them (they are synced to the client like any attribute). */
public final class ModAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES, ValorCnsMod.MODID);

    /**
     * Stacks of Thunder Conductor (Thien Loi An) of the player, 0 to 6 (6 = the next normal skill is free). Id:
     * {@code valor_cns:thunder_conductor_stacks}. Read only: the mod sets it, changing it from outside has no effect.
     */
    public static final RegistryObject<Attribute> THUNDER_CONDUCTOR_STACKS = ATTRIBUTES.register("thunder_conductor_stacks",
            () -> new RangedAttribute("attribute.name.valor_cns.thunder_conductor_stacks", 0.0D, 0.0D, 6.0D).setSyncable(true));

    /**
     * Skill Cooldown Reduction (SCR, Giam Hoi Chieu). Id: {@code valor_cns:scr}. A fraction: 0.4 = 40%, the cooldown of
     * every skill of the weapons is base - base x scr: 48 s with 40% SCR = 28.8 s. 0 to 0.4 (max 40%).
     */
    public static final RegistryObject<Attribute> SCR = ATTRIBUTES.register("scr",
            () -> new RangedAttribute("attribute.name.valor_cns.scr", 0.0D, 0.0D, 0.4D).setSyncable(true));

    private ModAttributes() {
    }
}

package com.valorcns.items;

import com.mojang.logging.LogUtils;
import com.valorcns.items.config.ValorConfig;
import com.valorcns.items.network.ModNetwork;
import com.valorcns.items.registry.ModAttributes;
import com.valorcns.items.registry.ModCreativeTabs;
import com.valorcns.items.registry.ModEffects;
import com.valorcns.items.registry.ModItems;
import com.valorcns.items.registry.ModParticles;
import com.valorcns.items.registry.ModSounds;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;

/**
 * The relics (items), the attributes and the mechanics of the old mod Valor Items, now part of Valor's Creature & Stuff.
 * Not a mod of its own any more: {@link com.valorcns.ValorCnsMod} calls {@link #init(IEventBus)}.
 */
public final class ValorItems {
    /** Same id as the mod: all the registry names of the relics are valor_cns:*. */
    public static final String MODID = "valor_cns";
    public static final Logger LOGGER = LogUtils.getLogger();

    private ValorItems() {
    }

    public static void init(IEventBus modBus) {
        ModItems.ITEMS.register(modBus);
        com.valorcns.items.registry.ModEntities.ENTITIES.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        ModAttributes.ATTRIBUTES.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ValorConfig.COMMON_SPEC, "valor_cns-relics-common.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ValorConfig.CLIENT_SPEC, "valor_cns-relics-client.toml");
        modBus.addListener(ValorItems::commonSetup);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }
}

package com.valorcns.client;

import com.valorcns.ValorCnsMod;
import com.valorcns.client.renderer.NexusCrystalRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Loads the two models the Nexus Crystal is drawn with (they are not used by any item model). */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class NexusCrystalModels {
    @SubscribeEvent
    public static void onRegisterAdditional(ModelEvent.RegisterAdditional event) {
        event.register(NexusCrystalRenderer.BODY_MODEL);
        event.register(NexusCrystalRenderer.GLOW_MODEL);
    }
}

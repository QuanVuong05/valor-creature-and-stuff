package com.valorcns.client;

import com.valorcns.ValorCnsMod;
import com.valorcns.client.renderer.DemonsCleaveRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Loads the two models the held Demon's Cleave is drawn with (they are not used by any item model). */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class DemonsCleaveModels {
    @SubscribeEvent
    public static void onRegisterAdditional(ModelEvent.RegisterAdditional event) {
        event.register(DemonsCleaveRenderer.BODY_MODEL);
        event.register(DemonsCleaveRenderer.GLOW_MODEL);
        event.register(DemonsCleaveRenderer.FLAT_BODY_MODEL);
        event.register(DemonsCleaveRenderer.FLAT_GLOW_MODEL);
    }
}

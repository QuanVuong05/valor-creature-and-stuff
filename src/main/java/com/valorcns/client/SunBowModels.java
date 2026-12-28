package com.valorcns.client;

import com.valorcns.ValorCnsMod;
import com.valorcns.client.renderer.SunBowRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Loads the two models the flat icon of the Sun's Bow is drawn with (they are not used by any item model). */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class SunBowModels {
    @SubscribeEvent
    public static void onRegisterAdditional(ModelEvent.RegisterAdditional event) {
        event.register(SunBowRenderer.BODY_MODEL);
        event.register(SunBowRenderer.GLOW_MODEL);
    }
}

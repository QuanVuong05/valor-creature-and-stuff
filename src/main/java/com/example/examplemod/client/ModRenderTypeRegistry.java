package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterNamedRenderTypesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Named render types usable from model JSON ("render_type": "examplemod:unlit_glow").
 * unlit_glow = the glow layer of the Demon's Cleave item: no lighting and no shading at all, like the glow of the
 * entities (see ModRenderTypes.unlitDecalCull), drawn from the block/item atlas.
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModRenderTypeRegistry {
    @SubscribeEvent
    public static void onRegisterNamedRenderTypes(RegisterNamedRenderTypesEvent event) {
        event.register("unlit_glow", RenderType.translucent(), ModRenderTypes.unlitDecalCull(TextureAtlas.LOCATION_BLOCKS));
    }
}

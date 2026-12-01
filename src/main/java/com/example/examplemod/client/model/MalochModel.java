package com.example.examplemod.client.model;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.MalochEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class MalochModel extends GeoModel<MalochEntity> {
    @Override
    public ResourceLocation getModelResource(MalochEntity animatable) {
        return new ResourceLocation(ExampleMod.MODID, "geo/maloch.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(MalochEntity animatable) {
        return new ResourceLocation(ExampleMod.MODID, "textures/entity/maloch.png");
    }

    @Override
    public ResourceLocation getAnimationResource(MalochEntity animatable) {
        return new ResourceLocation(ExampleMod.MODID, "animations/maloch.animation.json");
    }

    /**
     * Back faces are culled. A flat plane cube is two coincident quads facing opposite ways, each with its own UV
     * (front and back of the plane). GeckoLib's default render type does not cull, so both quads were drawn at the
     * very same depth and fought for every pixel: noise that gets worse the closer you are.
     */
    @Override
    public RenderType getRenderType(MalochEntity animatable, ResourceLocation texture) {
        return RenderType.entityCutout(texture);
    }
}

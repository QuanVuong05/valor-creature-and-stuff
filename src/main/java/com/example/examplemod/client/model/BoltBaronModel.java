package com.example.examplemod.client.model;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.BoltBaronEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BoltBaronModel extends GeoModel<BoltBaronEntity> {
    @Override
    public ResourceLocation getModelResource(BoltBaronEntity animatable) {
        if (animatable.isAwakened()) {
            return new ResourceLocation(ExampleMod.MODID, "geo/bolt_baron_awaken.geo.json");
        }
        return new ResourceLocation(ExampleMod.MODID, "geo/bolt_baron.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(BoltBaronEntity animatable) {
        if (animatable.isAwakened()) {
            return new ResourceLocation(ExampleMod.MODID, "textures/entity/bolt_baron_awaken.png");
        }
        return new ResourceLocation(ExampleMod.MODID, "textures/entity/bolt_baron.png");
    }

    @Override
    public ResourceLocation getAnimationResource(BoltBaronEntity animatable) {
        if (animatable.isAwakened()) {
            return new ResourceLocation(ExampleMod.MODID, "animations/bolt_baron_awaken.animation.json");
        }
        return new ResourceLocation(ExampleMod.MODID, "animations/bolt_baron.animation.json");
    }

    /**
     * Back faces are culled. A flat plane cube is two coincident quads facing opposite ways, each with its own UV
     * (front and back of the plane). GeckoLib's default render type does not cull, so both quads were drawn at the
     * very same depth and fought for every pixel: noise that gets worse the closer you are.
     */
    @Override
    public RenderType getRenderType(BoltBaronEntity animatable, ResourceLocation texture) {
        return RenderType.entityCutout(texture);
    }
}

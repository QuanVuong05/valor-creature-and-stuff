package com.example.examplemod.client.model;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.ModRenderTypes;
import com.example.examplemod.entity.BoltBaronAfterimageEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/** Same geo + animation files as the boss; the texture is the white silhouette of the boss's texture. */
public class BoltBaronAfterimageModel extends GeoModel<BoltBaronAfterimageEntity> {
    @Override
    public ResourceLocation getModelResource(BoltBaronAfterimageEntity animatable) {
        if (animatable.isAwakened()) {
            return new ResourceLocation(ExampleMod.MODID, "geo/bolt_baron_awaken.geo.json");
        }
        return new ResourceLocation(ExampleMod.MODID, "geo/bolt_baron.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(BoltBaronAfterimageEntity animatable) {
        if (animatable.isAwakened()) {
            return new ResourceLocation(ExampleMod.MODID, "textures/entity/bolt_baron_awaken_ghost.png");
        }
        return new ResourceLocation(ExampleMod.MODID, "textures/entity/bolt_baron_ghost.png");
    }

    @Override
    public ResourceLocation getAnimationResource(BoltBaronAfterimageEntity animatable) {
        if (animatable.isAwakened()) {
            return new ResourceLocation(ExampleMod.MODID, "animations/bolt_baron_awaken.animation.json");
        }
        return new ResourceLocation(ExampleMod.MODID, "animations/bolt_baron.animation.json");
    }

    @Override
    public RenderType getRenderType(BoltBaronAfterimageEntity animatable, ResourceLocation texture) {
        // First pass of the two-pass ghost: depth only (nothing is drawn yet), see ModRenderTypes.ghostDepth
        return ModRenderTypes.ghostDepth(texture);
    }
}

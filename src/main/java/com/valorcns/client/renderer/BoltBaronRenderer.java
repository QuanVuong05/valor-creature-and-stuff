package com.valorcns.client.renderer;

import com.valorcns.client.model.BoltBaronModel;
import com.valorcns.entity.BoltBaronEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BoltBaronRenderer extends GeoEntityRenderer<BoltBaronEntity> {
    public BoltBaronRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new BoltBaronModel());
        this.shadowRadius = 0.7F;
        // Unlit glow texture of the normal form (bolt_baron_glow.png)
        this.addRenderLayer(new BoltBaronGlowLayer(this));
    }
}

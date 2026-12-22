package com.valorcns.client.particle;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;

/**
 * Render type of the planes lying on the ground (areas, rings, slashes, shockwaves). Same as the vanilla translucent
 * particle sheet, with two differences that stop the noise / flickering of planes that sit on top of each other:
 * - no depth writing: the particles are sorted by their distance to the camera, so when the player walks closer the
 *   order of two layers flips, and a layer that is drawn after the one above it was cut away by the depth test;
 * - a small polygon offset towards the camera, so the planes also win against the floor and the layers they cover.
 */
public final class FlatParticleRenderType {
    public static final ParticleRenderType FLAT_TRANSLUCENT = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder builder, TextureManager textureManager) {
            RenderSystem.depthMask(false);
            RenderSystem.setShader(GameRenderer::getParticleShader);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enablePolygonOffset();
            RenderSystem.polygonOffset(-1.0F, -10.0F);
            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator tesselator) {
            tesselator.end();
            RenderSystem.polygonOffset(0.0F, 0.0F);
            RenderSystem.disablePolygonOffset();
            RenderSystem.depthMask(true);
        }

        @Override
        public String toString() {
            return "EXAMPLEMOD_FLAT_TRANSLUCENT";
        }
    };

    private FlatParticleRenderType() {
    }
}

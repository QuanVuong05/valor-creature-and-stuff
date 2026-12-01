package com.example.examplemod.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Warning of the size of Maloch's ultimate: the ultimate_area disc (flat on the ground, fixed where the boss will land)
 * grows from nothing to the full range of the ultimate over its lifetime, then disappears.
 * Tinted #ff1100 at 50% opacity (multiplied with the alpha of the texture), always full bright.
 * Spawn call (count = 0): xSpeed = radius in blocks (final size), ySpeed = lifetime in ticks.
 */
public class UltimateWarningAreaParticle extends TextureSheetParticle {
    private static final double GROUND_OFFSET = 0.08D; // avoids z-fighting with the floor
    private static final float OPACITY = 0.5F;
    // #ff1100
    private static final float R = 1.0F;
    private static final float G = 0x11 / 255.0F;
    private static final float B = 0.0F;

    private final float maxRadius;

    protected UltimateWarningAreaParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                                          float radius, int lifetime) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.maxRadius = radius;
        this.lifetime = Math.max(1, lifetime);
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.xd = 0.0D;
        this.yd = 0.0D;
        this.zd = 0.0D;
        this.rCol = R;
        this.gCol = G;
        this.bCol = B;
        this.alpha = OPACITY;
        this.pickSprite(sprites);
        // Big bounding box (final size) so the disc is not frustum-culled when only a part of it is on screen
        this.setBoundingBox(new AABB(x - radius, y - 0.5D, z - radius, x + radius, y + 1.0D, z + radius));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public int getLightColor(float partialTick) {
        return 15728880; // full bright
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        // Grows steadily until it reaches the full range, at the very end of the lifetime
        float progress = Mth.clamp((this.age + partialTicks) / (float) this.lifetime, 0.0F, 1.0F);
        double l = this.maxRadius * progress;
        if (l < 0.01D) return;

        Vec3 cam = camera.getPosition();
        double cx = this.x - cam.x();
        double cy = this.y - cam.y() + GROUND_OFFSET;
        double cz = this.z - cam.z();

        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = 15728880;

        // Drawn on both sides so it is never back-face culled
        this.vertex(buffer, cx - l, cy, cz - l, u0, v0, light);
        this.vertex(buffer, cx - l, cy, cz + l, u0, v1, light);
        this.vertex(buffer, cx + l, cy, cz + l, u1, v1, light);
        this.vertex(buffer, cx + l, cy, cz - l, u1, v0, light);

        this.vertex(buffer, cx + l, cy, cz - l, u1, v0, light);
        this.vertex(buffer, cx + l, cy, cz + l, u1, v1, light);
        this.vertex(buffer, cx - l, cy, cz + l, u0, v1, light);
        this.vertex(buffer, cx - l, cy, cz - l, u0, v0, light);
    }

    private void vertex(VertexConsumer buffer, double x, double y, double z, float u, float v, int light) {
        buffer.vertex(x, y, z).uv(u, v).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(light).endVertex();
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new UltimateWarningAreaParticle(level, x, y, z, this.sprites, (float) xSpeed, (int) Math.round(ySpeed));
        }
    }
}

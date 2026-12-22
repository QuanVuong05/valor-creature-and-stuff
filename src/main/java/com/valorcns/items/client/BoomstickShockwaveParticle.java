package com.valorcns.items.client;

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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Shockwave of the Boomstick: the same 10 frames of ring as the soul absorption of the Souleater
 * (explosion_ring), but it lies FLAT on the ground (horizontal quad) instead of facing the camera. Its colour changes
 * over its life: #d43cc7 -> #7b289f -> #6a34c1. Always full bright. The radius (blocks) is carried by xSpeed
 * (spawn it with count 0).
 */
@OnlyIn(Dist.CLIENT)
public class BoomstickShockwaveParticle extends TextureSheetParticle {
    private static final int LIFETIME_TICKS = 8; // 0.4s
    private static final int FRAMES = 10;
    private static final float DEFAULT_RADIUS = 3.5F;
    private static final int[] COLORS = {0xD43CC7, 0x7B289F, 0x6A34C1};
    // how long each colour lasts (relative)
    private static final float[] WEIGHTS = {1.0F, 1.0F, 1.0F};

    private final SpriteSet sprites;
    private final float radius;

    protected BoomstickShockwaveParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites, float radius) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.sprites = sprites;
        this.radius = radius;
        this.lifetime = LIFETIME_TICKS;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.xd = 0.0D;
        this.yd = 0.0D;
        this.zd = 0.0D;
        this.alpha = 1.0F;
        this.sprite = sprites.get(0, FRAMES - 1);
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

    /** Every colour is at its purest in the middle of its share of the life, between two the colour blends. */
    private static float[] color(float p) {
        float total = 0.0F;
        for (float w : WEIGHTS) total += w;
        float start = 0.0F;
        float prevMid = 0.0F;
        int prev = 0;
        for (int i = 0; i < COLORS.length; i++) {
            float mid = (start + WEIGHTS[i] / 2.0F) / total;
            if (p <= mid || i == COLORS.length - 1) {
                if (i == 0 || p >= mid) return rgb(COLORS[i], COLORS[i], 0.0F);
                return rgb(COLORS[prev], COLORS[i], (p - prevMid) / (mid - prevMid));
            }
            prev = i;
            prevMid = mid;
            start += WEIGHTS[i];
        }
        return rgb(COLORS[COLORS.length - 1], COLORS[COLORS.length - 1], 0.0F);
    }

    private static float[] rgb(int a, int b, float k) {
        return new float[] {
                Mth.lerp(k, (a >> 16 & 255) / 255.0F, (b >> 16 & 255) / 255.0F),
                Mth.lerp(k, (a >> 8 & 255) / 255.0F, (b >> 8 & 255) / 255.0F),
                Mth.lerp(k, (a & 255) / 255.0F, (b & 255) / 255.0F)};
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTick) {
        float progress = Mth.clamp((this.age + partialTick) / (float) this.lifetime, 0.0F, 0.999F);
        this.sprite = this.sprites.get((int) (progress * FRAMES), FRAMES - 1);
        float[] c = color(progress);

        Vec3 cam = camera.getPosition();
        float px = (float) (Mth.lerp(partialTick, this.xo, this.x) - cam.x);
        float py = (float) (Mth.lerp(partialTick, this.yo, this.y) - cam.y);
        float pz = (float) (Mth.lerp(partialTick, this.zo, this.z) - cam.z);
        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        float r = this.radius;

        // Flat quad in the XZ plane. It is drawn twice (up and down) so it shows from above and from below.
        float[] xs = {-r, -r, r, r};
        float[] zs = {r, -r, -r, r};
        float[] us = {u1, u1, u0, u0};
        float[] vs = {v1, v0, v0, v1};
        for (int k = 0; k < 4; k++) {
            consumer.vertex(px + xs[k], py, pz + zs[k]).uv(us[k], vs[k]).color(c[0], c[1], c[2], this.alpha)
                    .uv2(15728880).endVertex();
        }
        for (int k = 3; k >= 0; k--) {
            consumer.vertex(px + xs[k], py, pz + zs[k]).uv(us[k], vs[k]).color(c[0], c[1], c[2], this.alpha)
                    .uv2(15728880).endVertex();
        }
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            float radius = xSpeed > 0.0D ? (float) xSpeed : DEFAULT_RADIUS;
            return new BoomstickShockwaveParticle(level, x, y, z, this.sprites, radius);
        }
    }
}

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
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Shockwave ring at the mouth of Maloch when a soul is absorbed. Same 10 frames as the ring of the Bolt Baron
 * (explosion_ring), but it always faces the camera (the mouth is in the air) and its colour changes over its life:
 * #ffa734 -> #ff6a20 -> #ff0000 -> #ba0000 -> #8b0000. Always full bright. The radius (blocks) is carried by xSpeed.
 */
public class SoulAbsorbRingParticle extends TextureSheetParticle {
    private static final int LIFETIME_TICKS = 6; // 0.3s
    private static final int FRAMES = 10;
    private static final float DEFAULT_RADIUS = 1.3F;
    private static final int[] COLORS = {0xFFA734, 0xFF6A20, 0xFF0000, 0xBA0000, 0x8B0000};
    // how long each colour lasts (relative): the first two last twice as long as the others
    private static final float[] WEIGHTS = {2.0F, 2.0F, 1.0F, 1.0F, 1.0F};

    private final SpriteSet sprites;
    private final float radius;

    protected SoulAbsorbRingParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites, float radius) {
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

    private static float[] color(float p) {
        // every colour is at its purest in the middle of its share of the life, between two the colour blends
        float total = 0.0F;
        for (float w : WEIGHTS) total += w;
        float start = 0.0F;
        float prevMid = 0.0F;
        int prev = 0;
        for (int i = 0; i < COLORS.length; i++) {
            float mid = (start + WEIGHTS[i] / 2.0F) / total;
            if (p <= mid || i == COLORS.length - 1) {
                if (i == 0 || p <= 0.0F && i == 0) return rgb(COLORS[0], COLORS[0], 0.0F);
                if (p >= mid) return rgb(COLORS[i], COLORS[i], 0.0F);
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
        Quaternionf rot = camera.rotation();
        float px = (float) (Mth.lerp(partialTick, this.xo, this.x) - cam.x);
        float py = (float) (Mth.lerp(partialTick, this.yo, this.y) - cam.y);
        float pz = (float) (Mth.lerp(partialTick, this.zo, this.z) - cam.z);
        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        Vector3f[] quad = {
                new Vector3f(-1.0F, -1.0F, 0.0F), new Vector3f(-1.0F, 1.0F, 0.0F),
                new Vector3f(1.0F, 1.0F, 0.0F), new Vector3f(1.0F, -1.0F, 0.0F)};
        float[] us = {u1, u1, u0, u0};
        float[] vs = {v1, v0, v0, v1};
        for (int k = 0; k < 4; k++) {
            Vector3f vert = quad[k];
            vert.rotate(rot);
            vert.mul(this.radius);
            vert.add(px, py, pz);
            consumer.vertex(vert.x(), vert.y(), vert.z()).uv(us[k], vs[k]).color(c[0], c[1], c[2], this.alpha)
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
            return new SoulAbsorbRingParticle(level, x, y, z, this.sprites, radius);
        }
    }
}

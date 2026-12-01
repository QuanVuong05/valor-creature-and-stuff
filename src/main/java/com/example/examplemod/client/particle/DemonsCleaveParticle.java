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
 * Half-circle slash lying flat at the height it is spawned at (the boss's slash height), in front of the boss. The 6 frames of demons_cleave (128x128 each) play
 * over 6 ticks (0.3s), full bright, original colours. The top of the texture points to where the boss faces.
 * The half-size of the frame in blocks is carried by xSpeed, the boss's yaw in degrees by ySpeed.
 */
public class DemonsCleaveParticle extends TextureSheetParticle {
    private static final int LIFETIME_TICKS = 6; // 0.3s
    private static final int FRAMES = 6;
    public static final float DEFAULT_HALF_SIZE = 13.0F;

    private final SpriteSet sprites;
    private final float halfSize;
    // facing direction f and right-hand direction r of the boss on the ground (x, z)
    private final double fx;
    private final double fz;
    private final double rx;
    private final double rz;

    protected DemonsCleaveParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                                   float halfSize, float yawDegrees) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.sprites = sprites;
        this.halfSize = halfSize;
        float yaw = yawDegrees * Mth.DEG_TO_RAD;
        this.fx = -Mth.sin(yaw);
        this.fz = Mth.cos(yaw);
        this.rx = -Mth.cos(yaw);
        this.rz = -Mth.sin(yaw);
        this.lifetime = LIFETIME_TICKS;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.xd = 0.0D;
        this.yd = 0.0D;
        this.zd = 0.0D;
        this.alpha = 1.0F;
        this.sprite = sprites.get(0, FRAMES - 1);
        // Big bounding box so the slash is not frustum-culled when only a part of it is on screen
        this.setBoundingBox(new AABB(x - halfSize, y - 0.5D, z - halfSize, x + halfSize, y + 1.0D, z + halfSize));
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
        float progress = Mth.clamp((this.age + partialTicks) / (float) this.lifetime, 0.0F, 0.999F);
        this.sprite = this.sprites.get((int) (progress * FRAMES), FRAMES - 1);

        Vec3 cam = camera.getPosition();
        double cx = Mth.lerp(partialTicks, this.xo, this.x) - cam.x();
        double cy = Mth.lerp(partialTicks, this.yo, this.y) - cam.y();
        double cz = Mth.lerp(partialTicks, this.zo, this.z) - cam.z();
        double l = this.halfSize;

        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = this.getLightColor(partialTicks);

        // corners: top = in front of the boss, right = the boss's right-hand side
        double tlx = cx - this.rx * l + this.fx * l, tlz = cz - this.rz * l + this.fz * l;
        double blx = cx - this.rx * l - this.fx * l, blz = cz - this.rz * l - this.fz * l;
        double brx = cx + this.rx * l - this.fx * l, brz = cz + this.rz * l - this.fz * l;
        double trx = cx + this.rx * l + this.fx * l, trz = cz + this.rz * l + this.fz * l;

        // Flat quad, drawn on both sides so it is never back-face culled
        this.vertex(buffer, tlx, cy, tlz, u0, v0, light);
        this.vertex(buffer, blx, cy, blz, u0, v1, light);
        this.vertex(buffer, brx, cy, brz, u1, v1, light);
        this.vertex(buffer, trx, cy, trz, u1, v0, light);

        this.vertex(buffer, trx, cy, trz, u1, v0, light);
        this.vertex(buffer, brx, cy, brz, u1, v1, light);
        this.vertex(buffer, blx, cy, blz, u0, v1, light);
        this.vertex(buffer, tlx, cy, tlz, u0, v0, light);
    }

    private void vertex(VertexConsumer buffer, double x, double y, double z, float u, float v, int light) {
        buffer.vertex(x, y, z).uv(u, v).color(1.0F, 1.0F, 1.0F, this.alpha).uv2(light).endVertex();
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            float halfSize = xSpeed > 0.0D ? (float) xSpeed : DEFAULT_HALF_SIZE;
            return new DemonsCleaveParticle(level, x, y, z, this.sprites, halfSize, (float) ySpeed);
        }
    }
}

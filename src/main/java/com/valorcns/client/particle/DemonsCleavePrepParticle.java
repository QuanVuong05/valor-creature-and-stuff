package com.valorcns.client.particle;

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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Wind-up of the Demon Cleave (player and Maloch): the 9 frames of demons_cleave_prep (128x128, the half circle in the top
 * half) play over the time before the slash, flat at the height of the slash, following the caster (position and
 * facing). Full bright, original colours. Spawn call (count = 0): xSpeed = entity id, ySpeed = lifetime in ticks,
 * zSpeed = half-size of the frame in blocks; the height is the spawn height.
 */
public class DemonsCleavePrepParticle extends TextureSheetParticle {
    private static final int FRAMES = 9;

    private final SpriteSet sprites;
    private final Entity follow;
    private final double heightOffset;
    private final float halfSize;

    protected DemonsCleavePrepParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                                       int entityId, int lifetime, float halfSize) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.sprites = sprites;
        this.follow = level.getEntity(entityId);
        this.heightOffset = this.follow != null ? y - this.follow.getY() : 0.0D;
        this.halfSize = halfSize;
        this.lifetime = Math.max(1, lifetime);
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.xd = 0.0D;
        this.yd = 0.0D;
        this.zd = 0.0D;
        this.alpha = 1.0F;
        this.sprite = sprites.get(0, FRAMES - 1);
        this.updateBox();
    }

    private void updateBox() {
        double l = this.halfSize;
        this.setBoundingBox(new AABB(this.x - l, this.y - 0.5D, this.z - l, this.x + l, this.y + 1.0D, this.z + l));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return FlatParticleRenderType.FLAT_TRANSLUCENT;
    }

    @Override
    public int getLightColor(float partialTick) {
        return 15728880;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime || this.follow == null || !this.follow.isAlive()) {
            this.remove();
            return;
        }
        this.x = this.follow.getX();
        this.y = this.follow.getY() + this.heightOffset;
        this.z = this.follow.getZ();
        this.updateBox();
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        float progress = Mth.clamp((this.age + partialTicks) / (float) this.lifetime, 0.0F, 0.999F);
        this.sprite = this.sprites.get((int) (progress * FRAMES), FRAMES - 1);

        float yaw = Mth.rotLerp(partialTicks, this.follow.yRotO, this.follow.getYRot()) * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(yaw);
        double fz = Mth.cos(yaw);
        double rx = -Mth.cos(yaw);
        double rz = -Mth.sin(yaw);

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

        double tlx = cx - rx * l + fx * l, tlz = cz - rz * l + fz * l;
        double blx = cx - rx * l - fx * l, blz = cz - rz * l - fz * l;
        double brx = cx + rx * l - fx * l, brz = cz + rz * l - fz * l;
        double trx = cx + rx * l + fx * l, trz = cz + rz * l + fz * l;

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
            return new DemonsCleavePrepParticle(level, x, y, z, this.sprites, (int) Math.round(xSpeed),
                    (int) Math.round(ySpeed), (float) zSpeed);
        }
    }
}

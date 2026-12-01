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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Disc lying on the ground that shows the damage area of the ultimate (radius = ultimate range, 20 blocks). It follows
 * the boss (the range is measured from the boss) and lasts until the finale.
 * Tinted #395688 at 75% opacity (multiplied with the alpha of the texture), always full bright. Fades in over 0.2s.
 * Spawn call (count = 0): xSpeed = entity id of the boss, ySpeed = lifetime in ticks.
 */
public class UltimateAreaParticle extends TextureSheetParticle {
    public static final float RADIUS = 20.0F; // blocks = ultimate range
    private static final double GROUND_OFFSET = 0.06D; // avoids z-fighting with the floor
    private static final float OPACITY = 0.75F;
    private static final float FADE_IN_TICKS = 4.0F; // 0.2s
    // #395688
    private static final float R = 0x39 / 255.0F;
    private static final float G = 0x56 / 255.0F;
    private static final float B = 0x88 / 255.0F;

    private final Entity follow; // null = stays where it spawned

    protected UltimateAreaParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                                   int entityId, int lifetime) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.follow = entityId > 0 ? level.getEntity(entityId) : null;
        this.lifetime = Math.max(1, lifetime);
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.xd = 0.0D;
        this.yd = 0.0D;
        this.zd = 0.0D;
        this.rCol = R;
        this.gCol = G;
        this.bCol = B;
        this.alpha = 0.0F; // fades in, see render()
        this.pickSprite(sprites);
        this.updateBox();
    }

    private void updateBox() {
        double r = RADIUS;
        // Big bounding box so the disc is not frustum-culled when only a part of it is on screen
        this.setBoundingBox(new AABB(this.x - r, this.y - 0.5D, this.z - r, this.x + r, this.y + 1.0D, this.z + r));
    }

    /**
     * Height of the ground under the boss. The disc must lie on the floor, not at the boss's feet: during the ultimate the
     * boss is noclip, floats and flies towards its target (towards the centre of the target's body, which is lower than the
     * boss's centre), so its feet drift up or sink below the floor and the disc would end up inside the terrain.
     */
    private double groundY(Entity boss) {
        Vec3 from = new Vec3(boss.getX(), boss.getY() + 1.5D, boss.getZ());
        Vec3 to = new Vec3(boss.getX(), boss.getY() - 16.0D, boss.getZ());
        BlockHitResult hit = this.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, boss));
        return hit.getType() == HitResult.Type.MISS ? this.y : hit.getLocation().y;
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
        if (this.age++ >= this.lifetime || (this.follow != null && !this.follow.isAlive())) {
            this.remove();
            return;
        }
        if (this.follow != null) {
            this.x = this.follow.getX();
            this.z = this.follow.getZ();
            this.y = this.groundY(this.follow);
            this.updateBox();
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        // Fades in smoothly (0 -> 75%) over the first 0.2s
        this.alpha = OPACITY * Mth.clamp((this.age + partialTicks) / FADE_IN_TICKS, 0.0F, 1.0F);

        Vec3 cam = camera.getPosition();
        double px = Mth.lerp(partialTicks, this.xo, this.x) - cam.x();
        double py = Mth.lerp(partialTicks, this.yo, this.y) - cam.y() + GROUND_OFFSET;
        double pz = Mth.lerp(partialTicks, this.zo, this.z) - cam.z();
        double r = RADIUS;

        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = this.getLightColor(partialTicks);

        // Flat horizontal quad, drawn on both sides so it is never back-face culled
        this.vertex(buffer, px - r, py, pz - r, u0, v0, light);
        this.vertex(buffer, px - r, py, pz + r, u0, v1, light);
        this.vertex(buffer, px + r, py, pz + r, u1, v1, light);
        this.vertex(buffer, px + r, py, pz - r, u1, v0, light);

        this.vertex(buffer, px + r, py, pz - r, u1, v0, light);
        this.vertex(buffer, px + r, py, pz + r, u1, v1, light);
        this.vertex(buffer, px - r, py, pz + r, u0, v1, light);
        this.vertex(buffer, px - r, py, pz - r, u0, v0, light);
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
            return new UltimateAreaParticle(level, x, y, z, this.sprites, (int) Math.round(xSpeed), (int) Math.round(ySpeed));
        }
    }
}

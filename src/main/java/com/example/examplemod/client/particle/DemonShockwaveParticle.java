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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Half disc (the front half only) lying flat on the ground under Maloch's sweep. It uses the same texture as the
 * Bolt Baron's ultimate area (ultimate_area.png, the disc's edge touches the frame's border), tinted #910000 at 50%
 * opacity (multiplied with the alpha of the texture), always full bright. It appears as soon as the skill starts,
 * fades in, follows the boss (position and facing) and fades out at the end.
 * Spawn call (count = 0): xSpeed = entity id of the boss, ySpeed = lifetime in ticks, zSpeed = radius in blocks.
 * With xSpeed = 0 there is no boss to follow: it is a full disc that stays where it was spawned (the ultimate domain).
 * The top of the texture points to where the boss faces.
 */
public class DemonShockwaveParticle extends TextureSheetParticle {
    public static final float DEFAULT_RADIUS = 12.0F;
    private static final double GROUND_OFFSET = 0.06D; // avoids z-fighting with the floor
    private static final float OPACITY = 0.5F;
    private static final float FADE_IN_TICKS = 4.0F; // 0.2s
    private static final float FADE_OUT_TICKS = 5.0F; // 0.25s
    // #910000
    private static final float R = 0x91 / 255.0F;
    private static final float G = 0.0F;
    private static final float B = 0.0F;

    private final Entity follow;
    private final boolean fullDisc; // the domain: a full disc that does not follow anyone
    private final float radius;

    protected DemonShockwaveParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                                     int entityId, int lifetime, float radius) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.follow = entityId > 0 ? level.getEntity(entityId) : null;
        this.fullDisc = entityId <= 0;
        this.radius = radius;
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
        double r = this.radius;
        // Big bounding box so the disc is not frustum-culled when only a part of it is on screen
        this.setBoundingBox(new AABB(this.x - r, this.y - 0.5D, this.z - r, this.x + r, this.y + 1.0D, this.z + r));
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
        if (this.age++ >= this.lifetime || (!this.fullDisc && (this.follow == null || !this.follow.isAlive()))) {
            this.remove();
            return;
        }
        if (!this.fullDisc) {
            this.x = this.follow.getX();
            this.y = this.follow.getY();
            this.z = this.follow.getZ();
            this.updateBox();
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        // Fade in over the first ticks, fade out over the last ones
        float t = this.age + partialTicks;
        float fadeIn = Mth.clamp(t / FADE_IN_TICKS, 0.0F, 1.0F);
        float fadeOut = Mth.clamp((this.lifetime - t) / FADE_OUT_TICKS, 0.0F, 1.0F);
        this.alpha = OPACITY * fadeIn * fadeOut;

        // Facing of the boss on the ground (same convention as the slash): f = forward, r = right-hand side
        float yaw = this.fullDisc ? 0.0F
                : Mth.rotLerp(partialTicks, this.follow.yRotO, this.follow.getYRot()) * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(yaw);
        double fz = Mth.cos(yaw);
        double rx = -Mth.cos(yaw);
        double rz = -Mth.sin(yaw);

        Vec3 cam = camera.getPosition();
        double cx = Mth.lerp(partialTicks, this.xo, this.x) - cam.x();
        double cy = Mth.lerp(partialTicks, this.yo, this.y) - cam.y() + GROUND_OFFSET;
        double cz = Mth.lerp(partialTicks, this.zo, this.z) - cam.z();
        double l = this.radius;

        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        // only the top half of the frame (the half in front of the boss), or the whole frame for the domain
        float vMid = this.fullDisc ? this.getV1() : (this.getV0() + this.getV1()) * 0.5F;
        int light = this.getLightColor(partialTicks);

        // Corners of the front half: the line through the boss (centre of the frame) and the far edge
        double tlx = cx - rx * l + fx * l, tlz = cz - rz * l + fz * l;
        double back = this.fullDisc ? l : 0.0D; // the domain also covers the half behind
        double mlx = cx - rx * l - fx * back, mlz = cz - rz * l - fz * back;
        double mrx = cx + rx * l - fx * back, mrz = cz + rz * l - fz * back;
        double trx = cx + rx * l + fx * l, trz = cz + rz * l + fz * l;

        // Drawn on both sides so it is never back-face culled
        this.vertex(buffer, tlx, cy, tlz, u0, v0, light);
        this.vertex(buffer, mlx, cy, mlz, u0, vMid, light);
        this.vertex(buffer, mrx, cy, mrz, u1, vMid, light);
        this.vertex(buffer, trx, cy, trz, u1, v0, light);

        this.vertex(buffer, trx, cy, trz, u1, v0, light);
        this.vertex(buffer, mrx, cy, mrz, u1, vMid, light);
        this.vertex(buffer, mlx, cy, mlz, u0, vMid, light);
        this.vertex(buffer, tlx, cy, tlz, u0, v0, light);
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
            float radius = zSpeed > 0.0D ? (float) zSpeed : DEFAULT_RADIUS;
            return new DemonShockwaveParticle(level, x, y, z, this.sprites,
                    (int) Math.round(xSpeed), (int) Math.round(ySpeed), radius);
        }
    }
}

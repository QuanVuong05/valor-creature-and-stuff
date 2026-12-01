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
 * Slash of Maloch's basic attack: the 4 frames of maloch_slash (100x100) play over 6 ticks on an upright quad centred on
 * the boss's slash point, full bright. In the texture the slash travels to the left and down: the side slashes lie flat
 * (the right to left one rolled up on the boss's right side, the left to right one mirrored and rolled up on its left
 * side) and the downward chop stands upright along the boss's facing direction, mirrored so it chops down to the front. The half-size of the quad in blocks is carried by xSpeed, the boss's yaw
 * in degrees by ySpeed.
 */
public class MalochSlashParticle extends TextureSheetParticle {
    private static final int LIFETIME_TICKS = 6; // 0.3s
    private static final int FRAMES = 4;
    /** Combo of the basic attack: 0 = right to left, 1 = downward chop, 2 = left to right. */
    public static final int VARIANT_RIGHT_TO_LEFT = 0;
    public static final int VARIANT_CHOP = 1;
    public static final int VARIANT_LEFT_TO_RIGHT = 2;
    /**
     * Roll of the flat side slashes around the boss's facing direction, in degrees: positive = the boss's right side
     * of the slash is raised, negative = its left side is raised. The centre of the slash does not move.
     */
    private static final float ROLL_RIGHT_TO_LEFT = 30.0F; // right side up 30 degrees
    private static final float ROLL_LEFT_TO_RIGHT = -10.0F; // left side up 10 degrees
    public static final float DEFAULT_HALF_SIZE = 7.0F;

    private final SpriteSet sprites;
    private final float halfSize;
    // facing direction f and right-hand direction r of the boss on the ground (x, z)
    private final double fx;
    private final double fz;
    private final double rx;
    private final double rz;
    /** Side slashes lie flat (horizontal), the downward chop stands upright along the boss's facing direction. */
    private final boolean flat;
    /** The slash is drawn mirrored (left to right instead of right to left). */
    private final boolean mirrored;
    /** Roll of the flat slashes (see ROLL_*), radians. */
    private final float roll;

    protected MalochSlashParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites, float halfSize,
                                  float yawDegrees, int variant) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.sprites = sprites;
        this.halfSize = halfSize;
        float rollDegrees = variant == VARIANT_RIGHT_TO_LEFT ? ROLL_RIGHT_TO_LEFT
                : variant == VARIANT_LEFT_TO_RIGHT ? ROLL_LEFT_TO_RIGHT : 0.0F;
        this.roll = rollDegrees * Mth.DEG_TO_RAD;
        float yaw = yawDegrees * Mth.DEG_TO_RAD;
        this.fx = -Mth.sin(yaw);
        this.fz = Mth.cos(yaw);
        this.rx = -Mth.cos(yaw);
        this.rz = -Mth.sin(yaw);
        this.flat = variant != VARIANT_CHOP;
        this.mirrored = variant == VARIANT_LEFT_TO_RIGHT;
        this.lifetime = LIFETIME_TICKS;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.alpha = 1.0F;
        this.sprite = sprites.get(0, FRAMES - 1);
        this.setBoundingBox(new AABB(x - halfSize, y - halfSize, z - halfSize, x + halfSize, y + halfSize, z + halfSize));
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
        double cx = this.x - cam.x();
        double cy = this.y - cam.y();
        double cz = this.z - cam.z();
        double l = this.halfSize;
        // In the texture the slash travels to the LEFT (and down): the downward chop is mirrored horizontally so that
        // it chops down towards the FRONT of the boss, and so is the left to right slash.
        boolean flipU = this.mirrored || !this.flat;
        float u0 = flipU ? this.getU1() : this.getU0();
        float u1 = flipU ? this.getU0() : this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = this.getLightColor(partialTicks);

        if (this.flat) {
            // flat quad like the demons cleave: the top of the texture points to where the boss faces. It is rolled
            // around the facing direction: its right-hand axis is turned up by "roll" (the centre stays where it is)
            double cosR = Mth.cos(this.roll);
            double sinR = Mth.sin(this.roll);
            double hx = this.rx * cosR * l, hz = this.rz * cosR * l; // horizontal part of the half width
            double hy = sinR * l;                                    // height of the right edge above the centre
            double tlx = cx - hx + this.fx * l, tlz = cz - hz + this.fz * l, tly = cy - hy;
            double blx = cx - hx - this.fx * l, blz = cz - hz - this.fz * l, bly = cy - hy;
            double brx = cx + hx - this.fx * l, brz = cz + hz - this.fz * l, bry = cy + hy;
            double trx = cx + hx + this.fx * l, trz = cz + hz + this.fz * l, try_ = cy + hy;
            this.vertex(buffer, tlx, tly, tlz, u0, v0, light);
            this.vertex(buffer, blx, bly, blz, u0, v1, light);
            this.vertex(buffer, brx, bry, brz, u1, v1, light);
            this.vertex(buffer, trx, try_, trz, u1, v0, light);
            this.vertex(buffer, trx, try_, trz, u1, v0, light);
            this.vertex(buffer, brx, bry, brz, u1, v1, light);
            this.vertex(buffer, blx, bly, blz, u0, v1, light);
            this.vertex(buffer, tlx, tly, tlz, u0, v0, light);
        } else {
            // upright quad along the facing direction: left/right along f, top/bottom along Y
            double lx = cx - this.fx * l, lz = cz - this.fz * l;
            double ex = cx + this.fx * l, ez = cz + this.fz * l;
            this.vertex(buffer, lx, cy + l, lz, u0, v0, light);
            this.vertex(buffer, lx, cy - l, lz, u0, v1, light);
            this.vertex(buffer, ex, cy - l, ez, u1, v1, light);
            this.vertex(buffer, ex, cy + l, ez, u1, v0, light);
            this.vertex(buffer, ex, cy + l, ez, u1, v0, light);
            this.vertex(buffer, ex, cy - l, ez, u1, v1, light);
            this.vertex(buffer, lx, cy - l, lz, u0, v1, light);
            this.vertex(buffer, lx, cy + l, lz, u0, v0, light);
        }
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
            return new MalochSlashParticle(level, x, y, z, this.sprites, halfSize, (float) ySpeed, (int) Math.round(zSpeed));
        }
    }
}

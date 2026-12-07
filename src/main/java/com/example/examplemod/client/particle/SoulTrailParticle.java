package com.example.examplemod.client.particle;

import com.example.examplemod.init.ModParticles;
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
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Trail of the Souleater: it flies from the soul of the enemy to the mouth of Maloch along an arc (cubic Bezier curve).
 * The spawn call gives the start in the position and the way to the mouth in the velocity (end = start + velocity).
 * The direction of the bend is random around the line start -> end, so every trail goes another way.
 * The trail is drawn as soft billboards along the curve, colours from the head to the tail:
 * #ffa734 -> #ff6a20 -> #ff0000 -> #ba0000. When the head reaches the mouth the tail keeps flying in until it is gone.
 */
public class SoulTrailParticle extends TextureSheetParticle {
    private static final float TRAIL_LENGTH = 0.38F; // part of the curve the trail covers
    private static final int SAMPLES = 26;
    private static final float HEAD_SIZE = 0.225F; // half size of a billboard, blocks
    private static final float TAIL_SIZE = 0.0525F;
    // colour stops (position along the trail: 0 = head, 1 = tail)
    static final float[] STOPS = {0.0F, 0.3F, 0.65F, 1.0F};
    static final int[] COLORS = {0xFFA734, 0xFF6A20, 0xFF0000, 0xBA0000};
    // the small trails that fly with the main one: half the size, other colours (evenly spaced stops)
    static final float[] MINI_STOPS = {0.0F, 1.0F / 3.0F, 2.0F / 3.0F, 1.0F};
    static final int[] MINI_COLORS = {0xFF0000, 0xBA0000, 0xA10000, 0x8B0000};
    private static final float MINI_SCALE = 0.5F;

    private final Vec3 p0;
    private final Vec3 p1;
    private final Vec3 p2;
    private final Vec3 p3;
    private final int delay;
    private final float ringRadius; // 0 = the default radius of the ring
    private final float flyTicks; // ticks the head needs from the start to the mouth
    private boolean absorbed = false;
    // the ring pops once per cast: the first soul that arrives makes it, the others near the same spot in the same moment skip it
    private static long lastRingTime = Long.MIN_VALUE;
    private static Vec3 lastRingPos = Vec3.ZERO;
    // the small trails: they spiral around the main curve
    private final int miniCount;
    private final Vec3 axisU;
    private final Vec3 axisV;
    private final float[] miniPhase;
    private final float[] miniSpin;
    private final float[] miniRadius;
    private final float[] miniLag;

    protected SoulTrailParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz,
                                SpriteSet sprites, float ringRadius) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.ringRadius = ringRadius;
        this.pickSprite(sprites);
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 1.0F;

        this.p0 = new Vec3(x, y, z);
        this.p3 = new Vec3(x + dx, y + dy, z + dz);
        Vec3 way = this.p3.subtract(this.p0);
        double dist = Math.max(way.length(), 0.001D);
        Vec3 dir = way.scale(1.0D / dist);

        // two unit vectors perpendicular to the way, the bend points to a random angle around it
        Vec3 ref = Math.abs(dir.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 u = dir.cross(ref).normalize();
        Vec3 v = dir.cross(u).normalize();
        double angle = this.random.nextDouble() * Math.PI * 2.0D;
        Vec3 side = u.scale(Math.cos(angle)).add(v.scale(Math.sin(angle)));
        double bend = dist * (0.3D + this.random.nextDouble() * 0.3D);
        this.p1 = this.p0.add(way.scale(0.25D)).add(side.scale(bend));
        this.p2 = this.p0.add(way.scale(0.7D)).add(side.scale(bend * (0.4D + this.random.nextDouble() * 0.5D)));

        this.axisU = u;
        this.axisV = v;
        this.miniCount = 2 + this.random.nextInt(2); // 2-3
        this.miniPhase = new float[this.miniCount];
        this.miniSpin = new float[this.miniCount];
        this.miniRadius = new float[this.miniCount];
        this.miniLag = new float[this.miniCount];
        for (int i = 0; i < this.miniCount; i++) {
            this.miniPhase[i] = (float) (Math.PI * 2.0D * (i + this.random.nextFloat() * 0.6F) / this.miniCount);
            this.miniSpin[i] = (float) (Math.PI * (1.2D + this.random.nextDouble() * 1.4D)) * (this.random.nextBoolean() ? 1.0F : -1.0F);
            this.miniRadius[i] = 0.25F + this.random.nextFloat() * 0.25F;
            this.miniLag[i] = 0.02F + this.random.nextFloat() * 0.07F;
        }

        this.delay = this.random.nextInt(5);
        // 1.5 times faster than before
        this.flyTicks = (12.0F + (float) Math.min(dist * 0.9D, 14.0D)) / 1.5F;
        this.lifetime = this.delay + (int) Math.ceil(this.flyTicks * (1.0F + TRAIL_LENGTH)) + 1;
        this.alpha = 1.0F;

        // the box covers the whole curve so the particle is not culled while its position is inside the view
        double minX = Math.min(Math.min(p0.x, p1.x), Math.min(p2.x, p3.x));
        double minY = Math.min(Math.min(p0.y, p1.y), Math.min(p2.y, p3.y));
        double minZ = Math.min(Math.min(p0.z, p1.z), Math.min(p2.z, p3.z));
        double maxX = Math.max(Math.max(p0.x, p1.x), Math.max(p2.x, p3.x));
        double maxY = Math.max(Math.max(p0.y, p1.y), Math.max(p2.y, p3.y));
        double maxZ = Math.max(Math.max(p0.z, p1.z), Math.max(p2.z, p3.z));
        this.setBoundingBox(new AABB(minX, minY, minZ, maxX, maxY, maxZ).inflate(0.5D));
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
            return;
        }
        // The head reached the mouth: the soul is absorbed, a shockwave ring pops there
        if (!this.absorbed && this.age - this.delay >= this.flyTicks) {
            this.absorbed = true;
            long now = this.level.getGameTime();
            if (now - lastRingTime < 40L && lastRingPos.distanceToSqr(this.p3) < 25.0D) {
                return;
            }
            lastRingTime = now;
            lastRingPos = this.p3;
            this.level.addParticle(ModParticles.SOUL_ABSORB_RING_PARTICLE.get(), this.p3.x, this.p3.y, this.p3.z, this.ringRadius, 0.0D, 0.0D);
        }
    }

    private Vec3 bezier(double t) {
        double a = 1.0D - t;
        double w0 = a * a * a;
        double w1 = 3.0D * a * a * t;
        double w2 = 3.0D * a * t * t;
        double w3 = t * t * t;
        return new Vec3(
                p0.x * w0 + p1.x * w1 + p2.x * w2 + p3.x * w3,
                p0.y * w0 + p1.y * w1 + p2.y * w2 + p3.y * w3,
                p0.z * w0 + p1.z * w1 + p2.z * w2 + p3.z * w3);
    }

    static float[] color(float s, float[] stops, int[] colors) {
        for (int i = 0; i < stops.length - 1; i++) {
            if (s <= stops[i + 1]) {
                float k = (s - stops[i]) / (stops[i + 1] - stops[i]);
                int a = colors[i];
                int b = colors[i + 1];
                return new float[] {
                        Mth.lerp(k, (a >> 16 & 255) / 255.0F, (b >> 16 & 255) / 255.0F),
                        Mth.lerp(k, (a >> 8 & 255) / 255.0F, (b >> 8 & 255) / 255.0F),
                        Mth.lerp(k, (a & 255) / 255.0F, (b & 255) / 255.0F)};
            }
        }
        int c = colors[colors.length - 1];
        return new float[] {(c >> 16 & 255) / 255.0F, (c >> 8 & 255) / 255.0F, (c & 255) / 255.0F};
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTick) {
        float u = ((this.age - this.delay) + partialTick) / this.flyTicks; // 0..1+TRAIL_LENGTH
        if (u <= 0.0F) return;
        Vec3 cam = camera.getPosition();
        Quaternionf rot = camera.rotation();

        this.drawTrail(consumer, cam, rot, u, 1.0F, STOPS, COLORS, -1);
        for (int i = 0; i < this.miniCount; i++) {
            this.drawTrail(consumer, cam, rot, u - this.miniLag[i], MINI_SCALE, MINI_STOPS, MINI_COLORS, i);
        }
    }

    /** One trail: the head is at 'u' along the curve (u up to 1 + TRAIL_LENGTH), mini >= 0 is a small spiralling one. */
    private void drawTrail(VertexConsumer consumer, Vec3 cam, Quaternionf rot, float u, float scale,
                           float[] stops, int[] colors, int mini) {
        if (u <= 0.0F) return;
        float head = Math.min(u, 1.0F);
        float tail = Mth.clamp(u - TRAIL_LENGTH, 0.0F, 1.0F);
        if (head - tail <= 0.0001F) return;
        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        float[] us = {u1, u1, u0, u0};
        float[] vs = {v1, v0, v0, v1};

        for (int i = 0; i < SAMPLES; i++) {
            float s = i / (float) (SAMPLES - 1); // 0 = head, 1 = tail
            float param = Mth.lerp(s, head, tail);
            Vec3 pos = bezier(Math.pow(param, 1.35D)); // a little faster towards the mouth
            if (mini >= 0) {
                // spiral around the main curve, the radius is 0 at the start and at the mouth
                double angle = this.miniPhase[mini] + param * this.miniSpin[mini] * 2.0F;
                double radius = this.miniRadius[mini] * Math.sin(Math.PI * param);
                pos = pos.add(this.axisU.scale(Math.cos(angle) * radius)).add(this.axisV.scale(Math.sin(angle) * radius));
            }
            float size = Mth.lerp(s, HEAD_SIZE, TAIL_SIZE) * scale;
            float[] c = color(s, stops, colors);
            float a = s > 0.75F ? Mth.lerp((s - 0.75F) / 0.25F, 1.0F, 0.35F) : 1.0F;
            float px = (float) (pos.x - cam.x);
            float py = (float) (pos.y - cam.y);
            float pz = (float) (pos.z - cam.z);
            Vector3f[] quad = {
                    new Vector3f(-1.0F, -1.0F, 0.0F), new Vector3f(-1.0F, 1.0F, 0.0F),
                    new Vector3f(1.0F, 1.0F, 0.0F), new Vector3f(1.0F, -1.0F, 0.0F)};
            for (int k = 0; k < 4; k++) {
                Vector3f vert = quad[k];
                vert.rotate(rot);
                vert.mul(size);
                vert.add(px, py, pz);
                consumer.vertex(vert.x(), vert.y(), vert.z()).uv(us[k], vs[k]).color(c[0], c[1], c[2], a)
                        .uv2(15728880).endVertex();
            }
        }
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final float ringRadius;

        public Provider(SpriteSet sprites) {
            this(sprites, 0.0F);
        }

        public Provider(SpriteSet sprites, float ringRadius) {
            this.sprites = sprites;
            this.ringRadius = ringRadius;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new SoulTrailParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites, this.ringRadius);
        }
    }
}

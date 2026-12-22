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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Heat aura along the border of Maloch's domain: one straight wall (same radius at the bottom and the top) of the
 * smoke wisp texture standing on the rim of the circle for the whole life of the domain. The wisps turn
 * slowly, the colour goes from #ffa431 at the bottom through #ff641e to #ff3d12 at the top, and the top edge of the wall waves up and down, so the border flickers like heat rising.
 * Spawn call: xSpeed = radius, ySpeed = lifetime (ticks), zSpeed = height of the wall.
 */
public class DomainRimParticle extends TextureSheetParticle {
    // Colour gradient from the bottom to the top of the wall (the palette of the aura): #ffa431, #ff641e, #ff3d12
    private static final int BOTTOM_COLOR = 0xffa431;
    private static final int MID_COLOR = 0xff641e;
    private static final int TOP_COLOR = 0xff3d12;
    // The outer ring of maloch_ultimate_area.png is drawn at 248/256 of the half size of the texture, not at the very
    // edge, so the wall stands on that ring and not on the radius of the domain
    private static final double RING_RATIO = 248.0D / 256.0D;
    private static final double EXTRA_RADIUS = 2.0D / 16.0D; // 2 pixels (1 block = 16 pixels) wider
    private static final int SEGMENTS = 192; // columns of about half a block
    private static final float STEP = 0.25F; // blocks, the column heights are multiples of this (pixelated top)
    private static final int STEP_TICKS = 3; // the top edge changes every 3 ticks, like frames
    private static final float FLICKER = 0.25F; // how much the top edge waves, fraction of the height
    private static final int FADE_IN_TICKS = 4;
    private static final int FADE_OUT_TICKS = 5;

    private final float radius;
    private final float height;

    protected DomainRimParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites, float radius,
                                int lifetime, float height) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.pickSprite(sprites);
        this.radius = radius;
        this.height = height;
        this.lifetime = Math.max(2, lifetime);
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.setBoundingBox(new AABB(x - radius, y - 1.0D, z - radius, x + radius, y + height + 1.0D,
                z + radius));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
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
        if (this.age++ >= this.lifetime) {
            this.remove();
        }
    }

    @Override
    public void render(VertexConsumer b, Camera camera, float partialTicks) {
        float t = this.age + partialTicks;
        float alpha = Mth.clamp(t / FADE_IN_TICKS, 0.0F, 1.0F)
                * Mth.clamp((this.lifetime - t) / FADE_OUT_TICKS, 0.0F, 1.0F);
        if (alpha <= 0.0F) return;
        Vec3 cam = camera.getPosition();
        double cx = this.x - cam.x();
        double cy = this.y - cam.y();
        double cz = this.z - cam.z();
        float u0 = this.getU0(), u1 = this.getU1(), v0 = this.getV0(), v1 = this.getV1();
        int light = 15728880;
        int shift = (int) (t * 0.5F); // the texture repeats seamlessly, so the wall can turn by whole segments
        float ft = (this.age / STEP_TICKS) * STEP_TICKS; // frozen time: the wave jumps instead of flowing
        double[] topY = new double[SEGMENTS];
        double[] baseY = this.baseHeights();
        for (int i = 0; i < SEGMENTS; i++) {
            double a = Math.PI * 2.0D * (i + 0.5D) / SEGMENTS;
            double wave = 0.55D * Math.sin(a * 7.0D + ft * 0.45D) + 0.45D * Math.sin(a * 13.0D - ft * 0.8D);
            double h = this.height * (1.0D - FLICKER * 0.5D + FLICKER * 0.5D * wave);
            topY[i] = (baseY[i] - cam.y()) + Math.round(h / STEP) * STEP; // flat column, height snapped to a step
        }
        double ringRadius = this.radius * RING_RATIO + EXTRA_RADIUS;
        for (int i = 0; i < SEGMENTS; i++) {
            float ua = Mth.lerp((float) ((i + shift) % SEGMENTS) / SEGMENTS, u0, u1);
            float ub = Mth.lerp((float) ((i + shift) % SEGMENTS + 1) / SEGMENTS, u0, u1);
            double a0 = Math.PI * 2.0D * i / SEGMENTS;
            double a1 = Math.PI * 2.0D * (i + 1) / SEGMENTS;
            double x0 = cx + Math.cos(a0) * ringRadius, z0 = cz + Math.sin(a0) * ringRadius;
            double x1 = cx + Math.cos(a1) * ringRadius, z1 = cz + Math.sin(a1) * ringRadius;
            // reaches down to the lower neighbour, so the wall has no gap on a slope or a step
            double bottomY = Math.min(baseY[i], Math.min(baseY[(i + SEGMENTS - 1) % SEGMENTS], baseY[(i + 1) % SEGMENTS]))
                    - cam.y();
            double midY = (bottomY + topY[i]) * 0.5D;
            float vm = (v0 + v1) * 0.5F;
            // two strips (bottom -> middle, middle -> top), each one drawn on both sides
            this.strip(b, x0, z0, x1, z1, bottomY, midY, ua, ub, v1, vm, BOTTOM_COLOR, MID_COLOR, alpha, light);
            this.strip(b, x0, z0, x1, z1, midY, topY[i], ua, ub, vm, v0, MID_COLOR, TOP_COLOR, alpha, light);
        }
    }

    private double[] baseY;
    private int baseAge = -1;

    /** The wall stands on the ground under every column (rebuilt now and then). */
    private double[] baseHeights() {
        if (this.baseY == null || this.age % 20 == 0 && this.baseAge != this.age) {
            this.baseAge = this.age;
            if (this.baseY == null) this.baseY = new double[SEGMENTS];
            double ringRadius = this.radius * RING_RATIO + EXTRA_RADIUS;
            // The same heights as the disc of the domain (same grid, same rules): the wall stands exactly on its border
            com.valorcns.client.TerrainGrid grid = com.valorcns.client.TerrainGrid.build(this.level, this.x, this.y, this.z,
                    -1.0D, 0.0D, 0.0D, 1.0D, this.radius, this.radius, -this.radius,
                    com.valorcns.skill.DoomfallSkill.HEIGHT_ABOVE, com.valorcns.skill.DoomfallSkill.HEIGHT_BELOW);
            for (int i = 0; i < SEGMENTS; i++) {
                double a = Math.PI * 2.0D * (i + 0.5D) / SEGMENTS;
                this.baseY[i] = grid.groundAt(this.x + Math.cos(a) * ringRadius, this.z + Math.sin(a) * ringRadius);
            }
        }
        return this.baseY;
    }

    private void strip(VertexConsumer b, double x0, double z0, double x1, double z1, double yLow, double yHigh,
                       float ua, float ub, float vLow, float vHigh, int colLow, int colHigh, float alpha, int light) {
        this.v(b, x0, yLow, z0, ua, vLow, colLow, alpha, light);
        this.v(b, x1, yLow, z1, ub, vLow, colLow, alpha, light);
        this.v(b, x1, yHigh, z1, ub, vHigh, colHigh, alpha, light);
        this.v(b, x0, yHigh, z0, ua, vHigh, colHigh, alpha, light);
        this.v(b, x0, yHigh, z0, ua, vHigh, colHigh, alpha, light);
        this.v(b, x1, yHigh, z1, ub, vHigh, colHigh, alpha, light);
        this.v(b, x1, yLow, z1, ub, vLow, colLow, alpha, light);
        this.v(b, x0, yLow, z0, ua, vLow, colLow, alpha, light);
    }

    private void v(VertexConsumer b, double x, double y, double z, float u, float v, int rgb, float alpha, int light) {
        b.vertex(x, y, z).uv(u, v).color((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F,
                (rgb & 0xFF) / 255.0F, alpha).uv2(light).endVertex();
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new DomainRimParticle(level, x, y, z, this.sprites, (float) xSpeed, (int) Math.round(ySpeed),
                    (float) zSpeed);
        }
    }
}

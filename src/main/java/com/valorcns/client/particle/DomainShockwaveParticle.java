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
 * Spiky burst shockwave of Maloch's domain (domain_shockwave.png), drawn on a funnel shaped disc (the centre on the
 * ground, the rim raised). It has its full size from the first tick: it appears from the bottom (the centre) to the
 * top (the rim), stays for a moment, then disappears from the bottom to the top. Tinted #fcca74, 50% opacity, with a
 * transparent gradient at the centre and at the rim. Turned by a random angle.
 * Spawn call: xSpeed = radius (blocks), ySpeed = lifetime (ticks), zSpeed = how high the rim is raised (blocks).
 */
public class DomainShockwaveParticle extends TextureSheetParticle {
    private static final int SECTORS = 48;
    private static final int RINGS = 16;
    public static final int MALOCH_COLOR = 0xFCCA74;
    public static final int THUNDER_COLOR = 0x61EDFF; // the Bolt Baron's shockwave ring colour
    private static final float OPACITY = 0.5F;
    // Appears from the bottom to the top during the first APPEAR_PART of the life
    private static final float APPEAR_PART = 0.35F;
    private static final float FUNNEL_EXPONENT = 1.8F; // wall profile: 1 = straight cone, higher = flatter near the centre
    // Dissolve from the bottom to the top: starts at DISSOLVE_START of the life, SOFT = width of the soft edge
    private static final float DISSOLVE_START = 0.55F;
    private static final float DISSOLVE_SOFT = 0.3F;
    // Gradient of transparency along the radius (0 = centre, 1 = rim/top of the bowl)
    private static final float CENTER_FADE_END = 0.4F; // fully visible from here outwards, transparent at the centre
    private static final float TOP_FADE_START = 0.7F; // starts to fade here...
    private static final float TOP_FADE_MIN = 0.1F; // ...down to this fraction of the opacity at the rim

    private final float radius;
    private final float rise;
    private final double cosA;
    private final double sinA;

    protected DomainShockwaveParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                                      float radius, int lifetime, float rise, int rgb) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.radius = radius;
        this.rise = rise;
        this.lifetime = Math.max(2, lifetime);
        this.hasPhysics = false;
        this.gravity = 0.0F;
        double a = this.random.nextDouble() * Math.PI * 2.0D;
        this.cosA = Math.cos(a);
        this.sinA = Math.sin(a);
        this.rCol = ((rgb >> 16) & 0xFF) / 255.0F;
        this.gCol = ((rgb >> 8) & 0xFF) / 255.0F;
        this.bCol = (rgb & 0xFF) / 255.0F;
        this.pickSprite(sprites);
        this.setBoundingBox(new AABB(x - radius, y - 1.0D, z - radius, x + radius, y + rise + 1.0D, z + radius));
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
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        float t = Mth.clamp((this.age + partialTicks) / (float) this.lifetime, 0.0F, 1.0F);
        float appear = Mth.clamp(t / APPEAR_PART, 0.0F, 1.0F);
        float reveal = appear * (1.0F + DISSOLVE_SOFT); // radial fraction below which it is already visible
        float dissolve = Mth.clamp((t - DISSOLVE_START) / (1.0F - DISSOLVE_START), 0.0F, 1.0F);
        float cut = dissolve * (1.0F + DISSOLVE_SOFT) - DISSOLVE_SOFT; // radial fraction below which it is gone
        double radius = this.radius;
        double rise = this.rise;
        float u0 = this.getU0(), u1 = this.getU1(), v0 = this.getV0(), v1 = this.getV1();
        Vec3 cam = camera.getPosition();
        double cx = this.x - cam.x();
        double cy = this.y - cam.y();
        double cz = this.z - cam.z();
        int light = 15728880;
        double[][] px = new double[RINGS + 1][SECTORS + 1];
        double[][] py = new double[RINGS + 1][SECTORS + 1];
        double[][] pz = new double[RINGS + 1][SECTORS + 1];
        float[][] pu = new float[RINGS + 1][SECTORS + 1];
        float[][] pv = new float[RINGS + 1][SECTORS + 1];
        float[] pa = new float[RINGS + 1];
        for (int j = 0; j <= RINGS; j++) {
            double f = (double) j / RINGS;
            double r = radius * f;
            float c = Mth.clamp((float) f / CENTER_FADE_END, 0.0F, 1.0F);
            float e = Mth.clamp(((float) f - TOP_FADE_START) / (1.0F - TOP_FADE_START), 0.0F, 1.0F);
            float gone = Mth.clamp(((float) f - cut) / DISSOLVE_SOFT, 0.0F, 1.0F)
                    * Mth.clamp((reveal - (float) f) / DISSOLVE_SOFT, 0.0F, 1.0F);
            pa[j] = OPACITY * (c * c * (3.0F - 2.0F * c)) * Mth.lerp(e * e * (3.0F - 2.0F * e), 1.0F, TOP_FADE_MIN) * gone;
            double h = rise * Math.pow(f, FUNNEL_EXPONENT); // bowl: flat near the centre, steeper towards the rim
            for (int i = 0; i <= SECTORS; i++) {
                double a = Math.PI * 2.0D * i / SECTORS;
                double lx = Math.cos(a) * r;
                double lz = Math.sin(a) * r;
                px[j][i] = cx + lx;
                py[j][i] = cy + h;
                pz[j][i] = cz + lz;
                // texture coordinates are turned by the random angle of this particle
                double tx = (lx * this.cosA - lz * this.sinA) / (2.0D * radius) + 0.5D;
                double tz = (lx * this.sinA + lz * this.cosA) / (2.0D * radius) + 0.5D;
                pu[j][i] = Mth.lerp((float) tx, u0, u1);
                pv[j][i] = Mth.lerp((float) tz, v0, v1);
            }
        }
        for (int j = 0; j < RINGS; j++) {
            for (int i = 0; i < SECTORS; i++) {
                this.vtx(buffer, px, py, pz, pu, pv, pa, j, i, light);
                this.vtx(buffer, px, py, pz, pu, pv, pa, j + 1, i, light);
                this.vtx(buffer, px, py, pz, pu, pv, pa, j + 1, i + 1, light);
                this.vtx(buffer, px, py, pz, pu, pv, pa, j, i + 1, light);
                // reversed, so it is seen from below as well
                this.vtx(buffer, px, py, pz, pu, pv, pa, j, i + 1, light);
                this.vtx(buffer, px, py, pz, pu, pv, pa, j + 1, i + 1, light);
                this.vtx(buffer, px, py, pz, pu, pv, pa, j + 1, i, light);
                this.vtx(buffer, px, py, pz, pu, pv, pa, j, i, light);
            }
        }
    }

    private void vtx(VertexConsumer b, double[][] px, double[][] py, double[][] pz, float[][] pu, float[][] pv, float[] pa,
                     int j, int i, int light) {
        b.vertex(px[j][i], py[j][i], pz[j][i]).uv(pu[j][i], pv[j][i]).color(this.rCol, this.gCol, this.bCol, pa[j])
                .uv2(light).endVertex();
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final int rgb;

        public Provider(SpriteSet sprites) {
            this(sprites, MALOCH_COLOR);
        }

        public Provider(SpriteSet sprites, int rgb) {
            this.sprites = sprites;
            this.rgb = rgb;
        }

        /** Same shockwave in the Bolt Baron's cyan (Thunder Lord's Fist / Bolt Baron ultimates). */
        public static Provider thunder(SpriteSet sprites) {
            return new Provider(sprites, THUNDER_COLOR);
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new DomainShockwaveParticle(level, x, y, z, this.sprites, (float) xSpeed, (int) Math.round(ySpeed),
                    (float) zSpeed, this.rgb);
        }
    }
}

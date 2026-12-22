package com.valorcns.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import com.valorcns.init.ModParticles;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Domain of Maloch's ultimate: a full disc lying on the ground, fixed where it was created.
 * The picture is split in two white masks that are tinted separately (so each part can change colour over time):
 *  - sprite 0 (maloch_ultimate_area_a): the part that was white (#ffffff) in the original texture (centre of the crack)
 *  - sprite 1 (maloch_ultimate_area_b): the part that was grey (#9b9b9b): the cracks, the circle and the runes
 * Colours:
 *  - A: #ffda6a -> #ff4013 over the first 4s -> #a10000 until the end (6s)
 *  - B: #ff8119 -> #dc0000 over the first 4s -> #750000 until the end (6s)
 * Spawn call (count = 0): xSpeed = yaw in degrees (the top of the picture points that way), ySpeed = lifetime in ticks,
 * zSpeed = radius in blocks. Always full bright. Fades in over 0.2s and out over the last 0.25s.
 */
public class MalochUltimateAreaParticle extends TextureSheetParticle {
    public static final float DEFAULT_RADIUS = 16.0F;
    private static final double GROUND_OFFSET = 0.06D; // avoids z-fighting with the floor
    private static final double LAYER_GAP = 0.01D; // the second mask is drawn just above the first one
    private static final float OPACITY = 1.0F;
    private static final float FADE_IN_TICKS = 4.0F; // 0.2s
    private static final float FADE_OUT_TICKS = 5.0F; // 0.25s
    private static final float PHASE_ONE_TICKS = 80.0F; // 4s

    // A (the part that was white)
    private static final int A_START = 0xffda6a;
    private static final int A_MID = 0xff4013;
    private static final int A_END = 0xa10000;
    // B (the part that was grey) and the runes
    private static final int B_START = 0xff8119;
    private static final int B_MID = 0xdc0000;
    private static final int B_END = 0x750000;

    // Aura on the edge of the domain
    private static final int[] AURA_PALETTE = {0xffda6a, 0xffa431, 0xff8427}; // each square gets one at random
    private static final int AURA_PER_TICK = 12;
    private static final double AURA_EDGE_WIDTH = 0.04D; // fraction of the radius, counted inwards from the border
    private static final double AURA_RISE_MIN = 0.05D; // blocks per tick
    private static final double AURA_RISE_MAX = 0.12D;
    private static final int AURA_LIFE_MIN = 16; // ticks
    private static final int AURA_LIFE_MAX = 28;

    private final SpriteSet sprites;
    private final float radius;
    private final double fx; // direction of the top of the picture on the ground
    private final double fz;
    private final double rx; // direction of the right of the picture on the ground
    private final double rz;

    protected MalochUltimateAreaParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                                         float yawDegrees, int lifetime, float radius) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.sprites = sprites;
        this.radius = radius;
        float yaw = yawDegrees * Mth.DEG_TO_RAD;
        this.fx = -Mth.sin(yaw);
        this.fz = Mth.cos(yaw);
        this.rx = -Mth.cos(yaw);
        this.rz = -Mth.sin(yaw);
        this.lifetime = Math.max(1, lifetime);
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.xd = 0.0D;
        this.yd = 0.0D;
        this.zd = 0.0D;
        this.alpha = 0.0F;
        this.sprite = sprites.get(0, 1);
        // Big bounding box so the disc is not frustum-culled when only a part of it is on screen
        this.setBoundingBox(new AABB(x - radius, y - 0.5D, z - radius, x + radius, y + 1.0D, z + radius));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return FlatParticleRenderType.FLAT_TRANSLUCENT;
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
        this.spawnSmokeShockwave();
        if (this.age == 1) {
            // rising wisps along the border for the whole life of the domain
            this.level.addAlwaysVisibleParticle(ModParticles.DOMAIN_RIM_PARTICLE.get(), this.x,
                    this.y + GROUND_OFFSET, this.z, this.radius, this.lifetime - 1, RIM_HEIGHT);
        }
    }

    private static final float RIM_HEIGHT = 5.0F; // height of the wisps along the border, in blocks
    // Heat effect: flames (FlameHeatParticle) bursting from the ground one after the other from the centre of the domain
    // out to HEAT_RADIUS of it; the nearer to the centre, the bigger
    private static final float HEAT_RADIUS = 0.75F; // fraction of the domain radius
    private static final int HEAT_WAVE_TICKS = 5; // the flames start from the centre outwards during this time
    private static final int HEAT_PER_TICK = 14; // 70 flames
    private static final int HEAT_LIFETIME = 12; // ticks, 12 frames
    private static final float HEAT_CENTER_HEIGHT = 8.0F; // height of a flame at the centre, blocks
    private static final float HEAT_EDGE_RATIO = 0.25F; // height at the edge, fraction of the one at the centre
    private static final float IMPACT_SIZE = 16.0F; // size (height) of the impact at the centre of the domain, blocks
    private static final int SHOCK_TICKS = 6; // life of the shockwave: appears, stays, disappears (0.3s)
    private static final float SHOCK_RISE = 2.0F; // how high the rim of the funnel is raised, in blocks
    private static final float SHOCK_SIZE = 1.15F; // radius of the shockwave, fraction of the domain radius

    /**
     * Spiky burst shockwave #ffa431 (DomainShockwaveParticle, the 16 frame animation): two layers, the second one a
     * little later and smaller, spread from the centre to the rim of the domain on a bowl shaped surface.
     */
    private void spawnSmokeShockwave() {
        this.spawnImpacts();
        if (this.age == 1) {
            this.level.addAlwaysVisibleParticle(ModParticles.DOMAIN_SHOCKWAVE_PARTICLE.get(), this.x,
                    this.y + GROUND_OFFSET + 0.05D, this.z, this.radius * SHOCK_SIZE, SHOCK_TICKS, SHOCK_RISE);
        }
    }

    private void spawnHeat() {
        int k = this.age - 1; // 0 on the first tick
        if (k < 0 || k >= HEAT_WAVE_TICKS) return;
        for (int i = 0; i < HEAT_PER_TICK; i++) {
            float f = (k + this.random.nextFloat()) / HEAT_WAVE_TICKS; // 0 = centre, 1 = edge
            double a = this.random.nextDouble() * Math.PI * 2.0D;
            double r = f * this.radius * HEAT_RADIUS;
            float height = Mth.lerp(f, HEAT_CENTER_HEIGHT, HEAT_CENTER_HEIGHT * HEAT_EDGE_RATIO)
                    * (0.7F + 0.3F * this.random.nextFloat());
            this.level.addAlwaysVisibleParticle(ModParticles.FLAME_HEAT_PARTICLE.get(),
                    this.x + Math.cos(a) * r, this.y + GROUND_OFFSET, this.z + Math.sin(a) * r, height, HEAT_LIFETIME,
                    0.0D);
        }
    }

    /** One fire impact (DomainImpactParticle, built like the Bolt Baron lightning bolt) at the centre of the domain. */
    private void spawnImpacts() {
        this.spawnHeat();
        if (this.age == 1) {
            this.level.addAlwaysVisibleParticle(ModParticles.DOMAIN_IMPACT_PARTICLE.get(), this.x,
                    this.y + GROUND_OFFSET, this.z, IMPACT_SIZE, 0.0D, 0.0D);
        }
    }

    /** start -> mid over the first 4s, then mid -> end over the rest of the lifetime. Returns r, g, b in 0..1. */
    private static float[] color(float t, float lifetime, int start, int mid, int end) {
        int from;
        int to;
        float p;
        if (t < PHASE_ONE_TICKS) {
            from = start;
            to = mid;
            p = t / PHASE_ONE_TICKS;
        } else {
            from = mid;
            to = end;
            p = Mth.clamp((t - PHASE_ONE_TICKS) / Math.max(1.0F, lifetime - PHASE_ONE_TICKS), 0.0F, 1.0F);
        }
        return new float[] {
                Mth.lerp(p, (from >> 16 & 0xFF) / 255.0F, (to >> 16 & 0xFF) / 255.0F),
                Mth.lerp(p, (from >> 8 & 0xFF) / 255.0F, (to >> 8 & 0xFF) / 255.0F),
                Mth.lerp(p, (from & 0xFF) / 255.0F, (to & 0xFF) / 255.0F)
        };
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        float t = this.age + partialTicks;
        float fadeIn = Mth.clamp(t / FADE_IN_TICKS, 0.0F, 1.0F);
        float fadeOut = Mth.clamp((this.lifetime - t) / FADE_OUT_TICKS, 0.0F, 1.0F);
        float alpha = OPACITY * fadeIn * fadeOut;

        Vec3 cam = camera.getPosition();
        // One merged image per colour stage (no second layer: no seams, no clipping). 12 frames for the first 4s, 4 for the rest.
        int frame;
        if (t < PHASE_ONE_TICKS) {
            frame = Mth.clamp((int) (t / PHASE_ONE_TICKS * 12.0F), 0, 11);
        } else {
            float p = Mth.clamp((t - PHASE_ONE_TICKS) / Math.max(1.0F, this.lifetime - PHASE_ONE_TICKS), 0.0F, 1.0F);
            frame = 12 + Mth.clamp((int) (p * 4.0F), 0, 3);
        }
        this.drawLayer(buffer, frame, new float[] {1.0F, 1.0F, 1.0F}, alpha, GROUND_OFFSET, cam);
    }

    private com.valorcns.client.TerrainGrid grid;

    /** The disc follows the ground (steps, slopes): rebuilt now and then, the chunks around it may still be loading. */
    private com.valorcns.client.TerrainGrid grid() {
        if (this.grid == null || this.age % 20 == 0 && this.gridAge != this.age) {
            this.gridAge = this.age;
            this.grid = com.valorcns.client.TerrainGrid.build(this.level, this.x, this.y, this.z, this.rx, this.rz,
                    this.fx, this.fz, this.radius, this.radius, -this.radius,
                    com.valorcns.skill.DoomfallSkill.HEIGHT_ABOVE, com.valorcns.skill.DoomfallSkill.HEIGHT_BELOW);
        }
        return this.grid;
    }

    private int gridAge = -1;

    private void drawLayer(VertexConsumer buffer, int frame, float[] c, float alpha, double yOffset, Vec3 cam) {
        TextureAtlasSprite sprite = this.sprites.get(frame, 15);
        int light = 15728880;
        this.grid().emit((x, y, z, u, v, wall) -> {
            float u0 = sprite.getU0();
            float u1 = sprite.getU1();
            float v0 = sprite.getV0();
            float v1 = sprite.getV1();
            // Drawn on both sides so it is never back-face culled
            for (int k = 0; k < 4; k++) {
                this.vertex(buffer, x[k], y[k], z[k], Mth.lerp(u[k], u0, u1), Mth.lerp(v[k], v0, v1), light, c, alpha);
            }
            for (int k = 3; k >= 0; k--) {
                this.vertex(buffer, x[k], y[k], z[k], Mth.lerp(u[k], u0, u1), Mth.lerp(v[k], v0, v1), light, c, alpha);
            }
        }, cam.x(), cam.y(), cam.z(), yOffset);
    }

    private void vertex(VertexConsumer buffer, double x, double y, double z, float u, float v, int light,
                        float[] c, float alpha) {
        buffer.vertex(x, y, z).uv(u, v).color(c[0], c[1], c[2], alpha).uv2(light).endVertex();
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
            return new MalochUltimateAreaParticle(level, x, y, z, this.sprites, (float) xSpeed,
                    (int) Math.round(ySpeed), radius);
        }
    }
}

package com.example.examplemod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Dust of the ultimate whirlwind. It is the same puff animation as DustParticle (dust_small sprites) but it travels on
 * its own helix: it orbits the vertical axis it was spawned on while rising, and its orbit radius shrinks as it climbs
 * (wide at the ground, narrow at the top = an upside-down tornado). The tint is picked at random from a grey-blue palette.
 * Spawn call (count = 0): x/y/z = bottom centre of the column, xSpeed = lifetime in ticks, ySpeed = rise speed (blocks per tick), zSpeed = orbit radius at the bottom (blocks).
 */
public class DustTornadoParticle extends DustParticle {
    // Random tint: #636b80, #8a95b2, #474d5c
    private static final int[] PALETTE = {0x636b80, 0x8a95b2, 0x474d5c};
    private static final float SHRINK = 0.9F; // fraction of the radius lost by the end of the lifetime (top = 10% of the bottom)

    private final double centerX;
    private final double centerZ;
    private final double startY;
    private final double startRadius;
    private static final double SPIN_SPEED = 1.2D; // blocks per tick along the circle (the angular speed follows from the radius)
    private final double riseSpeed;
    private double angle;

    protected DustTornadoParticle(ClientLevel level, double x, double y, double z, int lifetimeTicks,
                                  double riseSpeed, double radius, SpriteSet sprites) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D, sprites, 2, 0.45F);
        this.quadSize *= 1.5F + this.random.nextFloat() * 0.5F; // 1.5x to 2x bigger
        this.centerX = x;
        this.centerZ = z;
        this.startY = y;
        this.startRadius = radius;
        this.riseSpeed = riseSpeed * (0.85D + this.random.nextDouble() * 0.3D);
        this.angle = this.random.nextDouble() * Math.PI * 2.0D;
        this.lifetime = Math.max(3, lifetimeTicks);
        this.xd = 0.0D;
        this.yd = 0.0D;
        this.zd = 0.0D;

        int color = PALETTE[this.random.nextInt(PALETTE.length)];
        this.rCol = ((color >> 16) & 0xFF) / 255.0F;
        this.gCol = ((color >> 8) & 0xFF) / 255.0F;
        this.bCol = (color & 0xFF) / 255.0F;
        this.updatePosition(0.0F);
    }

    private void updatePosition(float progress) {
        double radius = this.startRadius * (1.0D - SHRINK * progress);
        this.setPos(this.centerX + Math.cos(this.angle) * radius,
                this.startY + this.riseSpeed * this.age,
                this.centerZ + Math.sin(this.angle) * radius);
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
        float progress = (float) this.age / (float) this.lifetime;
        // Constant speed along the circle: the wide bottom turns slowly, the narrow top turns faster
        double radius = Math.max(0.5D, this.startRadius * (1.0D - SHRINK * progress));
        this.angle += SPIN_SPEED / radius;
        this.updatePosition(progress);
    }

    public static class TornadoProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public TornadoProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new DustTornadoParticle(level, x, y, z, (int) Math.round(xSpeed), ySpeed, zSpeed, this.sprites);
        }
    }
}

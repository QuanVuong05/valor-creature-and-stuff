package com.example.examplemod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * Little square that floats up from the edge of Maloch's domain (the aura of the ultimate). It keeps the colour it was
 * given (picked from the palette by the domain), sways a little while rising, is always full bright and shrinks
 * until it disappears.
 * Spawn call: xSpeed = colour as 0xRRGGBB (number), ySpeed = rise speed in blocks per tick, zSpeed = lifetime in ticks.
 * The texture is plain white (lightning_spark.png), tinted.
 */
public class DomainAuraParticle extends TextureSheetParticle {
    private static final float SIZE = 0.16F; // blocks, +-40% random

    private final double swayX;
    private final double swayZ;

    protected DomainAuraParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites, int rgb,
                                 double rise, int lifetime) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.pickSprite(sprites);
        this.quadSize = SIZE * (0.6F + this.random.nextFloat() * 0.8F);
        this.lifetime = Math.max(1, lifetime);
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 1.0F;
        this.xd = 0.0D;
        this.yd = rise;
        this.zd = 0.0D;
        this.swayX = (this.random.nextDouble() - 0.5D) * 0.012D;
        this.swayZ = (this.random.nextDouble() - 0.5D) * 0.012D;
        this.rCol = (rgb >> 16 & 0xFF) / 255.0F;
        this.gCol = (rgb >> 8 & 0xFF) / 255.0F;
        this.bCol = (rgb & 0xFF) / 255.0F;
        this.alpha = 1.0F;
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
        this.xd += this.swayX * 0.1D;
        this.zd += this.swayZ * 0.1D;
        this.move(this.xd, this.yd, this.zd);
    }

    @Override
    public float getQuadSize(float partialTick) {
        float progress = Mth.clamp(((float) this.age + partialTick) / (float) this.lifetime, 0.0F, 1.0F);
        return this.quadSize * (1.0F - progress);
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new DomainAuraParticle(level, x, y, z, this.sprites, (int) Math.round(xSpeed), ySpeed,
                    (int) Math.round(zSpeed));
        }
    }
}

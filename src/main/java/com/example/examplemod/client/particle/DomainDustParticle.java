package com.example.examplemod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Dust of Maloch's domain: the same puffs as the Bolt Baron's shockwave dust (DustParticle, 3 sizes), tinted #fcca74 at
 * 50% opacity. Speeds = velocity of the puff.
 */
public class DomainDustParticle extends DustParticle {
    private static final float R = 0xFC / 255.0F;
    private static final float G = 0xCA / 255.0F;
    private static final float B = 0x74 / 255.0F;
    private static final float OPACITY = 0.5F;

    protected DomainDustParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
                                 SpriteSet sprites, int variants, float size) {
        super(level, x, y, z, xd, yd, zd, sprites, variants, size);
        this.rCol = R;
        this.gCol = G;
        this.bCol = B;
        this.alpha = OPACITY;
    }

    // same sprite sheets and sizes as dust.png (2 variants), dust_medium.png (1) and dust_small.png (2)
    public static ParticleProvider<SimpleParticleType> large(SpriteSet sprites) {
        return new Provider(sprites, 2, 0.9F);
    }

    public static ParticleProvider<SimpleParticleType> medium(SpriteSet sprites) {
        return new Provider(sprites, 1, 0.65F);
    }

    public static ParticleProvider<SimpleParticleType> small(SpriteSet sprites) {
        return new Provider(sprites, 2, 0.4F);
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final int variants;
        private final float size;

        public Provider(SpriteSet sprites, int variants, float size) {
            this.sprites = sprites;
            this.variants = variants;
            this.size = size;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new DomainDustParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites, this.variants,
                    this.size);
        }
    }
}

package com.valorcns.items.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Resurrection of the Blade of Eternity: 12 frames played once (1.2 s), facing the camera, fully lit. The server may
 * send half of its width in xSpeed (spawned with count 0).
 */
@OnlyIn(Dist.CLIENT)
public class ResurrectionParticle extends TextureSheetParticle {
    private static final int LIFETIME = 24;
    private static final int FRAMES = 12;
    /** Half of the width of the quad when the server sends no size: 2.25 = 4.5 blocks wide. */
    private static final float DEFAULT_HALF_SIZE = 2.25F;

    private final SpriteSet sprites;

    protected ResurrectionParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
                                          float halfSize) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.sprites = sprites;
        this.lifetime = LIFETIME;
        this.quadSize = halfSize;
        this.gravity = 0.0F;
        this.friction = 1.0F;
        this.hasPhysics = false;
        // The Particle constructor gives the particle a random velocity: it must stay exactly where it was spawned
        this.xd = 0.0D;
        this.yd = 0.0D;
        this.zd = 0.0D;
        this.setSprite(sprites.get(0, FRAMES - 1));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.removed) {
            int frame = Math.min(this.age * FRAMES / this.lifetime, FRAMES - 1);
            this.setSprite(this.sprites.get(frame, FRAMES - 1));
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z, double dx, double dy, double dz) {
            float halfSize = dx > 0.0D ? (float) dx : DEFAULT_HALF_SIZE;
            return new ResurrectionParticle(level, x, y, z, this.sprites, halfSize);
        }
    }
}

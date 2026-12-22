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
 * Explosion of the Boomstick: 8 frames played once, facing the camera, fully lit. Its width is the side of the blast
 * (magicEchoSize): the server sends half of it in xSpeed (spawned with count 0).
 */
@OnlyIn(Dist.CLIENT)
public class BoomstickExplosionParticle extends TextureSheetParticle {
    private static final int LIFETIME = 10;
    private static final int FRAMES = 8;
    /** Half of the width of the quad when the server sends no size: 3.5 = 7 blocks wide (default of magicEchoSize). */
    private static final float DEFAULT_HALF_SIZE = 3.5F;

    private final SpriteSet sprites;

    protected BoomstickExplosionParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites,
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
            return new BoomstickExplosionParticle(level, x, y, z, this.sprites, halfSize);
        }
    }
}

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
 * Tiny spark that floats up from the eyes of the awakened Bolt Baron. The texture is plain white and tinted like the
 * aura: starts white, then turns to #61edff. It rises (velocity from the spawn call), shrinks until it disappears
 * and is always full bright.
 */
public class EyeSparkParticle extends TextureSheetParticle {
    private static final float SIZE = 0.05F; // blocks, +-40% random
    // #61edff (same as the aura)
    private static final float END_R = 0x61 / 255.0F;
    private static final float END_G = 0xED / 255.0F;
    private static final float END_B = 0xFF / 255.0F;

    protected EyeSparkParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
                               SpriteSet sprites) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.pickSprite(sprites);
        this.quadSize = SIZE * (0.6F + this.random.nextFloat() * 0.8F);
        this.lifetime = 12 + this.random.nextInt(9);
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 1.0F;
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.rCol = 1.0F;
        this.gCol = 1.0F;
        this.bCol = 1.0F;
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
        this.move(this.xd, this.yd, this.zd);
        float progress = (float) this.age / (float) this.lifetime;
        this.rCol = Mth.lerp(progress, 1.0F, END_R);
        this.gCol = Mth.lerp(progress, 1.0F, END_G);
        this.bCol = Mth.lerp(progress, 1.0F, END_B);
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
            return new EyeSparkParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
        }
    }
}

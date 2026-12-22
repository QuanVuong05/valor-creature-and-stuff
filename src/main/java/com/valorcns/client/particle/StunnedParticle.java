package com.valorcns.client.particle;

import com.valorcns.effect.AirborneEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;

/**
 * The stars over the head of a stunned entity (8 frames, stunned_0..7, looping). It follows the entity, is fullbright and
 * a billboard, and goes away when the entity is no longer stunned. The id of the entity comes in as the x speed.
 */
public class StunnedParticle extends TextureSheetParticle {
    private static final int FRAMES = 8;
    private static final int TICKS_PER_FRAME = 2;
    private static final float SIZE = 0.35F;
    private static final double ABOVE_HEAD = 0.35D;

    private final SpriteSet sprites;
    private final int entityId;

    protected StunnedParticle(ClientLevel level, double x, double y, double z, int entityId, SpriteSet sprites) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.sprites = sprites;
        this.entityId = entityId;
        this.lifetime = Integer.MAX_VALUE;
        this.quadSize = SIZE;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.xd = 0.0D;
        this.yd = 0.0D;
        this.zd = 0.0D;
        this.setSprite(sprites.get(0, FRAMES - 1));
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        Entity entity = this.level.getEntity(this.entityId);
        if (!(entity instanceof LivingEntity living) || !living.isAlive() || !com.valorcns.client.ClientStunnedState.isStunned(living)) {
            this.remove();
            return;
        }
        this.setPos(entity.getX(), entity.getY() + entity.getBbHeight() + ABOVE_HEAD, entity.getZ());
        this.age++;
        this.setSprite(this.sprites.get((this.age / TICKS_PER_FRAME) % FRAMES, FRAMES - 1));
    }

    /** Not shown to the stunned player himself in first person (it would hang in front of the camera). */
    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == this.entityId && mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        super.render(buffer, camera, partialTicks);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 15728880; // fullbright
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Nullable
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xd, double yd, double zd) {
            return new StunnedParticle(level, x, y, z, (int) xd, this.sprites);
        }
    }
}

package com.example.examplemod.client.particle;

import com.example.examplemod.client.SoulOrbitClient;
import com.example.examplemod.entity.MalochEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * One soul that circles Maloch while its soul shield is up (the shield made of the souls it absorbed). It is drawn as a
 * trail like the flying souls (same colours: #ffa734 -> #ff6a20 -> #ff0000 -> #ba0000) but along a tilted circle around
 * the boss. xSpeed of the spawn call is the id of the boss, ySpeed the index of the soul (0..2). The soul fades away when
 * the shield becomes too small for its index (1 soul per absorbed soul, 3 at most).
 */
public class SoulOrbitParticle extends TextureSheetParticle {
    // the circle of Maloch (big) and of a player (small)
    private static final float BOSS_RADIUS = 2.3F;
    private static final float BOSS_CENTER_HEIGHT = 2.4F; // blocks over the feet
    private static final float PLAYER_RADIUS = 1.1F;
    private static final float PLAYER_CENTER_HEIGHT = 1.0F;
    private static final float PLAYER_SIZE = 0.5F; // size of the trails around a player
    private static final float ARC = 2.0F; // radians the trail covers
    private static final int SAMPLES = 26;
    private static final float HEAD_SIZE = 0.2F;
    private static final float TAIL_SIZE = 0.04F;
    private static final int FADE_TICKS = 8;

    private final float radius;
    private final float centerHeight;
    private final float sizeScale;
    private final int entityId;
    private final int index;
    private final float phase;
    private final float speed;
    private final float yaw;
    private final float tilt;
    private static final int MINIS = 2;
    private static final float MINI_SCALE = 0.5F;
    private final float[] miniPhase = new float[MINIS];
    private final float[] miniRadius = new float[MINIS];
    private final float[] miniLag = new float[MINIS];
    private int fade = 0; // grows when the soul appears, counts down when it leaves
    private boolean leaving = false;

    protected SoulOrbitParticle(ClientLevel level, double x, double y, double z, int entityId, int index, SpriteSet sprites) {
        super(level, x, y, z, 0.0D, 0.0D, 0.0D);
        this.pickSprite(sprites);
        this.entityId = entityId;
        boolean boss = level.getEntity(entityId) instanceof MalochEntity;
        this.radius = boss ? BOSS_RADIUS : PLAYER_RADIUS;
        this.centerHeight = boss ? BOSS_CENTER_HEIGHT : PLAYER_CENTER_HEIGHT;
        this.sizeScale = boss ? 1.0F : PLAYER_SIZE;
        this.index = index;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.lifetime = Integer.MAX_VALUE;
        this.phase = (float) (this.random.nextDouble() * Math.PI * 2.0D);
        this.speed = 0.27F + 0.05F * (index % 3);
        this.yaw = (float) Math.toRadians(index * 120.0D);
        this.tilt = (float) Math.toRadians((index % 2 == 0 ? 1 : -1) * (25.0D + 8.0D * (index % 3)));
        for (int i = 0; i < MINIS; i++) {
            this.miniPhase[i] = (float) (Math.PI * (i + this.random.nextDouble() * 0.5D));
            this.miniRadius[i] = (0.3F + this.random.nextFloat() * 0.2F) * this.sizeScale;
            this.miniLag[i] = 0.12F + this.random.nextFloat() * 0.35F; // radians behind the main soul
        }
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
        this.age++;
        Entity e = this.level.getEntity(this.entityId);
        if (!(e instanceof LivingEntity boss) || !boss.isAlive()) {
            this.remove();
            return;
        }
        // 1 soul per stack of the shield (a stack is 7% of the max health = one absorbed soul), 3 at most
        int stacks = SoulOrbitClient.stacksOf(boss);
        this.leaving = this.index >= Math.min(3, stacks);
        if (this.leaving) {
            if (--this.fade <= 0) {
                this.remove();
                return;
            }
        } else if (this.fade < FADE_TICKS) {
            this.fade++;
        }
        this.setPos(boss.getX(), boss.getY() + this.centerHeight, boss.getZ());
        this.setBoundingBox(boss.getBoundingBox().inflate(this.radius + 1.0D, 2.0D, this.radius + 1.0D).expandTowards(0.0D, 26.0D, 0.0D));
    }

    private Vec3 orbit(Entity boss, float partialTick, float angle) {
        // circle in the XZ plane tilted around X, then turned around Y
        double cx = Math.cos(angle) * this.radius;
        double cz = Math.sin(angle) * this.radius;
        double y1 = cz * Math.sin(this.tilt);
        double z1 = cz * Math.cos(this.tilt);
        double x2 = cx * Math.cos(this.yaw) + z1 * Math.sin(this.yaw);
        double z2 = -cx * Math.sin(this.yaw) + z1 * Math.cos(this.yaw);
        double lift = boss instanceof MalochEntity m ? m.getUltimateModelLift(partialTick) : 0.0D; // follows the model in the ultimate
        return boss.getPosition(partialTick).add(x2, this.centerHeight + y1 + lift, z2);
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTick) {
        Entity boss = this.level.getEntity(this.entityId);
        if (boss == null) return;
        // In the first person view the player does not see the souls around him (the others do)
        Minecraft mc = Minecraft.getInstance();
        if (boss == mc.player && mc.options.getCameraType().isFirstPerson()) return;
        float t = this.age + partialTick;
        float appear = Mth.clamp((this.fade + (this.leaving ? -partialTick : partialTick)) / FADE_TICKS, 0.0F, 1.0F);
        if (appear <= 0.0F) return;
        float headAngle = this.phase + t * this.speed;

        Vec3 cam = camera.getPosition();
        Quaternionf rot = camera.rotation();
        this.drawTrail(consumer, cam, rot, boss, partialTick, headAngle, appear, 1.0F,
                SoulTrailParticle.STOPS, SoulTrailParticle.COLORS, -1);
        for (int m = 0; m < MINIS; m++) {
            this.drawTrail(consumer, cam, rot, boss, partialTick, headAngle - this.miniLag[m], appear, MINI_SCALE,
                    SoulTrailParticle.MINI_STOPS, SoulTrailParticle.MINI_COLORS, m);
        }
    }

    private void drawTrail(VertexConsumer consumer, Vec3 cam, Quaternionf rot, Entity boss, float partialTick,
                           float headAngle, float appear, float scale, float[] stops, int[] colors, int mini) {
        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        float[] us = {u1, u1, u0, u0};
        float[] vs = {v1, v0, v0, v1};
        // normal of the plane of the circle (the small trails spiral around the circle)
        double nx = -Math.sin(this.tilt) * Math.sin(this.yaw);
        double ny = Math.cos(this.tilt);
        double nz = -Math.sin(this.tilt) * Math.cos(this.yaw);
        for (int i = 0; i < SAMPLES; i++) {
            float s = i / (float) (SAMPLES - 1); // 0 = head, 1 = tail
            float angle = headAngle - s * ARC;
            Vec3 pos = this.orbit(boss, partialTick, angle);
            if (mini >= 0) {
                Vec3 center = boss.getPosition(partialTick).add(0.0D, this.centerHeight + (boss instanceof MalochEntity m
                        ? m.getUltimateModelLift(partialTick) : 0.0D), 0.0D);
                Vec3 radial = pos.subtract(center).normalize();
                double phi = this.miniPhase[mini] + angle * 3.0D;
                double r = this.miniRadius[mini];
                pos = pos.add(radial.scale(Math.cos(phi) * r)).add(nx * Math.sin(phi) * r, ny * Math.sin(phi) * r, nz * Math.sin(phi) * r);
            }
            float size = Mth.lerp(s, HEAD_SIZE, TAIL_SIZE) * appear * scale * this.sizeScale;
            float[] c = SoulTrailParticle.color(s, stops, colors);
            float a = (s > 0.75F ? Mth.lerp((s - 0.75F) / 0.25F, 1.0F, 0.35F) : 1.0F) * appear;
            float px = (float) (pos.x - cam.x);
            float py = (float) (pos.y - cam.y);
            float pz = (float) (pos.z - cam.z);
            Vector3f[] quad = {
                    new Vector3f(-1.0F, -1.0F, 0.0F), new Vector3f(-1.0F, 1.0F, 0.0F),
                    new Vector3f(1.0F, 1.0F, 0.0F), new Vector3f(1.0F, -1.0F, 0.0F)};
            for (int k = 0; k < 4; k++) {
                Vector3f vert = quad[k];
                vert.rotate(rot);
                vert.mul(size);
                vert.add(px, py, pz);
                consumer.vertex(vert.x(), vert.y(), vert.z()).uv(us[k], vs[k]).color(c[0], c[1], c[2], a)
                        .uv2(15728880).endVertex();
            }
        }
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new SoulOrbitParticle(level, x, y, z, (int) xSpeed, (int) ySpeed, this.sprites);
        }
    }
}

package com.valorcns.client;

import com.valorcns.ValorCnsMod;
import com.valorcns.skill.DoomfallSkill;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Method;

/**
 * While R is held the camera looks straight down from above the player and the mouse cursor (not the crosshair)
 * picks the landing spot, at most {@link DoomfallSkill#MAX_DISTANCE} blocks from the player.
 */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, value = Dist.CLIENT)
public final class DoomfallTargeting {
    private static final double CAMERA_HEIGHT = 30.0D;
    private static final double FOV = 70.0D;

    /** Under a roof (cave, building) everything higher than this above the feet of the player is cut off the view. */
    private static final double CLIP_ABOVE = 4.0D;

    private static boolean active;
    private static float camYaw; // the view stays turned like this while the player turns to the cursor
    private static boolean cull;
    private static boolean previousSmartCull;
    private static org.joml.Matrix4f savedProjection;
    private static CameraType previousType;
    private static Method setPosition; // Camera#setPosition(Vec3), found by its signature (the name is obfuscated)
    private static boolean searched;

    private DoomfallTargeting() {
    }

    public static boolean isActive() {
        return active;
    }

    private static boolean supported() {
        if (!searched) {
            searched = true;
            for (Method m : net.minecraft.client.Camera.class.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (p.length == 1 && p[0] == Vec3.class && m.getReturnType() == void.class
                        && !java.lang.reflect.Modifier.isStatic(m.getModifiers())) {
                    try {
                        m.setAccessible(true);
                        setPosition = m;
                    } catch (Exception ignored) {
                        setPosition = null;
                    }
                    break;
                }
            }
        }
        return setPosition != null;
    }

    /** Called every client tick with whether the Doomfall is being aimed. */
    public static void sync(Minecraft mc, boolean aiming) {
        if (aiming && !active) {
            if (!supported()) return; // no top-down view: the skill is aimed with the crosshair as before
            active = true;
            camYaw = mc.player.getYRot();
            previousType = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); // so the player model is drawn
            mc.mouseHandler.releaseMouse();
            // The occlusion culling of the chunks starts from the block of the camera: high up in the rock it finds
            // nothing to walk through and the whole world stays black. It is turned off while the view is above.
            previousSmartCull = mc.smartCull;
            mc.smartCull = false;
            mc.levelRenderer.needsUpdate();
        } else if (!aiming && active) {
            end(mc);
        } else if (active && mc.mouseHandler.isMouseGrabbed()) {
            mc.mouseHandler.releaseMouse();
        }
        if (active && mc.player != null && mc.level != null && (!reachValid || ++reachTimer >= 3)) {
            reachTimer = 0;
            updateReach(mc);
        }
        if (active && mc.player != null && mc.level != null) {
            // Enclosed (cave, building: no sky light and something solid over the head): only what is connected to the
            // player can be seen. In the open there is no cull at all, the whole scene is in the view.
            Vec3 eye = mc.player.getEyePosition();
            boolean covered = mc.level.clip(new ClipContext(eye, eye.add(0.0D, CAMERA_HEIGHT, 0.0D), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS;
            cull = covered && mc.level.getBrightness(net.minecraft.world.level.LightLayer.SKY,
                    mc.player.blockPosition().above()) < 8;
        } else {
            cull = false;
        }
    }

    private static void end(Minecraft mc) {
        active = false;
        cull = false;
        reachValid = false;
        mc.smartCull = previousSmartCull;
        mc.levelRenderer.needsUpdate();
        if (previousType != null) mc.options.setCameraType(previousType);
        previousType = null;
        if (mc.screen == null && !mc.mouseHandler.isMouseGrabbed()) mc.mouseHandler.grabMouse();
    }

    /** Frame-wise: the game grabs the mouse again on a click; keep it free. */
    public static void keepMouseFree(Minecraft mc) {
        if (active && mc.mouseHandler.isMouseGrabbed()) mc.mouseHandler.releaseMouse();
    }

    private static Vec3 cameraPos(Minecraft mc, double partial) {
        var p = mc.player;
        return new Vec3(Mth.lerp(partial, p.xo, p.getX()), Mth.lerp(partial, p.yo, p.getY()) + CAMERA_HEIGHT,
                Mth.lerp(partial, p.zo, p.getZ()));
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!active) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        event.setPitch(90.0F);
        event.setYaw(camYaw);
        event.setRoll(0.0F);
        try {
            setPosition.invoke(event.getCamera(), cameraPos(mc, event.getPartialTick()));
        } catch (Exception e) {
            // cannot move the camera: stay with the normal one
        }
    }

    /**
     * Under a roof the blocks over the player are cut off (near plane). The same projection is used for the world, the
     * entities and the decals, so the depths fit together.
     */
    @SubscribeEvent
    public static void onRenderStage(net.minecraftforge.client.event.RenderLevelStageEvent event) {
        var stage = event.getStage();
        if (stage == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_SKY) {
            if (!active || savedProjection != null) return;
            Minecraft mc = Minecraft.getInstance();
            org.joml.Matrix4f projection = event.getProjectionMatrix();
            savedProjection = new org.joml.Matrix4f(projection);
            float aspect = (float) mc.getWindow().getWidth() / (float) Math.max(1, mc.getWindow().getHeight());
            org.joml.Matrix4f clipped = new org.joml.Matrix4f().setPerspective((float) Math.toRadians(FOV), aspect,
                    cull ? (float) (CAMERA_HEIGHT - CLIP_ABOVE) : 0.05F, mc.gameRenderer.getDepthFar());
            projection.set(clipped);
            com.mojang.blaze3d.systems.RenderSystem.setProjectionMatrix(new org.joml.Matrix4f(clipped),
                    com.mojang.blaze3d.vertex.VertexSorting.DISTANCE_TO_ORIGIN);
        } else if (stage == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_LEVEL && savedProjection != null) {
            event.getProjectionMatrix().set(savedProjection);
            com.mojang.blaze3d.systems.RenderSystem.setProjectionMatrix(new org.joml.Matrix4f(savedProjection),
                    com.mojang.blaze3d.vertex.VertexSorting.DISTANCE_TO_ORIGIN);
            savedProjection = null;
        }
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (active) event.setFOV(FOV);
    }

    /** The spot under the mouse cursor, put on the ground and kept inside the range around the player. */
    public static Vec3 pick(Minecraft mc, float partial) {
        var player = mc.player;
        double w = Math.max(1, mc.getWindow().getScreenWidth());
        double h = Math.max(1, mc.getWindow().getScreenHeight());
        double nx = 2.0D * mc.mouseHandler.xpos() / w - 1.0D;
        double ny = 1.0D - 2.0D * mc.mouseHandler.ypos() / h;
        nx = Mth.clamp(nx, -1.0D, 1.0D);
        ny = Mth.clamp(ny, -1.0D, 1.0D);
        double t = Math.tan(Math.toRadians(FOV) / 2.0D);
        double yaw = Math.toRadians(camYaw);
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        // right = (-cos, -sin), up on the screen = the way the player faces (-sin, cos)
        Vec3 dir = new Vec3(
                -cos * nx * t * (w / h) + -sin * ny * t,
                -1.0D,
                -sin * nx * t * (w / h) + cos * ny * t).normalize();
        Vec3 cam = cameraPos(mc, partial);
        double deepY = player.getY() - DoomfallSkill.MAX_DOWN;
        Vec3 end = cam.add(dir.scale((deepY - cam.y) / dir.y)); // nothing deeper than MAX_DOWN is picked
        Vec3 start = cam;
        if (cull) {
            // the blocks over the player are cut off the view: the ray starts under them
            double clipY = player.getY() + CLIP_ABOVE;
            start = cam.add(dir.scale((clipY - cam.y) / dir.y));
        }
        BlockHitResult hit = mc.level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 spot;
        if (hit.getType() == HitResult.Type.MISS) {
            spot = end;
        } else {
            spot = hit.getLocation();
        }
        double px = Mth.lerp(partial, player.xo, player.getX());
        double pz = Mth.lerp(partial, player.zo, player.getZ());
        double dx = spot.x - px;
        double dz = spot.z - pz;
        double dist = Math.sqrt(dx * dx + dz * dz);
        double startY = Math.max(player.getY(), spot.y) + 0.5D;
        if (dist > DoomfallSkill.MAX_DISTANCE) {
            double x = px + dx / dist * DoomfallSkill.MAX_DISTANCE;
            double z = pz + dz / dist * DoomfallSkill.MAX_DISTANCE;
            return floorAt(mc, player, x, z, player.getY() + DoomfallSkill.MAX_UP + 0.5D);
        }
        Vec3 floor = floorAt(mc, player, spot.x, spot.z, startY);
        // in a cave only what is connected to the player is in the view: the rest cannot be picked
        if (cull && floor.y < player.getY() + CLIP_ABOVE && !isReachable(spot.x, spot.z)) {
            return new Vec3(spot.x, player.getY(), spot.z);
        }
        return floor;
    }

    /** The floor from the level of the feet up; none (a spot at the level of the feet with nothing under it) if it is lower. */
    private static Vec3 floorAt(Minecraft mc, net.minecraft.world.entity.Entity player, double x, double z, double startY) {
        double bottom = player.getY() - DoomfallSkill.MAX_DOWN - 0.01D;
        BlockHitResult ground = mc.level.clip(new ClipContext(new Vec3(x, startY, z), new Vec3(x, bottom, z),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (ground.getType() == HitResult.Type.MISS) return new Vec3(x, player.getY(), z);
        return ground.getLocation();
    }

    // ------------------------------------------------------------------ what is connected to the player
    private static final int R = 21;
    private static final int SIZE = 2 * R + 1;
    private static final int DY_MIN = -12;
    private static final int DY_MAX = 12;
    private static final boolean[][] REACH = new boolean[SIZE][SIZE];
    private static int originX;
    private static int originZ;
    private static boolean reachValid;
    private static int reachTimer;

    /** Whether a column is connected (through empty blocks, within 20 blocks) to the spot where the player stands. */
    public static boolean isReachable(double x, double z) {
        if (!reachValid) return true;
        int ix = Mth.floor(x) - originX + R;
        int iz = Mth.floor(z) - originZ + R;
        return ix >= 0 && iz >= 0 && ix < SIZE && iz < SIZE && REACH[ix][iz];
    }

    private static void updateReach(Minecraft mc) {
        var level = mc.level;
        var start = mc.player.blockPosition();
        originX = start.getX();
        originZ = start.getZ();
        for (boolean[] row : REACH) java.util.Arrays.fill(row, false);
        int h = DY_MAX - DY_MIN + 1;
        boolean[] seen = new boolean[SIZE * SIZE * h];
        int[] queue = new int[SIZE * SIZE * h];
        int head = 0;
        int tail = 0;
        int[] seeds = {0, 1};
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int sy : seeds) {
            int idx = ((R * SIZE) + R) * h + (sy - DY_MIN);
            seen[idx] = true;
            queue[tail++] = idx;
        }
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (head < tail) {
            int cur = queue[head++];
            int dy = cur % h + DY_MIN;
            int cell = cur / h;
            int ix = cell / SIZE;
            int iz = cell % SIZE;
            pos.set(originX + ix - R, start.getY() + dy, originZ + iz - R);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) continue; // solid: not walked through
            REACH[ix][iz] = true;
            for (int[] d : dirs) {
                int nx = ix + d[0];
                int nz = iz + d[2];
                int ny = dy + d[1];
                if (nx < 0 || nz < 0 || nx >= SIZE || nz >= SIZE || ny < DY_MIN || ny > DY_MAX) continue;
                int ddx = nx - R;
                int ddz = nz - R;
                if (ddx * ddx + ddz * ddz > 20.5D * 20.5D) continue;
                int idx = ((nx * SIZE) + nz) * h + (ny - DY_MIN);
                if (seen[idx]) continue;
                seen[idx] = true;
                queue[tail++] = idx;
            }
        }
        reachValid = true;
    }

    /** Black over the ground under the feet of the player that is not connected to it (and beyond the range). */
    public static void drawMask(org.joml.Matrix4f pose, Vec3 cam, Minecraft mc) {
        if (!reachValid || !cull) return;
        double y = mc.player.getY() + CLIP_ABOVE - 0.05D - cam.y; // just under the plane where the view is cut
        var tess = com.mojang.blaze3d.vertex.Tesselator.getInstance();
        var buf = tess.getBuilder();
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        buf.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        double big = 300.0D;
        double x0 = originX - R - cam.x;
        double x1 = originX + R + 1 - cam.x;
        double z0 = originZ - R - cam.z;
        double z1 = originZ + R + 1 - cam.z;
        quad(buf, pose, -big, z0 - big, big, z0, y); // north
        quad(buf, pose, -big, z1, big, z1 + big, y); // south
        quad(buf, pose, x0 - big, z0, x0, z1, y); // west
        quad(buf, pose, x1, z0, x1 + big, z1, y); // east
        for (int iz = 0; iz < SIZE; iz++) {
            int ix = 0;
            while (ix < SIZE) {
                if (REACH[ix][iz]) {
                    ix++;
                    continue;
                }
                int run = ix;
                while (run < SIZE && !REACH[run][iz]) run++;
                quad(buf, pose, x0 + ix, z0 + iz, x0 + run, z0 + iz + 1, y);
                ix = run;
            }
        }
        tess.end();
        com.mojang.blaze3d.systems.RenderSystem.enableCull();
    }

    private static void quad(com.mojang.blaze3d.vertex.BufferBuilder buf, org.joml.Matrix4f pose, double xa, double za, double xb,
                             double zb, double y) {
        buf.vertex(pose, (float) xa, (float) y, (float) za).color(8, 8, 12, 255).endVertex();
        buf.vertex(pose, (float) xa, (float) y, (float) zb).color(8, 8, 12, 255).endVertex();
        buf.vertex(pose, (float) xb, (float) y, (float) zb).color(8, 8, 12, 255).endVertex();
        buf.vertex(pose, (float) xb, (float) y, (float) za).color(8, 8, 12, 255).endVertex();
    }

    /** The player turns to the spot under the mouse cursor (the view itself keeps its direction). */
    public static void faceCursor(Minecraft mc) {
        if (!active || mc.player == null || mc.level == null) return;
        var player = mc.player;
        Vec3 spot = pick(mc, 1.0F);
        double dx = spot.x - player.getX();
        double dz = spot.z - player.getZ();
        if (dx * dx + dz * dz < 0.04D) return; // right on the player: keep the direction
        float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        player.setYRot(yaw);
        player.yRotO = yaw;
        player.setXRot(0.0F);
        player.xRotO = 0.0F;
        player.setYHeadRot(yaw);
        player.yHeadRotO = yaw;
        player.setYBodyRot(yaw);
        player.yBodyRotO = yaw;
    }
}

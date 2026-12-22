package com.valorcns.client.renderer;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.valorcns.ValorCnsMod;
import com.valorcns.client.ModRenderTypes;
import com.valorcns.client.SkillAnimations;
import com.valorcns.entity.PlayerAfterimageEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.slf4j.Logger;

import java.util.UUID;

/**
 * Draws the afterimage of Thunderstep: the owner as the game itself draws a player, in the LAST FRAME of the Thunderstep
 * animation, as a #61edff 50% silhouette in two passes like the Bolt Baron's (the skin only writes the depth, then a copy
 * is painted where the depth is equal, so the transparency is uniform).
 *
 * How: a stand-in player (never added to the world, so never ticked) with the profile of the owner gets the animation
 * frozen at its last frame (SkillAnimations.playFrozen) and is drawn by a normal player renderer whose buffers are
 * redirected to the ghost render types. That way the pose is exactly the animation's one, whatever the game does with
 * torso, arms and head. The owner does not see it in first person.
 */
public class PlayerAfterimageRenderer extends EntityRenderer<PlayerAfterimageEntity> {
    private static final Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    private static final ResourceLocation WHITE = new ResourceLocation(ValorCnsMod.MODID, "textures/entity/player_ghost.png");
    private static final ResourceLocation ANIMATION = new ResourceLocation(ValorCnsMod.MODID, "thunderstep_animation");
    /**
     * The tick of the animation shown: its end tick (6). After it the animation blends back to the normal pose until
     * its stop tick (9), so any later tick, or a tick that moves with the partial tick, would make the pose flicker.
     */
    private static final int LAST_FRAME_TICK = 6;
    private static final int R = 0x61;
    private static final int G = 0xED;
    private static final int B = 0xFF;
    private static final int A = 128; // 50%
    private static final int FULL_BRIGHT = 15728880;

    private final PlayerRenderer wide;
    private final PlayerRenderer slim;

    public PlayerAfterimageRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
        this.wide = new GhostPlayerRenderer(context, false);
        this.slim = new GhostPlayerRenderer(context, true);
    }

    @Override
    public boolean shouldRender(PlayerAfterimageEntity entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                double x, double y, double z) {
        return !isOwnerInFirstPerson(entity) && super.shouldRender(entity, frustum, x, y, z);
    }

    private static boolean isOwnerInFirstPerson(PlayerAfterimageEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        UUID owner = entity.getOwnerId();
        return mc.player != null && owner != null && owner.equals(mc.player.getUUID()) && mc.options.getCameraType().isFirstPerson();
    }

    @Override
    public void render(PlayerAfterimageEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        if (isOwnerInFirstPerson(entity) || entity.clientGhostFailed) return;
        try {
            if (entity.clientGhost == null) {
                entity.clientGhost = createGhost(entity);
            }
            GhostPlayer ghost = (GhostPlayer) entity.clientGhost;
            float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
            ghost.setPos(entity.getX(), entity.getY(), entity.getZ());
            ghost.xo = ghost.xOld = entity.getX();
            ghost.yo = ghost.yOld = entity.getY();
            ghost.zo = ghost.zOld = entity.getZ();
            ghost.setYRot(yaw);
            ghost.yRotO = yaw;
            ghost.setYBodyRot(yaw);
            ghost.yBodyRotO = yaw;
            ghost.setYHeadRot(yaw);
            ghost.yHeadRotO = yaw;
            ghost.setXRot(0.0F);
            ghost.xRotO = 0.0F;

            PlayerRenderer renderer = "slim".equals(ghost.getModelName()) ? this.slim : this.wide;
            // 1. depth only (the skin: transparent texels write nothing)
            // (partial tick 0 both times: PlayerAnimator adds the partial tick to the tick of the animation, which must not move)
            renderer.render(ghost, yaw, 0.0F, poseStack,
                    new GhostBuffers(bufferSource, ModRenderTypes.ghostDepth(ghost.getSkinTextureLocation()), false), packedLight);
            // 2. the colour, only where the depth is equal
            renderer.render(ghost, yaw, 0.0F, poseStack,
                    new GhostBuffers(bufferSource, ModRenderTypes.ghostColor(WHITE), true), FULL_BRIGHT);
        } catch (Throwable t) {
            entity.clientGhostFailed = true;
            LOGGER.warn("[{}] Could not draw the Thunderstep afterimage: {}", ValorCnsMod.MODID, t.toString());
        }
    }

    private static GhostPlayer createGhost(PlayerAfterimageEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        UUID owner = entity.getOwnerId();
        GameProfile profile = null;
        if (owner != null && mc.getConnection() != null) {
            PlayerInfo info = mc.getConnection().getPlayerInfo(owner);
            if (info != null) profile = info.getProfile();
        }
        if (profile == null) profile = new GameProfile(owner != null ? owner : UUID.randomUUID(), "ghost");
        GhostPlayer ghost = new GhostPlayer(mc.level, profile);
        SkillAnimations.playFrozen(ghost, ANIMATION, LAST_FRAME_TICK);
        return ghost;
    }

    @Override
    public ResourceLocation getTextureLocation(PlayerAfterimageEntity entity) {
        return WHITE;
    }

    /** The stand-in: a player that exists only to be drawn (never added to the world). Everything but the cape is shown. */
    private static final class GhostPlayer extends RemotePlayer {
        GhostPlayer(ClientLevel level, GameProfile profile) {
            super(level, profile);
        }

        @Override
        public boolean isModelPartShown(PlayerModelPart part) {
            return part != PlayerModelPart.CAPE;
        }
    }

    /** A player renderer without the name tag. */
    private static final class GhostPlayerRenderer extends PlayerRenderer {
        GhostPlayerRenderer(EntityRendererProvider.Context context, boolean slim) {
            super(context, slim);
        }

        @Override
        protected boolean shouldShowName(AbstractClientPlayer player) {
            return false;
        }
    }

    /** Everything the player renderer draws goes to the one ghost render type (with the ghost colour in the colour pass). */
    private static final class GhostBuffers implements MultiBufferSource {
        private final MultiBufferSource delegate;
        private final RenderType type;
        private final boolean colour;

        GhostBuffers(MultiBufferSource delegate, RenderType type, boolean colour) {
            this.delegate = delegate;
            this.type = type;
            this.colour = colour;
        }

        @Override
        public VertexConsumer getBuffer(RenderType ignored) {
            VertexConsumer buffer = this.delegate.getBuffer(this.type);
            return this.colour ? new GhostColour(buffer) : buffer;
        }
    }

    /** Forces the colour of the ghost (#61edff, 50%) and full brightness on every vertex. */
    private static final class GhostColour implements VertexConsumer {
        private final VertexConsumer out;

        GhostColour(VertexConsumer out) {
            this.out = out;
        }

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            this.out.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            this.out.color(R, G, B, A);
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            this.out.uv(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            this.out.overlayCoords(u, v);
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            this.out.uv2(FULL_BRIGHT & 65535, (FULL_BRIGHT >> 16) & 65535);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            this.out.normal(x, y, z);
            return this;
        }

        @Override
        public void endVertex() {
            this.out.endVertex();
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
            this.out.defaultColor(red, green, blue, alpha);
        }

        @Override
        public void unsetDefaultColor() {
            this.out.unsetDefaultColor();
        }
    }
}

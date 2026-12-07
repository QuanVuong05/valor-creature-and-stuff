package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.gui.DemonsCleaveSkillScreen;
import com.example.examplemod.init.ModEffects;
import com.example.examplemod.network.ModNetwork;
import com.example.examplemod.network.SkillActionPacket;
import com.example.examplemod.skill.DemonsCleaveSkill;
import com.example.examplemod.skill.DoomfallSkill;
import com.example.examplemod.skill.SouleaterSkill;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraft.client.MouseHandler;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import java.lang.reflect.Field;
import net.minecraftforge.fml.common.Mod;

/** Reads the skill and upgrade keys of the Demon's Cleave. */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public class SkillClientEvents {
    /** Ticks left of the cast: the camera cannot be turned until the slash has landed. */
    private static int lockTicks;
    private static float lockYaw;
    private static float lockPitch;
    /** The ultimate also stops the walking and jumping of the player while it is cast. */
    private static boolean moveLock;

    @SubscribeEvent
    public static void onMovementInput(net.minecraftforge.client.event.MovementInputUpdateEvent event) {
        if (!moveLock || lockTicks <= 0) return;
        var input = event.getInput();
        input.forwardImpulse = 0.0F;
        input.leftImpulse = 0.0F;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        input.jumping = false;
        input.shiftKeyDown = false;
    }

    private static Field mouseDX;
    private static Field mouseDY;
    private static boolean mouseFieldsTried;

    /** Throws away the mouse movement of this frame before the game turns the player with it. */
    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START || lockTicks <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!mouseFieldsTried) {
            mouseFieldsTried = true;
            try {
                mouseDX = ObfuscationReflectionHelper.findField(MouseHandler.class, "accumulatedDX");
                mouseDY = ObfuscationReflectionHelper.findField(MouseHandler.class, "accumulatedDY");
            } catch (Exception ignored) {
                mouseDX = null; // the per-tick reset and the camera override still hold the direction
            }
        }
        try {
            if (mouseDX != null) {
                mouseDX.setDouble(mc.mouseHandler, 0.0);
                mouseDY.setDouble(mc.mouseHandler, 0.0);
            }
        } catch (Exception ignored) {
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            lockTicks = 0;
            moveLock = false;
            return;
        }
        if (event.phase == TickEvent.Phase.START) {
            // Before the game ticks the player (and sends where it looks to the server): back to the locked direction
            if (lockTicks > 0) {
                mc.player.setYRot(lockYaw);
                mc.player.setXRot(lockPitch);
                mc.player.yRotO = lockYaw;
                mc.player.xRotO = lockPitch;
                mc.player.setYHeadRot(lockYaw);
                mc.player.setYBodyRot(lockYaw);
            }
            return;
        }
        // The souls that circle the players with a soul shield
        if (mc.level != null) {
            for (net.minecraft.client.player.AbstractClientPlayer other : mc.level.players()) {
                SoulOrbitClient.update(other);
            }
        }
        if (lockTicks > 0 && (--lockTicks == 0 || (!moveLock && !DemonsCleaveSkill.isHolding(mc.player)))) {
            lockTicks = 0;
        }
        if (lockTicks == 0) moveLock = false;

        while (SkillKeys.SKILL.consumeClick()) {
            if (mc.screen == null && DemonsCleaveSkill.isHolding(mc.player)
                    && !mc.player.hasEffect(ModEffects.AIRBORNE.get()) && lockTicks == 0
                    && !mc.player.getCooldowns().isOnCooldown(mc.player.getMainHandItem().getItem())) {
                ModNetwork.CHANNEL.sendToServer(new SkillActionPacket(SkillActionPacket.USE));
                // The slash goes where the player is looking now: no turning until it has landed
                lockTicks = DemonsCleaveSkill.HIT_DELAY_TICKS;
                lockYaw = mc.player.getYRot();
                lockPitch = mc.player.getXRot();
            }
        }
        while (SkillKeys.ULTIMATE.consumeClick()) {
            if (mc.screen == null && DemonsCleaveSkill.isHolding(mc.player)
                    && !mc.player.hasEffect(ModEffects.AIRBORNE.get()) && lockTicks == 0
                    && !ClientSkillState.ultimateOnCooldown()) {
                ModNetwork.CHANNEL.sendToServer(new SkillActionPacket(SkillActionPacket.USE_ULTIMATE));
                // The leap goes where the player looks: no turning and no walking until the slash has landed
                lockTicks = DoomfallSkill.CAST_TICKS;
                lockYaw = mc.player.getYRot();
                lockPitch = mc.player.getXRot();
                moveLock = true;
            }
        }
        while (SkillKeys.SOULEATER.consumeClick()) {
            if (mc.screen == null && DemonsCleaveSkill.isHolding(mc.player)
                    && !mc.player.hasEffect(ModEffects.AIRBORNE.get()) && lockTicks == 0
                    && !ClientSkillState.souleaterOnCooldown()) {
                ModNetwork.CHANNEL.sendToServer(new SkillActionPacket(SkillActionPacket.USE_SOULEATER));
                // The funnel opens where the player looks: no turning until the souls are taken
                lockTicks = SouleaterSkill.HIT_DELAY_TICKS;
                lockYaw = mc.player.getYRot();
                lockPitch = mc.player.getXRot();
            }
        }
        while (SkillKeys.UPGRADE.consumeClick()) {
            if (mc.screen != null) continue;
            if (DemonsCleaveSkill.isHolding(mc.player)) {
                mc.setScreen(new DemonsCleaveSkillScreen());
            } else {
                mc.player.displayClientMessage(Component.literal("Hold the Demon's Cleave to upgrade its skill"), true);
            }
        }
    }

    /** The camera of the player cannot be turned during the cast (the mouse only moves the player between two ticks). */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (lockTicks <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        boolean mirrored = mc.options.getCameraType().isMirrored(); // the camera that looks at the player's face
        event.setYaw(lockYaw + (mirrored ? 180.0F : 0.0F));
        event.setPitch(mirrored ? -lockPitch : lockPitch);
    }
}

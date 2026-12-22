package com.valorcns.client;

import com.valorcns.ValorCnsMod;
import com.valorcns.client.gui.DemonsCleaveSkillScreen;
import com.valorcns.init.ModEffects;
import com.valorcns.network.ModNetwork;
import com.valorcns.network.SkillActionPacket;
import com.valorcns.skill.DemonsCleaveSkill;
import com.valorcns.skill.DoomfallSkill;
import com.valorcns.skill.SouleaterSkill;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Reads the skill and upgrade keys of the Demon's Cleave. */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, value = Dist.CLIENT)
public class SkillClientEvents {
    /** Ticks left of the cast: the camera cannot be turned until the slash has landed. */
    private static int lockTicks;
    private static float lockYaw;
    private static float lockPitch;
    /** The ultimate also stops the walking and jumping of the player while it is cast. */
    private static boolean moveLock;

    // ------------------------------------------------------------ hold to aim, release to cast
    /** 0.1s between the release of the key (green indicator) and the cast. */
    private static final int CONFIRM_TICKS = 2;

    /** The aiming state of one skill (Demon's Cleave or Souleater). */
    private static final class Aim {
        final net.minecraft.client.KeyMapping key;
        final CleaveIndicator.Kind kind;
        final int castTicks; // lock after the cast was sent
        final int packet;
        boolean aiming;
        int confirmTicks;
        boolean wasDown;

        Aim(net.minecraft.client.KeyMapping key, CleaveIndicator.Kind kind, int castTicks, int packet) {
            this.key = key;
            this.kind = kind;
            this.castTicks = castTicks;
            this.packet = packet;
        }

        boolean busy() {
            return aiming || confirmTicks > 0;
        }

        void reset() {
            aiming = false;
            confirmTicks = 0;
        }
    }

    private static final Aim CLEAVE_AIM = new Aim(SkillKeys.SKILL, CleaveIndicator.Kind.CLEAVE,
            DemonsCleaveSkill.HIT_DELAY_TICKS, SkillActionPacket.USE);
    private static final Aim DOOMFALL_AIM = new Aim(SkillKeys.ULTIMATE, CleaveIndicator.Kind.DOOMFALL,
            DoomfallSkill.CAST_TICKS, SkillActionPacket.USE_ULTIMATE);
    private static final Aim SOULEATER_AIM = new Aim(SkillKeys.SOULEATER, CleaveIndicator.Kind.SOULEATER,
            SouleaterSkill.CAST_TICKS, SkillActionPacket.USE_SOULEATER);

    /** The state of a key as the keyboard/mouse really has it (not what the key mapping thinks, e.g. with Alt held). */
    private static boolean isPhysicallyDown(Minecraft mc, net.minecraft.client.KeyMapping mapping) {
        long window = mc.getWindow().getWindow();
        com.mojang.blaze3d.platform.InputConstants.Key key = mapping.getKey();
        return switch (key.getType()) {
            case MOUSE -> org.lwjgl.glfw.GLFW.glfwGetMouseButton(window, key.getValue()) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
            case KEYSYM -> com.mojang.blaze3d.platform.InputConstants.isKeyDown(window, key.getValue());
            default -> mapping.isDown();
        };
    }

    private static boolean canUse(Minecraft mc, Aim aim) {
        if (mc.screen != null || !DemonsCleaveSkill.isHolding(mc.player)
                || com.valorcns.effect.AirborneEvents.isDisabled(mc.player) || lockTicks != 0) {
            return false;
        }
        if (aim == CLEAVE_AIM) {
            return !mc.player.getCooldowns().isOnCooldown(mc.player.getMainHandItem().getItem());
        }
        if (aim == DOOMFALL_AIM) {
            return !ClientSkillState.ultimateOnCooldown();
        }
        return !ClientSkillState.souleaterOnCooldown();
    }

    private static boolean onCooldown(Minecraft mc, Aim aim) {
        if (aim == CLEAVE_AIM) {
            return mc.player.getCooldowns().isOnCooldown(mc.player.getMainHandItem().getItem());
        }
        return aim == DOOMFALL_AIM ? ClientSkillState.ultimateOnCooldown() : ClientSkillState.souleaterOnCooldown();
    }

    private static boolean otherBusy(Aim aim) {
        return (aim != CLEAVE_AIM && CLEAVE_AIM.busy()) || (aim != DOOMFALL_AIM && DOOMFALL_AIM.busy())
                || (aim != SOULEATER_AIM && SOULEATER_AIM.busy());
    }

    /** Doomfall: the spot picked for the cast that is being confirmed (sent to the server with the cast). */
    private static net.minecraft.world.phys.Vec3 doomTarget;

    private static void tickAim(Minecraft mc, Aim aim) {
        while (aim.key.consumeClick()) {
            // the key is read by its physical state below
        }
        boolean down = mc.screen == null && isPhysicallyDown(mc, aim.key);
        if (aim.confirmTicks > 0) { // green for 0.1s, then the cast
            if (!DemonsCleaveSkill.isHolding(mc.player) || com.valorcns.effect.AirborneEvents.isDisabled(mc.player)) {
                aim.reset();
                CleaveIndicator.hide();
            } else if (--aim.confirmTicks == 0) {
                if (aim == DOOMFALL_AIM && doomTarget != null) {
                    ModNetwork.CHANNEL.sendToServer(new com.valorcns.network.DoomfallTargetPacket(
                            doomTarget.x, doomTarget.y, doomTarget.z));
                }
                doomTarget = null;
                ModNetwork.CHANNEL.sendToServer(new SkillActionPacket(aim.packet));
                CleaveIndicator.hide();
            }
            aim.wasDown = down;
            return;
        }
        if (!aim.aiming && down && !aim.wasDown && !otherBusy(aim) && mc.screen == null && lockTicks == 0
                && DemonsCleaveSkill.isHolding(mc.player)) {
            // The key of a skill that cannot be used right now: tell why on the action bar
            if (com.valorcns.effect.AirborneEvents.isStunned(mc.player)) {
                mc.gui.setOverlayMessage(Component.translatable("message.valor_cns.stunned").withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(0xFC5454)), false);
            } else if (!com.valorcns.effect.AirborneEvents.isDisabled(mc.player) && onCooldown(mc, aim)) {
                mc.gui.setOverlayMessage(Component.translatable("message.valor_cns.skill_cooldown").withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(0xFC5454)), false);
            }
        }
        if (!aim.aiming && down && !aim.wasDown && !otherBusy(aim) && canUse(mc, aim)) {
            if (aim == DOOMFALL_AIM && !DoomfallSkill.hasRoom(mc.level, mc.player, mc.player.position())) {
                // no room for the leap: no aiming (and no special view), only the message
                mc.gui.setOverlayMessage(DoomfallSkill.notEnoughSpace(), false);
            } else {
                aim.aiming = true;
                CleaveIndicator.aim(aim.kind);
            }
        }
        if (aim.aiming) {
            if (mc.screen != null || !DemonsCleaveSkill.isHolding(mc.player) || lockTicks != 0
                    || com.valorcns.effect.AirborneEvents.isDisabled(mc.player)) {
                aim.reset(); // something else took over: no cast
                CleaveIndicator.hide();
            } else if (!down) {
                aim.aiming = false;
                if (net.minecraft.client.gui.screens.Screen.hasAltDown()) {
                    CleaveIndicator.hide(); // released while Alt is held: cancelled
                } else if (aim == DOOMFALL_AIM && !DoomfallSkill.canCastTo(mc.level, mc.player,
                        DoomfallTargeting.isActive() ? DoomfallTargeting.pick(mc, 1.0F)
                                : DoomfallSkill.computeDestination(mc.level, mc.player, mc.player.getEyePosition(),
                                        mc.player.getLookAngle()))) {
                    CleaveIndicator.hide(); // no room to stand over there: no cast
                } else {
                    // The skill goes where the player is looking now: no turning until it is over
                    lockYaw = mc.player.getYRot();
                    lockPitch = mc.player.getXRot();
                    lockTicks = CONFIRM_TICKS + aim.castTicks;
                    aim.confirmTicks = CONFIRM_TICKS;
                    if (aim == DOOMFALL_AIM) {
                        moveLock = true; // the leap stops the walking and jumping too
                        doomTarget = DoomfallTargeting.isActive() ? DoomfallTargeting.pick(mc, 1.0F)
                                : DoomfallSkill.computeDestination(mc.level, mc.player,
                                        mc.player.getEyePosition(), mc.player.getLookAngle());
                        CleaveIndicator.confirm(aim.kind, lockYaw, doomTarget);
                    } else {
                        CleaveIndicator.confirm(aim.kind, lockYaw);
                    }
                }
            }
        }
        aim.wasDown = down;
    }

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

    /** Puts the locked direction back (same mechanism as the Sun's Bow camera lock of valor_weapons). */
    private static void restoreRotation(Minecraft mc) {
        if (lockTicks <= 0 || mc.player == null) return;
        mc.player.setYRot(lockYaw);
        mc.player.setXRot(lockPitch);
        mc.player.yRotO = lockYaw;
        mc.player.xRotO = lockPitch;
        mc.player.yHeadRot = lockYaw;
        mc.player.yHeadRotO = lockYaw;
        mc.player.yBodyRot = lockYaw; // the model does not turn either (walking would turn the body)
        mc.player.yBodyRotO = lockYaw;
    }

    /** The attack key (left click) is not read by the game during a cast: its clicks are eaten and it is released. */
    private static void blockAttackKey(Minecraft mc) {
        if (DoomfallTargeting.isActive()) {
            DoomfallTargeting.keepMouseFree(mc);
            while (mc.options.keyUse.consumeClick()) {
                // no using items with the mouse while the target is chosen
            }
        } else if (lockTicks <= 0) {
            return;
        }
        while (mc.options.keyAttack.consumeClick()) {
            // eaten: neither vanilla nor Better Combat sees the click
        }
        mc.options.keyAttack.setDown(false);
    }

    /** Every frame, before the game turns the player with the mouse: the mouse movement is thrown away. */
    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            restoreRotation(Minecraft.getInstance());
            DoomfallTargeting.faceCursor(Minecraft.getInstance());
            blockAttackKey(Minecraft.getInstance());
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
        ClientSkillState.reset();
        lockTicks = 0;
        moveLock = false;
        doomTarget = null;
    }

    @SubscribeEvent
    public static void onLoggingIn(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn event) {
        ClientSkillState.reset();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            lockTicks = 0;
            moveLock = false;
            CLEAVE_AIM.reset();
            DOOMFALL_AIM.reset();
            SOULEATER_AIM.reset();
            doomTarget = null;
            DoomfallTargeting.sync(mc, false);
            CleaveIndicator.hide();
            return;
        }
        if (event.phase == TickEvent.Phase.START) {
            blockAttackKey(mc); // before the game reads the keys of this tick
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
        restoreRotation(mc);
        blockAttackKey(mc);

        tickAim(mc, CLEAVE_AIM);
        tickAim(mc, DOOMFALL_AIM);
        DoomfallTargeting.sync(mc, DOOMFALL_AIM.aiming);
        DoomfallTargeting.faceCursor(mc);
        tickAim(mc, SOULEATER_AIM);
        // The upgrade key only works in the inventory (see InventoryUpgradeKey): drain the presses made in the game
        while (SkillKeys.UPGRADE.consumeClick()) {
        }
    }

    /** The camera of the player cannot be turned during the cast: take the difference to the locked view off the angles. */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (lockTicks <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        float partial = (float) event.getPartialTick();
        float yawDiff = net.minecraft.util.Mth.wrapDegrees(mc.player.getViewYRot(partial) - lockYaw);
        float pitchDiff = mc.player.getViewXRot(partial) - lockPitch;
        event.setYaw(event.getYaw() - yawDiff);
        event.setPitch(event.getPitch() + (mc.options.getCameraType().isMirrored() ? pitchDiff : -pitchDiff));
    }

    /** No normal attacks while a skill is being cast (same as the Sun's Bow burst). */
    @SubscribeEvent
    public static void onInteraction(net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered event) {
        if (lockTicks > 0 && event.isAttack()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }
}

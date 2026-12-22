package com.valorcns.client;

import com.valorcns.ValorCnsMod;
import com.valorcns.item.ThunderLordFistItem;
import com.valorcns.network.ModNetwork;
import com.valorcns.network.ThunderstepActionPacket;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Reads the Thunderstep key while the fist is in the main hand (the upgrade screen opens with the K key, see SkillClientEvents). */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ThunderstepClientEvents {
    private ThunderstepClientEvents() {
    }

    /** Ticks left of the cast animation of Thunderstep: no basic attack (the click is eaten, like the Demon's skills). */
    private static int attackLockTicks = 0;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            if (attackLockTicks > 0 || ClientThunderstepState.ultPhase != 0) {
                // before the game reads the keys of this tick: neither vanilla nor Better Combat sees the click
                Minecraft mc = Minecraft.getInstance();
                while (mc.options.keyAttack.consumeClick()) {
                    // eaten
                }
                mc.options.keyAttack.setDown(false);
            }
            return;
        }
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        // The cooldowns of the HUD are measured in client ticks: they must stand still while the game is paused (the server
        // does not tick then), otherwise they run on and jump back to the server's value when the game continues.
        if (!mc.isPaused()) ClientThunderstepState.clientTicks++;
        if (attackLockTicks > 0 && !mc.isPaused()) attackLockTicks--;

        controlGathering(mc);
        boolean canUse = mc.player != null && mc.screen == null
                && mc.player.getMainHandItem().getItem() instanceof ThunderLordFistItem;

        // Always drain the clicks, so they do not pile up while the key cannot be used.
        while (SkillKeys.SKILL.consumeClick()) {
            if (canUse && ClientThunderstepState.ultPhase == 0 && !blocked(mc, ClientThunderstepState.remainingTicks(0.0F) > 0.0F)) {
                // The dash follows the movement keys (W/A/S/D); none held = forward.
                ModNetwork.CHANNEL.sendToServer(new ThunderstepActionPacket(ThunderstepActionPacket.CAST,
                        mc.player.input.forwardImpulse, mc.player.input.leftImpulse));
                attackLockTicks = com.valorcns.skill.ThunderstepSkill.ATTACK_LOCK_TICKS;
            }
        }
        while (SkillKeys.SOULEATER.consumeClick()) {
            if (canUse && ClientThunderstepState.ultPhase == 0 && !blocked(mc, ClientThunderstepState.blastRemainingTicks(0.0F) > 0.0F)) {
                ModNetwork.CHANNEL.sendToServer(new ThunderstepActionPacket(ThunderstepActionPacket.CAST_BLAST));
            }
        }

        // The ultimate key is shared with the other weapons: only read it with the fist in hand
        if (mc.player != null && mc.player.getMainHandItem().getItem() instanceof ThunderLordFistItem) {
            while (SkillKeys.ULTIMATE.consumeClick()) {
                if (canUse && ClientThunderstepState.ultPhase == 0
                        && !blocked(mc, ClientThunderstepState.ultRemainingTicks(0.0F) > 0.0F, false)) {
                    ModNetwork.CHANNEL.sendToServer(new ThunderstepActionPacket(ThunderstepActionPacket.CAST_ULTIMATE));
                }
            }
        }
    }

    /**
     * Gathering Thunder: the server says which phase the sequence is in; the client moves the player vertically (it is
     * the client that moves the player): up while rising, held in the air while the bolts strike, down for the slam.
     */
    private static void controlGathering(Minecraft mc) {
        int phase = ClientThunderstepState.ultPhase;
        if (phase == 0 || mc.player == null || mc.player.isSpectator()) return;
        double vy = phase == 1 ? com.valorcns.skill.GatheringThunderSkill.ASCEND_SPEED : (phase == 2 ? 0.0D : -4.0D); // instant slam
        net.minecraft.world.phys.Vec3 v = mc.player.getDeltaMovement();
        mc.player.setDeltaMovement(v.x, vy, v.z);
        mc.player.fallDistance = 0.0F;
    }

    /** The skill cannot be used right now (stunned / on cooldown): shows why on the action bar. */
    private static boolean blocked(Minecraft mc, boolean onCooldown) {
        return blocked(mc, onCooldown, true);
    }

    /** {@code freeCastSkips}: a free cast (6 thunder marks) ignores the cooldown; the ultimate has no free cast. */
    private static boolean blocked(Minecraft mc, boolean onCooldown, boolean freeCastSkips) {
        if (com.valorcns.effect.AirborneEvents.isStunned(mc.player)) {
            mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.translatable("message.valor_cns.stunned").withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(0xFC5454)).withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(0xFC5454)), false);
            return true;
        }
        if (com.valorcns.effect.AirborneEvents.isAirborne(mc.player)) {
            return true;
        }
        if (onCooldown && !(freeCastSkips && ClientThunderstepState.hasFreeCast)) {
            mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.translatable("message.valor_cns.skill_cooldown").withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(0xFC5454)).withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(0xFC5454)), false);
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onInteraction(net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered event) {
        if ((attackLockTicks > 0 || ClientThunderstepState.ultPhase != 0) && event.isAttack()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientThunderstepState.reset();
        attackLockTicks = 0;
    }
}

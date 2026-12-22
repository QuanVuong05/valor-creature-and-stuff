package com.valorcns.client;

import com.valorcns.ValorCnsMod;
import com.valorcns.item.SunBowItem;
import com.valorcns.item.ThunderLordFistItem;
import com.valorcns.network.FistSwingPacket;
import com.valorcns.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Tells the server every tick the attack key is held with Thunder Lord's Fist or Sun's Bow (Better Combat does not report swings in the air). */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class FistInput {
    private static boolean lockedUntilRelease = false;

    private FistInput() {
    }

    /** The block under the crosshair breaks instantly (destroy time 0): tall grass, flowers, ... */
    private static boolean instantBreak(Minecraft mc) {
        if (mc.level == null || !(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        return mc.level.getBlockState(hit.getBlockPos()).getDestroySpeed(mc.level, hit.getBlockPos()) == 0.0F;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || mc.screen != null || !mc.mouseHandler.isMouseGrabbed()) return;
        var held = player.getMainHandItem().getItem();
        if (!(held instanceof ThunderLordFistItem || held instanceof SunBowItem) || !mc.options.keyAttack.isDown()
                || ClientSunBowData.lockActive) { // no normal attacks during the arrow burst of Sun's Bow
            lockedUntilRelease = false;
            return;
        }
        // The key is held: once it is used on a block (mining) it stays a mining click until it is released
        // (grass, flowers and the like break at once: that is not mining, the fist still shoots)
        if (!instantBreak(mc) && ((mc.gameMode != null && mc.gameMode.isDestroying())
                || (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK))) {
            lockedUntilRelease = true;
        }
        if (lockedUntilRelease) return;
        ModNetwork.CHANNEL.sendToServer(new FistSwingPacket());
    }
}

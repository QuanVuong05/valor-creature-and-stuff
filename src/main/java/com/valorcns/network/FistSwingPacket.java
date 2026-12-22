package com.valorcns.network;

import com.valorcns.skill.FistCombat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: the attack key is held while Thunder Lord's Fist or Sun's Bow is in the main hand. No payload. */
public class FistSwingPacket {
    public static void encode(FistSwingPacket message, FriendlyByteBuf buffer) {
    }

    public static FistSwingPacket decode(FriendlyByteBuf buffer) {
        return new FistSwingPacket();
    }

    public static void handle(FistSwingPacket message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            if (player.getMainHandItem().getItem() instanceof com.valorcns.item.SunBowItem) {
                com.valorcns.skill.SunBowCombat.requestShot(player);
            } else {
                FistCombat.requestShot(player);
            }
        });
        ctx.setPacketHandled(true);
    }
}

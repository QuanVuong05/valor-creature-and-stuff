package com.valorcns.items.network;

import com.valorcns.items.client.SickleHud;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Server -> client: stacks of Bide (Orb of the Magi) for the HUD. */
public record BideStatePacket(int stacks) {
    public static void encode(BideStatePacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.stacks);
    }

    public static BideStatePacket decode(FriendlyByteBuf buf) {
        return new BideStatePacket(buf.readVarInt());
    }

    public static void handle(BideStatePacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> SickleHud.updateBide(p.stacks)));
        ctx.get().setPacketHandled(true);
    }
}

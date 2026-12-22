package com.valorcns.items.network;

import com.valorcns.items.client.SickleHud;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Server -> client: stacks of Extermination and the ticks they have left (out of total). */
public record ExterminationStatePacket(int stacks, int ticksLeft, int ticksTotal) {
    public static void encode(ExterminationStatePacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.stacks);
        buf.writeVarInt(p.ticksLeft);
        buf.writeVarInt(p.ticksTotal);
    }

    public static ExterminationStatePacket decode(FriendlyByteBuf buf) {
        return new ExterminationStatePacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(ExterminationStatePacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> SickleHud.updateExtermination(p.stacks, p.ticksLeft, p.ticksTotal)));
        ctx.get().setPacketHandled(true);
    }
}

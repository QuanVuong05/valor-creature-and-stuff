package com.valorcns.network;

import com.valorcns.client.ClientSkillState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: the Demon State (on or off, and the ticks left) of the entity with this id (so the other players see the effect too). */
public class DemonStatePacket {
    private final int a;
    private final boolean b;
    private final int ticks;

    public DemonStatePacket(int a, boolean b, int ticks) {
        this.a = a;
        this.b = b;
        this.ticks = ticks;
    }

    public static void encode(DemonStatePacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.a);
        buf.writeBoolean(msg.b);
        buf.writeVarInt(msg.ticks);
    }

    public static DemonStatePacket decode(FriendlyByteBuf buf) {
        return new DemonStatePacket(buf.readInt(), buf.readBoolean(), buf.readVarInt());
    }

    public static void handle(DemonStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSkillState.setDemonState(msg.a, msg.b, msg.ticks)));
        context.setPacketHandled(true);
    }
}

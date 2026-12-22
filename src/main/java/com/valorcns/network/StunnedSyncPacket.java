package com.valorcns.network;

import com.valorcns.client.ClientStunnedState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server -> the players that see the entity: it is stunned for the given ticks (0 = no longer). The game only tells a
 * client about the effects of its own player, so the particle over the head of the other entities needs this.
 */
public class StunnedSyncPacket {
    private final int entityId;
    private final int durationTicks;

    public StunnedSyncPacket(int entityId, int durationTicks) {
        this.entityId = entityId;
        this.durationTicks = durationTicks;
    }

    public static void encode(StunnedSyncPacket message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.entityId);
        buffer.writeVarInt(message.durationTicks);
    }

    public static StunnedSyncPacket decode(FriendlyByteBuf buffer) {
        return new StunnedSyncPacket(buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(StunnedSyncPacket message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> ClientStunnedState.set(message.entityId, message.durationTicks)));
        ctx.setPacketHandled(true);
    }
}

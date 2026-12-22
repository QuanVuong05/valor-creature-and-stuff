package com.valorcns.network;

import com.valorcns.client.ClientSunBowData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: how many Infinite Arrow stacks the player has (for the HUD). */
public class ArrowStackSyncMessage {
    private final int stacks;
    /** Ticks left before the stacks run out. */
    private final int remainingTicks;

    public ArrowStackSyncMessage(int stacks, int remainingTicks) {
        this.stacks = stacks;
        this.remainingTicks = remainingTicks;
    }

    public static void encode(ArrowStackSyncMessage message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.stacks);
        buffer.writeVarInt(message.remainingTicks);
    }

    public static ArrowStackSyncMessage decode(FriendlyByteBuf buffer) {
        return new ArrowStackSyncMessage(buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(ArrowStackSyncMessage message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            ClientSunBowData.stacks = message.stacks;
            ClientSunBowData.stacksExpireMillis = System.currentTimeMillis() + message.remainingTicks * 50L;
        });
        ctx.setPacketHandled(true);
    }
}

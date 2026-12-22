package com.valorcns.items.network;

import com.valorcns.items.client.ArmorReductionOverlay;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Server -> every client that sees the entity: it has Armor Reduction of that level for that many ticks. */
public record ArmorReductionPacket(int entityId, int level, int ticks) {
    public static void encode(ArmorReductionPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.entityId);
        buf.writeVarInt(p.level);
        buf.writeVarInt(p.ticks);
    }

    public static ArmorReductionPacket decode(FriendlyByteBuf buf) {
        return new ArmorReductionPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(ArmorReductionPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ArmorReductionOverlay.mark(p.entityId, p.level, p.ticks)));
        ctx.get().setPacketHandled(true);
    }
}

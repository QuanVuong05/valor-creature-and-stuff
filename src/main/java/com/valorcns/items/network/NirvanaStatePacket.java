package com.valorcns.items.network;

import com.valorcns.items.client.SickleHud;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Server -> client: the cooldown of Nirvana, in ticks (left, total). */
public record NirvanaStatePacket(int cooldownLeft, int cooldownTotal) {
    public static void encode(NirvanaStatePacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.cooldownLeft);
        buf.writeVarInt(p.cooldownTotal);
    }

    public static NirvanaStatePacket decode(FriendlyByteBuf buf) {
        return new NirvanaStatePacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(NirvanaStatePacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> SickleHud.updateNirvana(p.cooldownLeft, p.cooldownTotal)));
        ctx.get().setPacketHandled(true);
    }
}

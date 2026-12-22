package com.valorcns.network;

import com.valorcns.client.DoomfallWarnings;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> clients near the landing spot of a Doomfall: show the warning (base and growing ring) on the ground. */
public class DoomfallWarningPacket {
    /** Colour of the Doomfall warning. */
    public static final int DEFAULT_COLOR = 0xFB6A59;
    /** Colour of the ultimate warning of the Bolt Baron / Gathering Thunder. */
    public static final int THUNDER_COLOR = 0x395688;

    private final double x;
    private final double y;
    private final double z;
    private final float radius;
    private final int ticks;
    /** Entity the warning follows (the circle moves with it), -1 = a fixed place. */
    private final int followId;
    private final int rgb;

    public DoomfallWarningPacket(double x, double y, double z, float radius, int ticks) {
        this(x, y, z, radius, ticks, -1);
    }

    public DoomfallWarningPacket(double x, double y, double z, float radius, int ticks, int followId) {
        this(x, y, z, radius, ticks, followId, DEFAULT_COLOR);
    }

    /** {@code rgb}: colour of the warning, 0xRRGGBB. */
    public DoomfallWarningPacket(double x, double y, double z, float radius, int ticks, int followId, int rgb) {
        this.rgb = rgb;
        this.followId = followId;
        this.x = x;
        this.y = y;
        this.z = z;
        this.radius = radius;
        this.ticks = ticks;
    }

    public static void encode(DoomfallWarningPacket message, FriendlyByteBuf buffer) {
        buffer.writeDouble(message.x);
        buffer.writeDouble(message.y);
        buffer.writeDouble(message.z);
        buffer.writeFloat(message.radius);
        buffer.writeVarInt(message.ticks);
        buffer.writeInt(message.followId);
        buffer.writeInt(message.rgb);
    }

    public static DoomfallWarningPacket decode(FriendlyByteBuf buffer) {
        return new DoomfallWarningPacket(buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                buffer.readFloat(), buffer.readVarInt(), buffer.readInt(), buffer.readInt());
    }

    public static void handle(DoomfallWarningPacket message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> DoomfallWarnings.add(message.x, message.y, message.z, message.radius, message.ticks, message.followId, message.rgb)));
        ctx.setPacketHandled(true);
    }
}

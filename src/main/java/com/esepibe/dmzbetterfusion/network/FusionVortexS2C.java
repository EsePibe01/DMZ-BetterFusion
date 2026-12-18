package com.esepibe.dmzbetterfusion.network;

import com.esepibe.dmzbetterfusion.client.ClientFusionVortexRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public final class FusionVortexS2C {
    public static final byte STYLE_METAMORU = 0;
    public static final byte STYLE_POTHARA_GOOD = 1;
    public static final byte STYLE_POTHARA_EVIL = 2;
    public static final byte STYLE_BEETLE = 3;

    private final double x;
    private final double y;
    private final double z;
    private final int leaderEntityId;
    private final int durationTicks;
    private final byte style;

    public FusionVortexS2C(double x, double y, double z, int leaderEntityId, int durationTicks, byte style) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.leaderEntityId = leaderEntityId;
        this.durationTicks = durationTicks;
        this.style = style;
    }

    public static void encode(FusionVortexS2C msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
        buf.writeVarInt(msg.leaderEntityId);
        buf.writeVarInt(msg.durationTicks);
        buf.writeByte(msg.style);
    }

    public static FusionVortexS2C decode(FriendlyByteBuf buf) {
        double x = buf.readDouble();
        double y = buf.readDouble();
        double z = buf.readDouble();
        int entityId = buf.readVarInt();
        int duration = Math.max(10, Math.min(120, buf.readVarInt()));
        byte style = buf.readByte();
        if (style < 0 || style > 3) style = STYLE_METAMORU;
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
            return new FusionVortexS2C(0.0, 0.0, 0.0, -1, 0, STYLE_METAMORU);
        }
        return new FusionVortexS2C(x, y, z, entityId, duration, style);
    }

    public static void handle(FusionVortexS2C msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        if (msg.durationTicks > 0) {
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> ClientFusionVortexRenderer.spawn(msg.x, msg.y, msg.z, msg.leaderEntityId, msg.durationTicks, msg.style)));
        }
        ctx.setPacketHandled(true);
    }
}

package com.esepibe.dmzbetterfusion.network;

import com.esepibe.dmzbetterfusion.client.ClientFusionImpactFrameRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public final class FusionImpactFrameS2C {
    private final byte style;
    private final int durationTicks;

    public FusionImpactFrameS2C(byte style, int durationTicks) {
        this.style = style;
        this.durationTicks = durationTicks;
    }

    public static void encode(FusionImpactFrameS2C msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.style);
        buf.writeInt(msg.durationTicks);
    }

    public static FusionImpactFrameS2C decode(FriendlyByteBuf buf) {
        return new FusionImpactFrameS2C(buf.readByte(), buf.readInt());
    }

    public static void handle(FusionImpactFrameS2C msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () ->
                () -> ClientFusionImpactFrameRenderer.trigger(msg.style, msg.durationTicks)));
        ctx.setPacketHandled(true);
    }
}

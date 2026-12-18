package com.esepibe.dmzbetterfusion.network;

import com.esepibe.dmzbetterfusion.client.ClientFusionCameraFx;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public final class FusionSpectacleS2C {
    private final int shakeTicks;
    private final int fovTicks;
    private final float intensity;

    public FusionSpectacleS2C(int shakeTicks, int fovTicks, float intensity) {
        this.shakeTicks = shakeTicks;
        this.fovTicks = fovTicks;
        this.intensity = intensity;
    }

    public static void encode(FusionSpectacleS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.shakeTicks);
        buf.writeVarInt(msg.fovTicks);
        buf.writeFloat(msg.intensity);
    }

    public static FusionSpectacleS2C decode(FriendlyByteBuf buf) {
        int s = Math.max(0, Math.min(60, buf.readVarInt()));
        int f = Math.max(0, Math.min(60, buf.readVarInt()));
        float inten = Math.max(0.0f, Math.min(3.0f, buf.readFloat()));
        return new FusionSpectacleS2C(s, f, inten);
    }

    public static void handle(FusionSpectacleS2C msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientFusionCameraFx.trigger(msg.shakeTicks, msg.fovTicks, msg.intensity)));
        ctx.setPacketHandled(true);
    }
}

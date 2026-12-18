package com.esepibe.dmzbetterfusion.network;

import com.esepibe.dmzbetterfusion.DmzBetterFusionMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class BetterFusionNetwork {
    private static final String PROTOCOL = "5";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DmzBetterFusionMod.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    private static boolean registered = false;

    private BetterFusionNetwork() {}

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.registerMessage(
                0,
                FusionSpectacleS2C.class,
                FusionSpectacleS2C::encode,
                FusionSpectacleS2C::decode,
                FusionSpectacleS2C::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        CHANNEL.registerMessage(
                1,
                FusionVortexS2C.class,
                FusionVortexS2C::encode,
                FusionVortexS2C::decode,
                FusionVortexS2C::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        CHANNEL.registerMessage(
                2,
                FusionImpactFrameS2C.class,
                FusionImpactFrameS2C::encode,
                FusionImpactFrameS2C::decode,
                FusionImpactFrameS2C::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
    }

    public static void sendToPlayer(ServerPlayer player, Object packet) {
        if (player == null || packet == null || player.connection == null || player.isRemoved()) return;
        try {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
        } catch (Throwable ignored) {
        }
    }
}

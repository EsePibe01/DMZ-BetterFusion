package com.esepibe.dmzbetterfusion.command;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Status;
import com.esepibe.dmzbetterfusion.config.BetterFusionConfig;
import com.esepibe.dmzbetterfusion.data.MetamoruArmorManager;
import com.esepibe.dmzbetterfusion.event.BetterFusionVfxManager;
import com.esepibe.dmzbetterfusion.event.FormPowerFusionDrainHandler;
import com.esepibe.dmzbetterfusion.network.FusionVortexS2C;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class BetterFusionCommands {
    private BetterFusionCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("betterfusion")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("status")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
                            if (data == null || data.getStatus() == null || !data.getStatus().isFused()) {
                                ctx.getSource().sendSuccess(() -> Component.literal("No estas fusionado actualmente."), false);
                                return 1;
                            }
                            Status st = data.getStatus();
                            int sec = st.getFusionTimer() / 20;
                            int min = sec / 60;
                            int remSec = sec % 60;
                            double rate = FormPowerFusionDrainHandler.getDrainRateFor(data) * BetterFusionConfig.FORM_POWER_DRAIN_MULTIPLIER.get() * FormPowerFusionDrainHandler.getFusionTypeDrainFactor(st.getFusionType());
                            double totalSpeed = 1.0 + rate;
                            String msg = String.format("Fusion [%s] | Restante: %02d:%02d | Velocidad de desgaste: %.2fx",
                                    st.getFusionType(), min, remSec, totalSpeed);
                            ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                            return 1;
                        }))
                .then(Commands.literal("testfx")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            BetterFusionVfxManager.startSpectacle(player, null, FusionVortexS2C.STYLE_METAMORU);
                            ctx.getSource().sendSuccess(() -> Component.literal("Espectaculo Metamoru (Broly) activado."), false);
                            return 1;
                        })
                        .then(Commands.literal("metamoru")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    BetterFusionVfxManager.startSpectacle(player, null, FusionVortexS2C.STYLE_METAMORU);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Espectaculo Metamoru (Broly) activado."), false);
                                    return 1;
                                }))
                        .then(Commands.literal("pothara_good")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    BetterFusionVfxManager.startSpectacle(player, null, FusionVortexS2C.STYLE_POTHARA_GOOD);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Espectaculo Pothara (Vegetto) activado."), false);
                                    return 1;
                                }))
                        .then(Commands.literal("pothara_evil")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    BetterFusionVfxManager.startSpectacle(player, null, FusionVortexS2C.STYLE_POTHARA_EVIL);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Espectaculo Pothara (Zamasu Fusion) activado."), false);
                                    return 1;
                                }))
                        .then(Commands.literal("beetle")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    BetterFusionVfxManager.startSpectacle(player, null, FusionVortexS2C.STYLE_BEETLE);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Espectaculo Beetle (Daima) activado."), false);
                                    return 1;
                                })))
                .then(Commands.literal("preview")
                        .then(Commands.literal("metamoru")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    BetterFusionVfxManager.startArmorPreview(player, MetamoruArmorManager.FusionArmorSet.METAMORU, FusionVortexS2C.STYLE_METAMORU);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Preview completo Metamoru (silueta + armadura Gogeta, 4.5s)."), false);
                                    return 1;
                                }))
                        .then(Commands.literal("pothara_good")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    BetterFusionVfxManager.startArmorPreview(player, MetamoruArmorManager.FusionArmorSet.VEGETTO, FusionVortexS2C.STYLE_POTHARA_GOOD);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Preview completo Pothara Bueno (silueta + armadura Vegetto, 4.5s)."), false);
                                    return 1;
                                }))
                        .then(Commands.literal("pothara_evil")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    BetterFusionVfxManager.startArmorPreview(player, MetamoruArmorManager.FusionArmorSet.FUSION_ZAMASU, FusionVortexS2C.STYLE_POTHARA_EVIL);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Preview completo Pothara Malo (silueta + armadura Zamasu Fusion, 4.5s)."), false);
                                    return 1;
                                }))
                        .then(Commands.literal("beetle")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    BetterFusionVfxManager.startArmorPreview(player, null, FusionVortexS2C.STYLE_BEETLE);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Preview completo Beetle (Daima, 4.5s)."), false);
                                    return 1;
                                })))
                .then(Commands.literal("restore")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            MetamoruArmorManager.restoreOriginalArmor(player);
                            ctx.getSource().sendSuccess(() -> Component.literal("Armadura original restaurada."), false);
                            return 1;
                        })
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                    MetamoruArmorManager.restoreOriginalArmor(target);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Armadura restaurada para " + target.getGameProfile().getName() + "."), true);
                                    return 1;
                                }))));
    }
}

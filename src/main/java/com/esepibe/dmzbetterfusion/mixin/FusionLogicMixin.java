package com.esepibe.dmzbetterfusion.mixin;

import com.dragonminez.common.stats.StatsData;
import com.dragonminez.server.util.FusionLogic;
import com.esepibe.dmzbetterfusion.data.MetamoruArmorManager;
import com.esepibe.dmzbetterfusion.event.BetterFusionVfxManager;
import com.esepibe.dmzbetterfusion.network.FusionVortexS2C;
import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(value = FusionLogic.class, remap = false)
public abstract class FusionLogicMixin {

    private static final Logger LOGGER = LogUtils.getLogger();

    @Inject(method = "applyFusion", at = @At("TAIL"), remap = false)
    private static void dmzBetterFusion$onApplyFusion(
            ServerPlayer leader,
            ServerPlayer partner,
            StatsData leaderData,
            StatsData partnerData,
            String fusionType,
            int durationTicks,
            int cooldownTicks,
            CallbackInfo ci
    ) {
        try {
            if (leader == null) return;

            BetterFusionVfxManager.scheduleFullVitalsRestore(leader);
            if (partner != null) {
                BetterFusionVfxManager.scheduleFullVitalsRestore(partner);
            }

            MetamoruArmorManager.FusionArmorSet armorSet = MetamoruArmorManager.resolveArmorSet(fusionType, leaderData, partnerData);
            if (armorSet != null) {
                MetamoruArmorManager.equipTemporaryArmor(leader, armorSet);
            }

            byte vfxStyle = FusionVortexS2C.STYLE_METAMORU;
            if ("POTHALA".equalsIgnoreCase(fusionType)) {
                boolean evil = MetamoruArmorManager.isDominantAlignmentEvil(leaderData, partnerData);
                vfxStyle = evil ? FusionVortexS2C.STYLE_POTHARA_EVIL : FusionVortexS2C.STYLE_POTHARA_GOOD;
            } else if ("BEETLE".equalsIgnoreCase(fusionType)) {
                vfxStyle = FusionVortexS2C.STYLE_BEETLE;
            }
            BetterFusionVfxManager.startSpectacle(leader, partner, vfxStyle);
        } catch (Throwable t) {
            LOGGER.warn("[DMZBetterFusion] Error in onApplyFusion: {}", t.getMessage());
        }
    }

    @Inject(method = "endFusion", at = @At("HEAD"), remap = false)
    private static void dmzBetterFusion$onEndFusionHead(
            ServerPlayer player,
            StatsData data,
            boolean forcedByDeath,
            CallbackInfo ci
    ) {
        try {
            if (player == null) return;
            if (!forcedByDeath && data != null && data.getStatus() != null && data.getStatus().isFused()) {
                BetterFusionVfxManager.spawnDefusionBurst(player);
            }
            if (MetamoruArmorManager.hasSavedArmor(player)) {
                MetamoruArmorManager.restoreOriginalArmor(player);
            }
            if (data != null && data.getStatus() != null) {
                UUID partnerUUID = data.getStatus().getFusionPartnerUUID();
                if (partnerUUID != null && player.getServer() != null) {
                    ServerPlayer other = player.getServer().getPlayerList().getPlayer(partnerUUID);
                    if (other != null && MetamoruArmorManager.hasSavedArmor(other)) {
                        MetamoruArmorManager.restoreOriginalArmor(other);
                    }
                }
            }
        } catch (Throwable t) {
            LOGGER.warn("[DMZBetterFusion] Error in onEndFusionHead: {}", t.getMessage());
        }
    }
}

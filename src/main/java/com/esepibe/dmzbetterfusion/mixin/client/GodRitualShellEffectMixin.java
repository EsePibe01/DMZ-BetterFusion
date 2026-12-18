package com.esepibe.dmzbetterfusion.mixin.client;

import com.dragonminez.client.render.effects.GodRitualShellEffect;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.util.GodRitualHelper;
import com.esepibe.dmzbetterfusion.client.ClientFusionVortexRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GodRitualShellEffect.class, remap = false)
public abstract class GodRitualShellEffectMixin {

    @Unique
    private static int dmzBetterFusion$currentPlayerId = -1;

    @Unique
    private static float dmzBetterFusion$currentPartialTick = 0.0f;

    @Inject(method = "wrap", at = @At("HEAD"), remap = false)
    private static void dmzBetterFusion$captureWrapContext(
            Player player,
            StatsData stats,
            MultiBufferSource source,
            float partialTick,
            CallbackInfoReturnable<MultiBufferSource> cir
    ) {
        dmzBetterFusion$currentPlayerId = player != null ? player.getId() : -1;
        dmzBetterFusion$currentPartialTick = partialTick;
    }

    @Redirect(
            method = "wrap",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/dragonminez/common/util/GodRitualHelper;shellAlpha(Lcom/dragonminez/common/stats/StatsData;D)F"
            ),
            remap = false
    )
    private static float dmzBetterFusion$overrideSilhouetteAlpha(StatsData stats, double time) {
        float baseAlpha = GodRitualHelper.shellAlpha(stats, time);
        if (dmzBetterFusion$currentPlayerId < 0) return baseAlpha;
        float fusionAlpha = ClientFusionVortexRenderer.getSilhouetteAlpha(
                dmzBetterFusion$currentPlayerId,
                dmzBetterFusion$currentPartialTick
        );
        return Math.max(baseAlpha, fusionAlpha);
    }

    @Redirect(
            method = "onRenderLevelStage",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/dragonminez/common/util/GodRitualHelper;shellColor()[F"
            ),
            remap = false
    )
    private static float[] dmzBetterFusion$overrideSilhouetteColor() {
        float[] fusionColor = dmzBetterFusion$currentPlayerId >= 0
                ? ClientFusionVortexRenderer.getSilhouetteColorForEntity(dmzBetterFusion$currentPlayerId)
                : ClientFusionVortexRenderer.getActiveSilhouetteColor();
        return fusionColor != null ? fusionColor : GodRitualHelper.shellColor();
    }
}

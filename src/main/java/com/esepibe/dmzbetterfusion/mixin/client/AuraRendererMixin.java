package com.esepibe.dmzbetterfusion.mixin.client;

import com.dragonminez.client.render.effects.AuraRenderer;
import com.esepibe.dmzbetterfusion.config.BetterFusionConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AuraRenderer.class, remap = false)
public abstract class AuraRendererMixin {

    @Inject(method = "processFusionFlashes", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dmzBetterFusion$cancelBaseFusionFlash(
            Minecraft mc,
            long gameTime,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource.BufferSource bufferSource,
            CallbackInfo ci
    ) {
        if (BetterFusionConfig.DISABLE_BASE_FUSION_FLASH.get()) {
            ci.cancel();
        }
    }
}

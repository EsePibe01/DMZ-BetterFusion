package com.esepibe.dmzbetterfusion.mixin.client;

import com.esepibe.dmzbetterfusion.client.ClientFusionVortexRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EntityRenderDispatcher.class, remap = false)
public abstract class EntityRenderDispatcherMixin {

    @Inject(method = "render", at = @At("RETURN"), remap = false)
    private <E extends Entity> void dmzBetterFusion$renderLuminousSilhouetteOverlay(
            E entity,
            double x,
            double y,
            double z,
            float yaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            CallbackInfo ci
    ) {
        if (!(entity instanceof Player player)) return;
        float silAlpha = ClientFusionVortexRenderer.getSilhouetteAlpha(player.getId(), partialTick);
        if (silAlpha <= 0.01f) return;
        float[] col = ClientFusionVortexRenderer.getSilhouetteColorForEntity(player.getId());
        if (col == null) return;

        try {
            if (bufferSource instanceof MultiBufferSource.BufferSource bs) {
                ResourceLocation skinTex = (player instanceof AbstractClientPlayer clientPlayer)
                        ? clientPlayer.getSkinTextureLocation()
                        : DefaultPlayerSkin.getDefaultSkin(player.getUUID());
                RenderType rt = RenderType.entityTranslucent(skinTex);
                VertexConsumer vc = bs.getBuffer(rt);
                poseStack.pushPose();
                poseStack.translate(x, y, z);
                float h = player.getBbHeight() > 0 ? player.getBbHeight() : 1.8f;
                float r = (player.getBbWidth() > 0 ? player.getBbWidth() : 0.6f) * 0.56f;
                float a = silAlpha * 0.48f;
                renderContouredBodyGlow(vc, poseStack.last().pose(), r, h, col, a);
                poseStack.popPose();
                bs.endBatch(rt);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void renderContouredBodyGlow(
            VertexConsumer vc,
            Matrix4f mat,
            float baseR,
            float height,
            float[] col,
            float alpha
    ) {
        int sides = 12;
        int tiers = 6;
        for (int t = 0; t < tiers; t++) {
            float f0 = (float) t / tiers;
            float f1 = (float) (t + 1) / tiers;
            float y0 = f0 * height;
            float y1 = f1 * height;
            float r0 = baseR * (0.78f + 0.28f * (float) Math.sin(f0 * Math.PI));
            float r1 = baseR * (0.78f + 0.28f * (float) Math.sin(f1 * Math.PI));
            float a0 = alpha * (0.35f + 0.65f * (float) Math.sin(f0 * Math.PI));
            float a1 = alpha * (0.35f + 0.65f * (float) Math.sin(f1 * Math.PI));

            for (int i = 0; i < sides; i++) {
                double ang0 = (2.0 * Math.PI * i) / sides;
                double ang1 = (2.0 * Math.PI * (i + 1)) / sides;
                float c0 = (float) Math.cos(ang0), s0 = (float) Math.sin(ang0);
                float c1 = (float) Math.cos(ang1), s1 = (float) Math.sin(ang1);

                vc.vertex(mat, c0 * r0, y0, s0 * r0)
                        .color(col[0], col[1], col[2], a0)
                        .uv(0.0f, f0).overlayCoords(0).uv2(0xF000F0)
                        .normal(0.0f, 1.0f, 0.0f).endVertex();
                vc.vertex(mat, c1 * r0, y0, s1 * r0)
                        .color(col[0], col[1], col[2], a0)
                        .uv(1.0f, f0).overlayCoords(0).uv2(0xF000F0)
                        .normal(0.0f, 1.0f, 0.0f).endVertex();
                vc.vertex(mat, c1 * r1, y1, s1 * r1)
                        .color(col[0], col[1], col[2], a1)
                        .uv(1.0f, f1).overlayCoords(0).uv2(0xF000F0)
                        .normal(0.0f, 1.0f, 0.0f).endVertex();
                vc.vertex(mat, c0 * r1, y1, s1 * r1)
                        .color(col[0], col[1], col[2], a1)
                        .uv(0.0f, f1).overlayCoords(0).uv2(0xF000F0)
                        .normal(0.0f, 1.0f, 0.0f).endVertex();
            }
        }
    }
}

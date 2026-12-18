package com.esepibe.dmzbetterfusion.client;

import com.dragonminez.Reference;
import com.dragonminez.client.render.util.IrisCompat;
import com.dragonminez.client.systems.impactframes.ImpactFrame;
import com.dragonminez.client.systems.impactframes.ImpactFramesHandler;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.mixin.client.PostChainAccessor;
import com.esepibe.dmzbetterfusion.DmzBetterFusionMod;
import com.esepibe.dmzbetterfusion.config.BetterFusionConfig;
import com.esepibe.dmzbetterfusion.network.FusionVortexS2C;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.List;

@Mod.EventBusSubscriber(modid = DmzBetterFusionMod.MOD_ID, value = Dist.CLIENT)
public final class ClientFusionImpactFrameRenderer {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static int forcedRemainingTicks = 0;
    private static int triggerCooldownTicks = 0;
    private static int forcedTotalTicks = 27;
    private static float forcedThreshold = 0.60f;
    private static float forcedLerp = 0.08f;
    private static boolean forcedInvert = false;

    private static PostChain forcedPostChain = null;
    private static int lastWidth = 0;
    private static int lastHeight = 0;
    private static boolean shaderFailed = false;
    private static boolean loggedShaderWarn = false;

    private ClientFusionImpactFrameRenderer() {}

    public static void trigger(byte style, int durationTicks) {
        if (!BetterFusionConfig.ENABLE_FUSION_VFX.get()) return;
        if (triggerCooldownTicks > 0) return;
        triggerCooldownTicks = Math.max(15, durationTicks);

        float thresh = 0.60f;
        float lerp = 0.08f;
        if (style == FusionVortexS2C.STYLE_POTHARA_EVIL) {
            thresh = 0.57f;
            lerp = 0.07f;
        } else if (style == FusionVortexS2C.STYLE_POTHARA_GOOD) {
            thresh = 0.61f;
            lerp = 0.08f;
        } else if (style == FusionVortexS2C.STYLE_BEETLE) {
            thresh = 0.59f;
            lerp = 0.075f;
        } else {
            thresh = 0.55f;
            lerp = 0.07f;
        }

        int ticks = Math.max(4, Math.min(100, durationTicks));
        boolean dmzConfigEnabled = false;
        try {
            dmzConfigEnabled = ConfigManager.getUserConfig().isImpactFramesEnabled();
        } catch (Throwable t) {
            dmzConfigEnabled = false;
        }

        if (dmzConfigEnabled) {
            try {
                int seg = Math.max(1, ticks / 4);
                int rem = Math.max(1, ticks - seg * 3);
                ImpactFramesHandler.addImpactFrame(new ImpactFrame(thresh, lerp, seg, false));
                ImpactFramesHandler.addImpactFrame(new ImpactFrame(thresh + 0.08f, lerp + 0.03f, seg, true));
                ImpactFramesHandler.addImpactFrame(new ImpactFrame(thresh - 0.03f, lerp + 0.02f, seg, false));
                ImpactFramesHandler.addImpactFrame(new ImpactFrame(thresh + 0.05f, lerp + 0.02f, rem, true));
                forcedRemainingTicks = 0;
                return;
            } catch (Throwable t) {
                if (!loggedShaderWarn) {
                    loggedShaderWarn = true;
                    LOGGER.warn("[DMZBetterFusion] ImpactFramesHandler fallback triggered: {}", t.getMessage());
                }
            }
        }

        forcedThreshold = thresh;
        forcedLerp = lerp;
        forcedInvert = false;
        forcedTotalTicks = ticks;
        forcedRemainingTicks = ticks;
    }

    public static void onResourceReload() {
        closePostChain();
    }

    public static void clear() {
        forcedRemainingTicks = 0;
        triggerCooldownTicks = 0;
        closePostChain();
    }

    private static void closePostChain() {
        if (forcedPostChain != null) {
            try {
                forcedPostChain.close();
            } catch (Throwable ignored) {
            }
            forcedPostChain = null;
        }
        lastWidth = 0;
        lastHeight = 0;
        shaderFailed = false;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (forcedRemainingTicks <= 0 && triggerCooldownTicks <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        if (forcedRemainingTicks > 0) forcedRemainingTicks--;
        if (triggerCooldownTicks > 0) triggerCooldownTicks--;
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        if (forcedRemainingTicks <= 0 || shaderFailed) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        if (forcedPostChain == null) {
            try {
                ResourceLocation shaderLoc = new ResourceLocation(
                        Reference.MOD_ID, "shaders/post/impact_frame.json");
                forcedPostChain = new PostChain(
                        mc.getTextureManager(),
                        mc.getResourceManager(),
                        mc.getMainRenderTarget(),
                        shaderLoc
                );
                int w = mc.getWindow().getWidth();
                int h = mc.getWindow().getHeight();
                forcedPostChain.resize(w, h);
                lastWidth = w;
                lastHeight = h;
            } catch (Throwable t) {
                shaderFailed = true;
                forcedRemainingTicks = 0;
                if (!loggedShaderWarn) {
                    loggedShaderWarn = true;
                    LOGGER.warn("[DMZBetterFusion] Could not load fallback impact_frame shader: {}", t.getMessage());
                }
                return;
            }
        }

        int curW = mc.getWindow().getWidth();
        int curH = mc.getWindow().getHeight();
        if (curW != lastWidth || curH != lastHeight) {
            forcedPostChain.resize(curW, curH);
            lastWidth = curW;
            lastHeight = curH;
        }

        int elapsed = forcedTotalTicks - forcedRemainingTicks;
        int phaseIdx = (elapsed * 4) / Math.max(1, forcedTotalTicks);
        float activeThresh = forcedThreshold;
        boolean activeInvert = forcedInvert;
        if (phaseIdx == 1) {
            activeThresh = forcedThreshold + 0.08f;
            activeInvert = true;
        } else if (phaseIdx == 2) {
            activeThresh = Math.max(0.25f, forcedThreshold - 0.03f);
            activeInvert = false;
        } else if (phaseIdx >= 3) {
            activeThresh = forcedThreshold + 0.05f;
            activeInvert = true;
        }

        setUniform(forcedPostChain, "treshhold", activeThresh);
        setUniform(forcedPostChain, "treshholdLerp", forcedLerp);
        setUniform(forcedPostChain, "invert", activeInvert ? 1.0f : 0.0f);

        boolean iris = IrisCompat.isShaderPackInUse(mc.level.getGameTime());

        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();

        if (iris) {
            mc.getMainRenderTarget().bindWrite(false);
        }
        forcedPostChain.process(event.getPartialTick());
        mc.getMainRenderTarget().bindWrite(false);

        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
    }

    private static void setUniform(PostChain chain, String uniformName, float value) {
        try {
            List<PostPass> passes = ((PostChainAccessor) chain).dragonminez$getPasses();
            for (PostPass pass : passes) {
                EffectInstance effect = pass.getEffect();
                Uniform uniform = effect.getUniform(uniformName);
                if (uniform != null) {
                    uniform.set(value);
                }
            }
        } catch (Throwable t) {
            if (!loggedShaderWarn) {
                loggedShaderWarn = true;
                LOGGER.warn("[DMZBetterFusion] Failed setting shader uniform {}: {}", uniformName, t.getMessage());
            }
        }
    }
}

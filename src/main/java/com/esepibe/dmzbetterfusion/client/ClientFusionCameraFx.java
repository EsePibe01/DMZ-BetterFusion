package com.esepibe.dmzbetterfusion.client;

import com.esepibe.dmzbetterfusion.DmzBetterFusionMod;
import com.esepibe.dmzbetterfusion.config.BetterFusionConfig;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DmzBetterFusionMod.MOD_ID, value = Dist.CLIENT)
public final class ClientFusionCameraFx {
    private static int shakeTicks = 0;
    private static int maxShakeTicks = 1;
    private static int fovTicks = 0;
    private static int maxFovTicks = 1;
    private static float shakeIntensity = 1.0f;

    private ClientFusionCameraFx() {}

    public static void trigger(int shake, int fov, float intensity) {
        if (!BetterFusionConfig.ENABLE_CAMERA_SHAKE.get()) return;
        maxShakeTicks = Math.max(1, shake);
        shakeTicks = maxShakeTicks;
        maxFovTicks = Math.max(1, fov);
        fovTicks = maxFovTicks;
        shakeIntensity = intensity;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        shakeTicks = 0;
        fovTicks = 0;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (shakeTicks > 0) shakeTicks--;
        if (fovTicks > 0) fovTicks--;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (shakeTicks <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        float progress = (float) shakeTicks / (float) maxShakeTicks;
        float power = progress * progress * 1.8f * shakeIntensity;
        double time = (mc.level != null ? mc.level.getGameTime() : 0) + event.getPartialTick();
        boolean thirdPerson = !mc.options.getCameraType().isFirstPerson();
        float scale = thirdPerson ? 0.45f : 1.0f;
        event.setYaw(event.getYaw() + (float) (Math.sin(time * 2.7) * power * scale));
        event.setPitch(event.getPitch() + (float) (Math.cos(time * 3.1) * power * 0.8f * scale));
        event.setRoll(event.getRoll() + (float) (Math.sin(time * 2.1) * power * 0.65f));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFov(ComputeFovModifierEvent event) {
        if (fovTicks <= 0) return;
        float progress = (float) fovTicks / (float) maxFovTicks;
        float punch = (float) Math.sin(progress * Math.PI) * 0.09f * shakeIntensity;
        event.setNewFovModifier(event.getNewFovModifier() + punch);
    }
}

package com.esepibe.dmzbetterfusion.event;

import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.init.MainEffects;
import com.dragonminez.common.init.MainSounds;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Character;
import com.dragonminez.common.stats.character.Status;
import com.dragonminez.server.util.FusionLogic;
import com.esepibe.dmzbetterfusion.DmzBetterFusionMod;
import com.esepibe.dmzbetterfusion.config.BetterFusionConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = DmzBetterFusionMod.MOD_ID)
public final class FormPowerFusionDrainHandler {

    private static final String[] COMBAT_STATS = new String[]{"STR", "PWR", "SKP", "RES"};
    private static final Map<UUID, Double> FRACTIONAL_ACCUM = new ConcurrentHashMap<>();
    private static final Map<UUID, String> LAST_WARNED_FORM = new ConcurrentHashMap<>();

    private FormPowerFusionDrainHandler() {}

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        FRACTIONAL_ACCUM.remove(id);
        LAST_WARNED_FORM.remove(id);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        FRACTIONAL_ACCUM.clear();
        LAST_WARNED_FORM.clear();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!BetterFusionConfig.ENABLE_FORM_POWER_TIME_DRAIN.get()) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (player.level().isClientSide()) return;

        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null) return;
        Status status = data.getStatus();
        if (status == null || !status.isFused()) {
            FRACTIONAL_ACCUM.remove(player.getUUID());
            LAST_WARNED_FORM.remove(player.getUUID());
            return;
        }

        if (!status.isFusionLeader()) return;

        int timer = status.getFusionTimer();
        if (timer <= 0) return;

        // Low-time crackling sparks (< 60s) and subtle audio pulse (< 30s)
        if (timer <= 1200 && player.tickCount % 15 == 0 && player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.1, player.getZ(), 3, 0.35, 0.5, 0.35, 0.04);
            if (timer <= 600 && player.tickCount % 60 == 0 && MainSounds.KI_SPARKS.get() != null) {
                sl.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(), MainSounds.KI_SPARKS.get(), SoundSource.PLAYERS, 0.35f, 1.35f);
            }
        }

        UUID partnerId = status.getFusionPartnerUUID();
        ServerPlayer partner = (partnerId != null && player.getServer() != null)
                ? player.getServer().getPlayerList().getPlayer(partnerId)
                : null;
        StatsData partnerData = (partner != null)
                ? StatsProvider.get(StatsCapability.INSTANCE, partner).orElse(null)
                : null;

        double typeFactor = getFusionTypeDrainFactor(status.getFusionType());
        double globalMult = BetterFusionConfig.FORM_POWER_DRAIN_MULTIPLIER.get() * typeFactor;
        if (globalMult <= 0.0) return;

        double drainRate = Math.max(getDrainRateFor(data), partnerData != null ? getDrainRateFor(partnerData) : 0.0) * globalMult;
        if (drainRate <= 0.0) {
            LAST_WARNED_FORM.remove(player.getUUID());
            return;
        }

        // Subtle Action Bar feedback when entering a form that noticeably accelerates fusion drain
        if (drainRate >= 1.5 && BetterFusionConfig.ENABLE_DRAIN_WARNINGS.get()) {
            String formKey = getActiveFormKey(data);
            String prevWarned = LAST_WARNED_FORM.get(player.getUUID());
            if (!formKey.isEmpty() && !formKey.equals(prevWarned)) {
                LAST_WARNED_FORM.put(player.getUUID(), formKey);
                player.displayClientMessage(
                        Component.literal("¡El poder de esta forma acorta el tiempo de fusión!").withStyle(ChatFormatting.GOLD),
                        true
                );
            }
        }

        double accum = FRACTIONAL_ACCUM.getOrDefault(player.getUUID(), 0.0) + drainRate;
        int extraTicksThisTick = (int) Math.floor(accum);
        FRACTIONAL_ACCUM.put(player.getUUID(), accum - extraTicksThisTick);

        if (extraTicksThisTick <= 0) return;

        int nextTimer = Math.max(0, timer - extraTicksThisTick);
        status.setFusionTimer(nextTimer);

        // Sync visual FUSED potion timer + stats HUD every second so the countdown visibly accelerates
        if (player.tickCount % 20 == 0 || nextTimer <= 0) {
            if (nextTimer > 0 && player.hasEffect(MainEffects.FUSED.get())) {
                player.forceAddEffect(new MobEffectInstance(MainEffects.FUSED.get(), nextTimer, 0, false, false), null);
            }
            if (partner != null && nextTimer > 0 && partner.hasEffect(MainEffects.FUSED.get())) {
                partner.forceAddEffect(new MobEffectInstance(MainEffects.FUSED.get(), nextTimer, 0, false, false), null);
            }
            NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(player), player);
        }

        if (nextTimer <= 0) {
            FRACTIONAL_ACCUM.remove(player.getUUID());
            LAST_WARNED_FORM.remove(player.getUUID());
            boolean isPothala = "POTHALA".equals(status.getFusionType());
            FusionLogic.endFusion(player, data, false);
            if (isPothala) {
                FusionLogic.breakPothala(player);
                if (partner != null) {
                    FusionLogic.breakPothala(partner);
                }
            }
        }
    }

    private static String getActiveFormKey(StatsData data) {
        Character c = data.getCharacter();
        if (c == null) return "";
        String f = c.hasActiveForm() && c.getActiveForm() != null ? c.getActiveForm() : "";
        String s = c.hasActiveStackForm() && c.getActiveStackForm() != null ? c.getActiveStackForm() : "";
        return (f + "|" + s).trim();
    }

    public static double getFusionTypeDrainFactor(String fusionType) {
        if ("POTHALA".equalsIgnoreCase(fusionType)) {
            return BetterFusionConfig.POTHARA_DRAIN_FACTOR.get();
        }
        if ("BEETLE".equalsIgnoreCase(fusionType)) {
            return BetterFusionConfig.BEETLE_DRAIN_FACTOR.get();
        }
        return BetterFusionConfig.METAMORU_DRAIN_FACTOR.get();
    }

    /**
     * Reads the TRUE combined transformation multiplier (works for EVERY form, race, stack form, and addon)
     * and converts it into extra fusion timer ticks burned per real tick.
     */
    public static double getDrainRateFor(StatsData data) {
        if (data == null) return 0.0;
        Character character = data.getCharacter();
        if (character == null) return 0.0;

        boolean hasForm = character.hasActiveForm();
        boolean hasStack = character.hasActiveStackForm();
        if (!hasForm && !hasStack) return 0.0;

        double formMult = 1.0;
        double stackMult = 1.0;

        if (hasForm) {
            // StatsData.getFormMultiplier expects a STAT name ("STR", "PWR", "SKP", "RES"), NOT a form name!
            for (String stat : COMBAT_STATS) {
                try {
                    formMult = Math.max(formMult, data.getFormMultiplier(stat));
                } catch (Throwable ignored) {
                }
            }
            // Fallback to FormData raw multipliers if needed
            if (formMult <= 1.0) {
                formMult = Math.max(formMult, readFormDataPeakMultiplier(character.getActiveFormData()));
            }
        }

        if (hasStack) {
            for (String stat : COMBAT_STATS) {
                try {
                    stackMult = Math.max(stackMult, data.getStackFormMultiplier(stat));
                } catch (Throwable ignored) {
                }
            }
            if (stackMult <= 1.0) {
                stackMult = Math.max(stackMult, readFormDataPeakMultiplier(character.getActiveStackFormData()));
            }
        }

        double combinedMult = Math.max(1.0, formMult * stackMult);
        if (combinedMult <= 1.02) return 0.0;

        // Smooth universal curve based strictly on the real multiplier:
        // 1.5x -> +0.43 ticks/tick (1.43x speed)
        // 2.0x -> +0.78 ticks/tick (1.78x speed)
        // 4.0x -> +1.98 ticks/tick (2.98x speed)
        // 10.0x -> +5.05 ticks/tick (6.05x speed)
        // 20.0x -> +9.53 ticks/tick (10.53x speed)
        double extraPerTick = Math.pow(combinedMult - 1.0, 0.85) * 0.78;
        return Math.min(24.0, Math.max(0.0, extraPerTick));
    }

    private static double readFormDataPeakMultiplier(FormConfig.FormData formData) {
        if (formData == null) return 1.0;
        double peak = 1.0;
        try {
            Double v = formData.getStrMultiplier();
            if (v != null) peak = Math.max(peak, v);
        } catch (Throwable ignored) {}
        try {
            Double v = formData.getPwrMultiplier();
            if (v != null) peak = Math.max(peak, v);
        } catch (Throwable ignored) {}
        try {
            Double v = formData.getSkpMultiplier();
            if (v != null) peak = Math.max(peak, v);
        } catch (Throwable ignored) {}
        try {
            Double v = formData.getDefMultiplier();
            if (v != null) peak = Math.max(peak, v);
        } catch (Throwable ignored) {}
        return peak;
    }
}

package com.esepibe.dmzbetterfusion.event;

import com.dragonminez.common.init.MainParticles;
import com.dragonminez.common.init.MainSounds;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsProvider;
import com.esepibe.dmzbetterfusion.config.BetterFusionConfig;
import com.esepibe.dmzbetterfusion.data.MetamoruArmorManager;
import com.esepibe.dmzbetterfusion.network.BetterFusionNetwork;
import com.esepibe.dmzbetterfusion.network.FusionImpactFrameS2C;
import com.esepibe.dmzbetterfusion.network.FusionSpectacleS2C;
import com.esepibe.dmzbetterfusion.network.FusionVortexS2C;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

public final class BetterFusionVfxManager {
    private static final DustParticleOptions GOLD_DUST = new DustParticleOptions(new Vector3f(1.0f, 0.78f, 0.14f), 1.0f);
    private static final DustParticleOptions CYAN_DUST = new DustParticleOptions(new Vector3f(0.10f, 0.80f, 1.0f), 1.0f);
    private static final DustParticleOptions MAGENTA_DUST = new DustParticleOptions(new Vector3f(0.96f, 0.14f, 0.54f), 1.0f);

    private static final int SPECTACLE_TOTAL_TICKS = 60;
    private static final int CLIMAX_TICK = 44;

    private static final class ActiveSpectacle {
        final ServerLevel level;
        final UUID leaderId;
        final UUID partnerId;
        final double cx;
        final double cy;
        final double cz;
        final byte style;
        int tick = 0;

        ActiveSpectacle(ServerLevel level, UUID leaderId, UUID partnerId, double cx, double cy, double cz, byte style) {
            this.level = level;
            this.leaderId = leaderId;
            this.partnerId = partnerId;
            this.cx = cx;
            this.cy = cy;
            this.cz = cz;
            this.style = style;
        }
    }

    private static final class PendingVitalSync {
        final ServerLevel level;
        final UUID playerId;
        int tick = 0;

        PendingVitalSync(ServerLevel level, UUID playerId) {
            this.level = level;
            this.playerId = playerId;
        }
    }

    private static final class PendingPreviewRestore {
        final ServerLevel level;
        final UUID playerId;
        int ticksLeft;

        PendingPreviewRestore(ServerLevel level, UUID playerId, int ticksLeft) {
            this.level = level;
            this.playerId = playerId;
            this.ticksLeft = ticksLeft;
        }
    }

    private static final List<ActiveSpectacle> ACTIVE = new CopyOnWriteArrayList<>();
    private static final List<PendingVitalSync> PENDING_VITALS = new CopyOnWriteArrayList<>();
    private static final List<PendingPreviewRestore> PENDING_PREVIEWS = new CopyOnWriteArrayList<>();

    private BetterFusionVfxManager() {}

    private static void playSoundSafe(ServerLevel sl, double x, double y, double z, SoundEvent sound, float vol, float pitch) {
        if (sl == null || sound == null) return;
        sl.playSound(null, x, y, z, sound, SoundSource.PLAYERS, vol, pitch);
    }

    public static boolean isPreviewActive(UUID playerId) {
        if (playerId == null || PENDING_PREVIEWS.isEmpty()) return false;
        for (PendingPreviewRestore pr : PENDING_PREVIEWS) {
            if (pr.playerId.equals(playerId)) return true;
        }
        return false;
    }

    public static void cancelPreview(UUID playerId) {
        if (playerId == null || PENDING_PREVIEWS.isEmpty()) return;
        PENDING_PREVIEWS.removeIf(p -> p.playerId.equals(playerId));
    }

    public static void startArmorPreview(ServerPlayer player, MetamoruArmorManager.FusionArmorSet armorSet, byte style) {
        if (player == null || !(player.level() instanceof ServerLevel sl)) return;
        if (armorSet != null) {
            MetamoruArmorManager.equipTemporaryArmor(player, armorSet);
            UUID id = player.getUUID();
            PENDING_PREVIEWS.removeIf(p -> p.playerId.equals(id));
            PENDING_PREVIEWS.add(new PendingPreviewRestore(sl, id, 90));
        }
        startSpectacle(player, null, style);
    }

    public static void scheduleFullVitalsRestore(ServerPlayer player) {
        if (player == null || player.isRemoved() || player.isDeadOrDying()) return;
        if (!BetterFusionConfig.HEAL_AND_RESTORE_KI_ON_FUSION.get()) return;
        restoreFullVitals(player);
        if (player.level() instanceof ServerLevel sl) {
            UUID id = player.getUUID();
            PENDING_VITALS.removeIf(p -> p.playerId.equals(id));
            PENDING_VITALS.add(new PendingVitalSync(sl, id));
        }
    }

    public static void restoreFullVitals(ServerPlayer player) {
        if (player == null || player.isRemoved() || player.isDeadOrDying()) return;
        if (!BetterFusionConfig.HEAL_AND_RESTORE_KI_ON_FUSION.get()) return;
        StatsProvider.get(StatsCapability.INSTANCE, player).ifPresent(data -> {
            float targetMaxHp = Math.max(player.getMaxHealth(), data.getMaxHealth());
            player.setHealth(targetMaxHp);
            if (data.getResources() != null) {
                data.getResources().setCurrentEnergy(data.getMaxEnergy());
                data.getResources().setCurrentStamina(data.getMaxStamina());
            }
            NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(player), player);
        });
    }

    /**
     * Progressive multicolor convergence sparks while charging ActionMode.FUSION (0..100).
     */
    public static void spawnDanceBuildup(ServerPlayer player, int chargeProgress) {
        if (player == null || !BetterFusionConfig.ENABLE_FUSION_VFX.get()) return;
        if (!(player.level() instanceof ServerLevel sl)) return;
        double x = player.getX();
        double y = player.getY() + 1.0;
        double z = player.getZ();
        double norm = Math.min(1.0, Math.max(0.0, chargeProgress / 100.0));
        double angle = (player.tickCount * (0.35 + norm * 0.35)) + (chargeProgress * 0.08);
        double r = Math.max(0.65, 1.65 - (norm * 0.95));

        sl.sendParticles(GOLD_DUST, x + Math.cos(angle) * r, y, z + Math.sin(angle) * r, 1, 0.03, 0.05, 0.03, 0.01);
        sl.sendParticles(CYAN_DUST, x - Math.cos(angle) * r, y, z - Math.sin(angle) * r, 1, 0.03, 0.05, 0.03, 0.01);
        if (chargeProgress >= 50 && player.tickCount % 6 == 0) {
            sl.sendParticles(MAGENTA_DUST, x + Math.cos(angle + 1.57) * r, y + 0.2, z + Math.sin(angle + 1.57) * r, 1, 0.03, 0.05, 0.03, 0.01);
        }
        if (chargeProgress >= 75 && player.tickCount % 12 == 0) {
            playSoundSafe(sl, x, y, z, MainSounds.KI_SPARKS.get(), 0.55f, 1.15f);
        }
    }

    public static void startSpectacle(ServerPlayer leader, ServerPlayer partner, byte style) {
        if (leader == null || !BetterFusionConfig.ENABLE_FUSION_VFX.get()) return;
        if (!(leader.level() instanceof ServerLevel sl)) return;

        double mx = partner != null && partner.level() == sl ? (leader.getX() + partner.getX()) * 0.5 : leader.getX();
        double my = partner != null && partner.level() == sl ? Math.min(leader.getY(), partner.getY()) : leader.getY();
        double mz = partner != null && partner.level() == sl ? (leader.getZ() + partner.getZ()) * 0.5 : leader.getZ();

        UUID leaderUuid = leader.getUUID();
        ACTIVE.removeIf(sp -> sp.leaderId.equals(leaderUuid));
        while (ACTIVE.size() >= 8) {
            ACTIVE.remove(0);
        }
        UUID partnerUuid = partner != null ? partner.getUUID() : null;
        ACTIVE.add(new ActiveSpectacle(sl, leaderUuid, partnerUuid, mx, my, mz, style));

        FusionVortexS2C vortexPkt = new FusionVortexS2C(mx, my, mz, leader.getId(), SPECTACLE_TOTAL_TICKS, style);
        FusionImpactFrameS2C instantImpactPkt = new FusionImpactFrameS2C(style, BetterFusionConfig.IMPACT_FRAME_TICKS.get());
        double viewRadiusSq = 64.0 * 64.0;
        double impactRadiusSq = 28.0 * 28.0;
        for (ServerPlayer viewer : sl.players()) {
            double distSq = viewer.distanceToSqr(mx, my, mz);
            if (distSq <= viewRadiusSq) {
                BetterFusionNetwork.sendToPlayer(viewer, vortexPkt);
            }
            if (distSq <= impactRadiusSq) {
                BetterFusionNetwork.sendToPlayer(viewer, instantImpactPkt);
            }
        }

        // Authentic DragonMineZ anime soundscape (no vanilla beacon/explode clutter)
        if (style == FusionVortexS2C.STYLE_METAMORU) {
            playSoundSafe(sl, mx, my + 1.0, mz, MainSounds.AURA_START.get(), 1.25f, 1.05f);
            playSoundSafe(sl, mx, my + 1.0, mz, MainSounds.KI_EXPLOSION_CHARGE.get(), 0.95f, 1.15f);
        } else {
            playSoundSafe(sl, mx, my + 1.0, mz, MainSounds.STACK_FORM.get(), 1.20f, style == FusionVortexS2C.STYLE_POTHARA_EVIL ? 0.88f : 1.12f);
            playSoundSafe(sl, mx, my + 1.0, mz, MainSounds.KI_SPARKS.get(), 1.05f, 1.20f);
        }
    }

    public static void tickAll() {
        if (!PENDING_PREVIEWS.isEmpty()) {
            for (PendingPreviewRestore pr : PENDING_PREVIEWS) {
                pr.ticksLeft--;
                if (pr.level.getServer() == null) {
                    PENDING_PREVIEWS.remove(pr);
                    continue;
                }
                if (pr.ticksLeft <= 0) {
                    ServerPlayer p = pr.level.getServer().getPlayerList().getPlayer(pr.playerId);
                    if (p != null && MetamoruArmorManager.hasSavedArmor(p)) {
                        MetamoruArmorManager.restoreOriginalArmor(p);
                    }
                    PENDING_PREVIEWS.remove(pr);
                }
            }
        }
        if (!PENDING_VITALS.isEmpty()) {
            for (PendingVitalSync pv : PENDING_VITALS) {
                pv.tick++;
                if (pv.level.getServer() == null) {
                    PENDING_VITALS.remove(pv);
                    continue;
                }
                if (pv.tick == 2 || pv.tick == 10 || pv.tick == 22) {
                    ServerPlayer p = pv.level.getServer().getPlayerList().getPlayer(pv.playerId);
                    if (p != null) {
                        restoreFullVitals(p);
                    }
                }
                if (pv.tick >= 22) {
                    PENDING_VITALS.remove(pv);
                }
            }
        }
        if (ACTIVE.isEmpty()) return;
        Iterator<ActiveSpectacle> it = ACTIVE.iterator();
        while (it.hasNext()) {
            ActiveSpectacle sp = it.next();
            sp.tick++;
            if (sp.level.getServer() == null) {
                ACTIVE.remove(sp);
                continue;
            }
            ServerPlayer leader = sp.level.getServer().getPlayerList().getPlayer(sp.leaderId);
            double x = leader != null && leader.level() == sp.level ? leader.getX() : sp.cx;
            double y = leader != null && leader.level() == sp.level ? leader.getY() : sp.cy;
            double z = leader != null && leader.level() == sp.level ? leader.getZ() : sp.cz;

            if (sp.tick == 16) {
                if (sp.style == FusionVortexS2C.STYLE_METAMORU) {
                    playSoundSafe(sp.level, x, y + 1.4, z, MainSounds.KI_SPARKS.get(), 1.0f, 1.10f);
                } else {
                    playSoundSafe(sp.level, x, y + 1.4, z, MainSounds.INSTA_FORM_ON.get(), 1.0f, sp.style == FusionVortexS2C.STYLE_POTHARA_EVIL ? 0.85f : 1.15f);
                }
            } else if (sp.tick < CLIMAX_TICK && sp.tick % 5 == 0) {
                // Kick up real terrain block particles around the fusion perimeter
                BlockPos groundPos = BlockPos.containing(x, y - 0.25, z);
                BlockState groundState = sp.level.getBlockState(groundPos);
                if (!groundState.isAir()) {
                    BlockParticleOption blockDust = new BlockParticleOption(ParticleTypes.BLOCK, groundState);
                    for (int d = 0; d < 6; d++) {
                        double ang = (2.0 * Math.PI * d / 6.0) + (sp.tick * 0.25);
                        double r = 2.6 + (d % 2) * 0.8;
                        sp.level.sendParticles(blockDust, x + Math.cos(ang) * r, y + 0.2, z + Math.sin(ang) * r, 1, 0.0, 0.28, 0.0, 0.08);
                    }
                }
                ParticleOptions divine = MainParticles.DIVINE.get();
                if (divine != null) {
                    if (sp.style == FusionVortexS2C.STYLE_POTHARA_EVIL) {
                        sp.level.sendParticles(divine, x, y + 1.4, z, 0, 0.18, 0.95, 0.45, 1.0);
                        sp.level.sendParticles(divine, x, y + 1.8, z, 0, 0.72, 0.16, 0.96, 1.0);
                    } else if (sp.style == FusionVortexS2C.STYLE_POTHARA_GOOD) {
                        sp.level.sendParticles(divine, x, y + 1.4, z, 0, 1.0, 0.80, 0.14, 1.0);
                        sp.level.sendParticles(divine, x, y + 1.8, z, 0, 0.12, 0.52, 1.0, 1.0);
                    } else {
                        sp.level.sendParticles(divine, x, y + 1.4, z, 0, 0.10, 0.80, 1.0, 1.0);
                        sp.level.sendParticles(divine, x, y + 1.8, z, 0, 1.0, 0.78, 0.14, 1.0);
                    }
                }
            } else if (sp.tick == CLIMAX_TICK) {
                triggerClimaxBurst(sp.level, leader, sp.partnerId, x, y, z, sp.style);
                ACTIVE.remove(sp);
            }
        }
    }

    private static void triggerClimaxBurst(ServerLevel sl, ServerPlayer leader, UUID partnerId, double x, double y, double z, byte style) {
        playSoundSafe(sl, x, y + 1.2, z, MainSounds.KI_EXPLOSION_IMPACT.get(), 1.20f, 0.92f);
        playSoundSafe(sl, x, y + 1.2, z, MainSounds.TRANSFORM_ON.get(), 1.15f, style == FusionVortexS2C.STYLE_POTHARA_EVIL ? 0.86f : 1.08f);

        for (int i = 0; i < 14; i++) {
            double ang = (2.0 * Math.PI * i) / 14.0;
            double dx = Math.cos(ang);
            double dz = Math.sin(ang);
            sl.sendParticles(ParticleTypes.END_ROD, x + dx * 1.6, y + 1.1, z + dz * 1.6, 1, dx * 0.24, 0.10, dz * 0.24, 0.16);
        }

        if (BetterFusionConfig.ENABLE_CAMERA_SHAKE.get()) {
            double radiusSq = 20.0 * 20.0;
            for (ServerPlayer viewer : sl.players()) {
                if (viewer.distanceToSqr(x, y, z) <= radiusSq) {
                    boolean isParticipant = (leader != null && viewer.getUUID().equals(leader.getUUID()))
                            || (partnerId != null && viewer.getUUID().equals(partnerId));
                    BetterFusionNetwork.sendToPlayer(viewer,
                            isParticipant ? new FusionSpectacleS2C(15, 11, 0.95f) : new FusionSpectacleS2C(8, 6, 0.45f));
                }
            }
        }
    }

    public static void spawnDefusionBurst(ServerPlayer player) {
        if (player == null || !BetterFusionConfig.ENABLE_DEFUSION_VFX.get()) return;
        if (!(player.level() instanceof ServerLevel sl)) return;
        double x = player.getX();
        double y = player.getY() + 1.0;
        double z = player.getZ();
        playSoundSafe(sl, x, y, z, MainSounds.TRANSFORM_OFF.get(), 1.0f, 1.05f);
        for (int i = 0; i < 12; i++) {
            double ang = (2.0 * Math.PI * i) / 12.0;
            double dx = Math.cos(ang);
            double dz = Math.sin(ang);
            sl.sendParticles(ParticleTypes.END_ROD, x + dx * 0.8, y, z + dz * 0.8, 1, dx * 0.16, 0.08, dz * 0.16, 0.12);
        }
        if (BetterFusionConfig.ENABLE_CAMERA_SHAKE.get()) {
            BetterFusionNetwork.sendToPlayer(player, new FusionSpectacleS2C(6, 4, 0.40f));
        }
    }

    public static void clearAll() {
        ACTIVE.clear();
        PENDING_VITALS.clear();
        PENDING_PREVIEWS.clear();
    }
}

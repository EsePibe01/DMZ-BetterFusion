package com.esepibe.dmzbetterfusion.event;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.extras.ActionMode;
import com.esepibe.dmzbetterfusion.DmzBetterFusionMod;
import com.esepibe.dmzbetterfusion.command.BetterFusionCommands;
import com.esepibe.dmzbetterfusion.data.MetamoruArmorManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DmzBetterFusionMod.MOD_ID)
public final class FusionArmorEvents {

    private FusionArmorEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        BetterFusionCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        BetterFusionVfxManager.tickAll();
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        if (event.getServer() != null && event.getServer().getPlayerList() != null) {
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                if (MetamoruArmorManager.hasSavedArmor(player)) {
                    MetamoruArmorManager.restoreOriginalArmor(player);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        BetterFusionVfxManager.clearAll();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;

        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data != null && data.getStatus() != null
                && data.getStatus().isActionCharging()
                && data.getStatus().getSelectedAction() == ActionMode.FUSION
                && !data.getStatus().isFused()
                && player.tickCount % 3 == 0) {
            int charge = data.getResources() != null ? data.getResources().getActionCharge() : 0;
            if (charge > 12) {
                BetterFusionVfxManager.spawnDanceBuildup(player, charge);
            }
        }

        if (player.tickCount % 4 != 0) return;

        if (!MetamoruArmorManager.hasSavedArmor(player)) return;
        boolean stillFusedLeader = (data != null && data.getStatus() != null
                && data.getStatus().isFused() && data.getStatus().isFusionLeader())
                || BetterFusionVfxManager.isPreviewActive(player.getUUID());

        if (stillFusedLeader) {
            MetamoruArmorManager.enforceMetamoruEquipped(player);
        } else {
            MetamoruArmorManager.restoreOriginalArmor(player);
        }
    }

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        if (event.getEntity() instanceof ServerPlayer player && MetamoruArmorManager.hasSavedArmor(player)) {
            MetamoruArmorManager.enforceMetamoruEquipped(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide() && MetamoruArmorManager.isTemporaryMetamoruPiece(event.getItemStack())) {
            event.setCanceled(true);
            if (event.getEntity() instanceof ServerPlayer sp) {
                MetamoruArmorManager.enforceMetamoruEquipped(sp);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!event.getLevel().isClientSide() && MetamoruArmorManager.isTemporaryMetamoruPiece(event.getItemStack())) {
            event.setCanceled(true);
            if (event.getEntity() instanceof ServerPlayer sp) {
                MetamoruArmorManager.enforceMetamoruEquipped(sp);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onItemToss(ItemTossEvent event) {
        if (MetamoruArmorManager.isTemporaryMetamoruPiece(event.getEntity().getItem())) {
            event.setCanceled(true);
            if (event.getPlayer() instanceof ServerPlayer sp) {
                MetamoruArmorManager.enforceMetamoruEquipped(sp);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof ItemEntity itemEntity) {
            if (MetamoruArmorManager.isTemporaryMetamoruPiece(itemEntity.getItem())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BetterFusionVfxManager.cancelPreview(player.getUUID());
            if (MetamoruArmorManager.hasSavedArmor(player)) {
                MetamoruArmorManager.restoreOriginalArmor(player);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDrops(LivingDropsEvent event) {
        event.getDrops().removeIf(itemEntity -> MetamoruArmorManager.isTemporaryMetamoruPiece(itemEntity.getItem()));
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer oldP && event.getEntity() instanceof ServerPlayer newP) {
            MetamoruArmorManager.copyPersistentTag(oldP, newP);
            if (event.isWasDeath()) {
                MetamoruArmorManager.restoreOriginalArmor(newP);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BetterFusionVfxManager.cancelPreview(player.getUUID());
            if (MetamoruArmorManager.hasSavedArmor(player)) {
                MetamoruArmorManager.restoreOriginalArmor(player);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        boolean stillFusedLeader = data != null && data.getStatus() != null
                && data.getStatus().isFused() && data.getStatus().isFusionLeader();
        if (MetamoruArmorManager.hasSavedArmor(player)) {
            if (!stillFusedLeader) {
                MetamoruArmorManager.restoreOriginalArmor(player);
            }
        } else if (!stillFusedLeader) {
            MetamoruArmorManager.purgeAllTempPieces(player);
        }
    }
}

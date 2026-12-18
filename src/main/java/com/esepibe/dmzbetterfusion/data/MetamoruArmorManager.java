package com.esepibe.dmzbetterfusion.data;

import com.dragonminez.common.alignment.AlignmentBand;
import com.dragonminez.common.stats.StatsData;
import com.esepibe.dmzbetterfusion.config.BetterFusionConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.registries.ForgeRegistries;

public final class MetamoruArmorManager {
    private static final String TAG_ROOT = "dmzbetterfusion_saved_armor";
    private static final String TAG_ACTIVE = "active";
    private static final String TAG_SET = "armor_set";
    private static final String TAG_TEMP_ITEM = "dmzbetterfusion_temp";

    public enum FusionArmorSet {
        METAMORU("dragonminez:gogeta_armor_chestplate", "dragonminez:gogeta_armor_leggings", "dragonminez:gogeta_armor_boots"),
        VEGETTO("dragonminez:vegetto_armor_chestplate", "dragonminez:vegetto_armor_leggings", "dragonminez:vegetto_armor_boots"),
        FUSION_ZAMASU("dragonminez:fusion_zamasu_armor_chestplate", "dragonminez:fusion_zamasu_armor_leggings", "dragonminez:fusion_zamasu_armor_boots");

        final ResourceLocation chestId;
        final ResourceLocation legsId;
        final ResourceLocation feetId;

        FusionArmorSet(String chest, String legs, String feet) {
            this.chestId = new ResourceLocation(chest);
            this.legsId = new ResourceLocation(legs);
            this.feetId = new ResourceLocation(feet);
        }

        static FusionArmorSet fromName(String name) {
            if (name == null || name.isEmpty()) return METAMORU;
            try {
                return valueOf(name);
            } catch (IllegalArgumentException ignored) {
                return METAMORU;
            }
        }
    }

    private static final EquipmentSlot[] FUSION_SLOTS = new EquipmentSlot[]{
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private MetamoruArmorManager() {}

    public static boolean isTemporaryMetamoruPiece(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.hasTag() && stack.getTag().getBoolean(TAG_TEMP_ITEM);
    }

    public static boolean hasSavedArmor(ServerPlayer player) {
        if (player == null) return false;
        CompoundTag root = player.getPersistentData().getCompound(TAG_ROOT);
        return root.getBoolean(TAG_ACTIVE);
    }

    /**
     * Determines whether the dominant alignment between leader and partner is EVIL.
     * Picks whichever player has the stronger positive or negative alignment (furthest from neutral).
     */
    public static boolean isDominantAlignmentEvil(StatsData leaderData, StatsData partnerData) {
        int neutralCenter = 50;
        try {
            if (AlignmentBand.fromValue(0) == AlignmentBand.NEUTRAL) {
                neutralCenter = 0;
            }
        } catch (Throwable ignored) {
        }

        int lAlign = (leaderData != null && leaderData.getResources() != null)
                ? leaderData.getResources().getAlignment() : neutralCenter;
        int pAlign = (partnerData != null && partnerData.getResources() != null)
                ? partnerData.getResources().getAlignment() : neutralCenter;

        int lDelta = lAlign - neutralCenter;
        int pDelta = pAlign - neutralCenter;

        int dominantRaw;
        if (Math.abs(pDelta) > Math.abs(lDelta)) {
            dominantRaw = pAlign;
        } else if (Math.abs(lDelta) > Math.abs(pDelta)) {
            dominantRaw = lAlign;
        } else {
            // Tie in magnitude: if one is good and one is evil, leader breaks tie; otherwise both same
            dominantRaw = lAlign;
        }

        try {
            return AlignmentBand.fromValue(dominantRaw) == AlignmentBand.EVIL;
        } catch (Throwable ignored) {
            return dominantRaw < neutralCenter;
        }
    }

    public static FusionArmorSet resolveArmorSet(String fusionType, StatsData leaderData, StatsData partnerData) {
        if ("METAMORU".equalsIgnoreCase(fusionType)) {
            return BetterFusionConfig.ENABLE_METAMORU_ARMOR_SWAP.get() ? FusionArmorSet.METAMORU : null;
        }
        if ("POTHALA".equalsIgnoreCase(fusionType)) {
            if (!BetterFusionConfig.ENABLE_POTHARA_ARMOR_SWAP.get()) return null;
            return isDominantAlignmentEvil(leaderData, partnerData)
                    ? FusionArmorSet.FUSION_ZAMASU
                    : FusionArmorSet.VEGETTO;
        }
        return null;
    }

    public static void equipTemporaryArmor(ServerPlayer player, FusionArmorSet set) {
        if (player == null || set == null) return;
        if (hasSavedArmor(player)) {
            enforceMetamoruEquipped(player);
            return;
        }

        Item chest = ForgeRegistries.ITEMS.getValue(set.chestId);
        Item legs = ForgeRegistries.ITEMS.getValue(set.legsId);
        Item feet = ForgeRegistries.ITEMS.getValue(set.feetId);
        if (isInvalidItem(chest) && isInvalidItem(legs) && isInvalidItem(feet)) return;

        CompoundTag saved = new CompoundTag();
        saved.putBoolean(TAG_ACTIVE, true);
        saved.putString(TAG_SET, set.name());

        for (EquipmentSlot slot : FUSION_SLOTS) {
            ItemStack current = player.getItemBySlot(slot);
            if (!current.isEmpty() && !isTemporaryMetamoruPiece(current)) {
                CompoundTag itemTag = new CompoundTag();
                current.save(itemTag);
                saved.put(slot.getName(), itemTag);
            }
        }

        player.getPersistentData().put(TAG_ROOT, saved);

        setTempSlot(player, EquipmentSlot.CHEST, chest);
        setTempSlot(player, EquipmentSlot.LEGS, legs);
        setTempSlot(player, EquipmentSlot.FEET, feet);
        player.inventoryMenu.broadcastChanges();
    }

    private static boolean isInvalidItem(Item item) {
        return item == null || item == Items.AIR;
    }

    private static void setTempSlot(ServerPlayer player, EquipmentSlot slot, Item item) {
        if (isInvalidItem(item)) return;
        ItemStack stack = new ItemStack(item);
        stack.enchant(Enchantments.BINDING_CURSE, 1);
        stack.enchant(Enchantments.VANISHING_CURSE, 1);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean(TAG_TEMP_ITEM, true);
        tag.putBoolean("Unbreakable", true);
        tag.putInt("HideFlags", 5);
        player.setItemSlot(slot, stack);
    }

    public static void enforceMetamoruEquipped(ServerPlayer player) {
        if (player == null || !hasSavedArmor(player)) return;
        purgeLooseTempPieces(player);

        CompoundTag saved = player.getPersistentData().getCompound(TAG_ROOT);
        FusionArmorSet set = FusionArmorSet.fromName(saved.getString(TAG_SET));

        Item chest = ForgeRegistries.ITEMS.getValue(set.chestId);
        Item legs = ForgeRegistries.ITEMS.getValue(set.legsId);
        Item feet = ForgeRegistries.ITEMS.getValue(set.feetId);
        ensureSlot(player, EquipmentSlot.CHEST, chest);
        ensureSlot(player, EquipmentSlot.LEGS, legs);
        ensureSlot(player, EquipmentSlot.FEET, feet);
    }

    private static void ensureSlot(ServerPlayer player, EquipmentSlot slot, Item item) {
        if (isInvalidItem(item)) return;
        ItemStack cur = player.getItemBySlot(slot);
        if (!isTemporaryMetamoruPiece(cur)) {
            if (!cur.isEmpty()) {
                if (!player.getInventory().add(cur.copy())) {
                    player.drop(cur.copy(), false);
                }
            }
            setTempSlot(player, slot, item);
        }
    }

    public static void restoreOriginalArmor(ServerPlayer player) {
        if (player == null) return;
        purgeAllTempPieces(player);

        if (!hasSavedArmor(player)) return;
        CompoundTag saved = player.getPersistentData().getCompound(TAG_ROOT);

        for (EquipmentSlot slot : FUSION_SLOTS) {
            if (saved.contains(slot.getName())) {
                ItemStack original = ItemStack.of(saved.getCompound(slot.getName()));
                if (!original.isEmpty()) {
                    ItemStack cur = player.getItemBySlot(slot);
                    if (cur.isEmpty() || isTemporaryMetamoruPiece(cur)) {
                        player.setItemSlot(slot, original);
                    } else if (!player.getInventory().add(original)) {
                        player.drop(original, false);
                    }
                }
            }
        }

        player.getPersistentData().remove(TAG_ROOT);
        player.inventoryMenu.broadcastChanges();
    }

    private static void purgeLooseTempPieces(ServerPlayer player) {
        if (player.containerMenu != null) {
            if (isTemporaryMetamoruPiece(player.containerMenu.getCarried())) {
                player.containerMenu.setCarried(ItemStack.EMPTY);
            }
            for (Slot slot : player.containerMenu.slots) {
                if (slot.container != player.getInventory() && isTemporaryMetamoruPiece(slot.getItem())) {
                    slot.set(ItemStack.EMPTY);
                }
            }
        }
        var inv = player.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            if (isTemporaryMetamoruPiece(inv.items.get(i))) {
                inv.items.set(i, ItemStack.EMPTY);
            }
        }
        if (isTemporaryMetamoruPiece(inv.offhand.get(0))) {
            inv.offhand.set(0, ItemStack.EMPTY);
        }
    }

    public static void purgeAllTempPieces(ServerPlayer player) {
        if (player == null) return;
        for (EquipmentSlot slot : FUSION_SLOTS) {
            if (isTemporaryMetamoruPiece(player.getItemBySlot(slot))) {
                player.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        purgeLooseTempPieces(player);
    }

    public static void copyPersistentTag(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        if (oldPlayer == null || newPlayer == null) return;
        if (oldPlayer.getPersistentData().contains(TAG_ROOT)) {
            newPlayer.getPersistentData().put(TAG_ROOT, oldPlayer.getPersistentData().getCompound(TAG_ROOT).copy());
        }
    }
}

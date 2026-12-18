package com.esepibe.dmzbetterfusion;

import com.esepibe.dmzbetterfusion.config.BetterFusionConfig;
import com.esepibe.dmzbetterfusion.network.BetterFusionNetwork;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

@Mod(DmzBetterFusionMod.MOD_ID)
public final class DmzBetterFusionMod {
    public static final String MOD_ID = "dmzbetterfusion";

    public DmzBetterFusionMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, BetterFusionConfig.COMMON_SPEC);
        BetterFusionNetwork.register();
    }
}

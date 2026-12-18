package com.esepibe.dmzbetterfusion.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class BetterFusionConfig {
    public static final ForgeConfigSpec COMMON_SPEC;

    public static final ForgeConfigSpec.BooleanValue ENABLE_METAMORU_ARMOR_SWAP;
    public static final ForgeConfigSpec.BooleanValue ENABLE_POTHARA_ARMOR_SWAP;
    public static final ForgeConfigSpec.BooleanValue HEAL_AND_RESTORE_KI_ON_FUSION;
    public static final ForgeConfigSpec.BooleanValue ENABLE_FUSION_VFX;
    public static final ForgeConfigSpec.BooleanValue DISABLE_BASE_FUSION_FLASH;
    public static final ForgeConfigSpec.BooleanValue ENABLE_SILHOUETTE_REVEAL;
    public static final ForgeConfigSpec.BooleanValue ENABLE_CAMERA_SHAKE;
    public static final ForgeConfigSpec.BooleanValue ENABLE_FORM_POWER_TIME_DRAIN;
    public static final ForgeConfigSpec.DoubleValue FORM_POWER_DRAIN_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue METAMORU_DRAIN_FACTOR;
    public static final ForgeConfigSpec.DoubleValue POTHARA_DRAIN_FACTOR;
    public static final ForgeConfigSpec.DoubleValue BEETLE_DRAIN_FACTOR;
    public static final ForgeConfigSpec.IntValue IMPACT_FRAME_TICKS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_DEFUSION_VFX;
    public static final ForgeConfigSpec.BooleanValue ENABLE_DRAIN_WARNINGS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("general");
        ENABLE_METAMORU_ARMOR_SWAP = b
                .comment("Equipa temporalmente la armadura Metamoru (Gogeta) al lider en fusiones por danza y restaura su armadura original al terminar.")
                .define("enableMetamoruArmorSwap", true);
        ENABLE_POTHARA_ARMOR_SWAP = b
                .comment("Equipa temporalmente la armadura de Vegetto (alineamiento bueno/neutral) o Zamasu Fusion (alineamiento malo) en fusiones Pothara.")
                .define("enablePotharaArmorSwap", true);
        HEAL_AND_RESTORE_KI_ON_FUSION = b
                .comment("Cura toda la vida, Ki y stamina de la fusion al completarse.")
                .define("healAndRestoreKiOnFusion", true);
        ENABLE_FUSION_VFX = b
                .comment("Activa los espectaculos visuales 3D distintos para danza Metamoru (Broly), Pothara y Beetle (Daima).")
                .define("enableFusionVfx", true);
        DISABLE_BASE_FUSION_FLASH = b
                .comment("Desactiva el destello blanco cegador de fusion del mod base DragonMineZ para dejar limpios los efectos 3D de Better Fusion.")
                .define("disableBaseFusionFlash", true);
        ENABLE_SILHOUETTE_REVEAL = b
                .comment("Envuelve el cuerpo del guerrero fusionado en un resplandor estilo anime que se disipa poco a poco para revelar su armadura.")
                .define("enableSilhouetteReveal", true);
        ENABLE_CAMERA_SHAKE = b
                .comment("Activa el pulso de camara suave al aparecer la fusion.")
                .define("enableCameraShake", true);
        ENABLE_FORM_POWER_TIME_DRAIN = b
                .comment("Consume mas rapido el tiempo restante de la fusion mientras mas alta sea la forma/multiplicador activo del usuario (ej. SSJ3, God, Blue, UI, SSJ4, etc.).")
                .define("enableFormPowerTimeDrain", true);
        FORM_POWER_DRAIN_MULTIPLIER = b
                .comment("Multiplicador global del desgaste de tiempo por forma (1.0 = normal, 0.5 = mitad, 2.0 = doble).")
                .defineInRange("formPowerDrainMultiplier", 1.0, 0.0, 5.0);
        METAMORU_DRAIN_FACTOR = b
                .comment("Factor de desgaste por forma especifico para fusion Metamoru (1.0 = desgaste completo).")
                .defineInRange("metamoruDrainFactor", 1.0, 0.0, 3.0);
        POTHARA_DRAIN_FACTOR = b
                .comment("Factor de desgaste por forma especifico para fusion Pothara (0.75 = mas estable que Metamoru).")
                .defineInRange("potharaDrainFactor", 0.75, 0.0, 3.0);
        BEETLE_DRAIN_FACTOR = b
                .comment("Factor de desgaste por forma especifico para fusion Beetle de Daima.")
                .defineInRange("beetleDrainFactor", 0.85, 0.0, 3.0);
        IMPACT_FRAME_TICKS = b
                .comment("Duracion en ticks del impact frame al concretarse la fusion (20 ticks = 1 segundo).")
                .defineInRange("impactFrameTicks", 27, 4, 100);
        ENABLE_DEFUSION_VFX = b
                .comment("Activa particulas y sonido de descarga al terminar la fusion.")
                .define("enableDefusionVfx", true);
        ENABLE_DRAIN_WARNINGS = b
                .comment("Muestra un aviso sutil en el Action Bar cuando una transformacion pesada acorta la fusion.")
                .define("enableDrainWarnings", true);
        b.pop();
        COMMON_SPEC = b.build();
    }

    private BetterFusionConfig() {}
}

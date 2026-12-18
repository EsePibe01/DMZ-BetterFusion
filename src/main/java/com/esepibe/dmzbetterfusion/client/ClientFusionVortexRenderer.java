package com.esepibe.dmzbetterfusion.client;

import com.dragonminez.client.render.util.IrisCompat;
import com.esepibe.dmzbetterfusion.DmzBetterFusionMod;
import com.esepibe.dmzbetterfusion.config.BetterFusionConfig;
import com.esepibe.dmzbetterfusion.network.FusionVortexS2C;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static com.esepibe.dmzbetterfusion.client.VortexPrimitives.*;

@Mod.EventBusSubscriber(modid = DmzBetterFusionMod.MOD_ID, value = Dist.CLIENT)
public final class ClientFusionVortexRenderer {

    private static final ResourceLocation SOFT_GLOW_TEX =
            new ResourceLocation(DmzBetterFusionMod.MOD_ID, "textures/vfx/soft_glow.png");

    private static final float[][] BROLY_PALETTE = new float[][]{
            {0.05f, 0.86f, 1.00f},
            {1.00f, 0.78f, 0.10f},
            {0.98f, 0.14f, 0.58f},
            {1.00f, 0.40f, 0.05f},
            {0.16f, 0.44f, 1.00f},
            {0.70f, 0.18f, 1.00f}
    };

    private static final float[][] BROLY_INNER_PALETTE = new float[][]{
            {0.22f, 0.96f, 0.84f},
            {1.00f, 0.90f, 0.32f},
            {1.00f, 0.28f, 0.76f},
            {0.38f, 0.62f, 1.00f}
    };

    private static final float[][] POTHARA_GOOD_PALETTE = new float[][]{
            {1.00f, 0.82f, 0.14f},
            {0.10f, 0.52f, 1.00f},
            {0.08f, 0.88f, 1.00f},
            {1.00f, 0.64f, 0.08f}
    };

    private static final float[][] POTHARA_EVIL_PALETTE = new float[][]{
            {0.16f, 0.96f, 0.46f},
            {0.72f, 0.16f, 0.98f},
            {0.98f, 0.14f, 0.50f},
            {1.00f, 0.86f, 0.28f}
    };

    private static final float[][] BEETLE_DAIMA_PALETTE = new float[][]{
            {1.00f, 0.84f, 0.18f},
            {0.18f, 0.96f, 0.62f},
            {1.00f, 0.48f, 0.10f},
            {0.30f, 0.92f, 1.00f}
    };

    private static final float[] DBGT_CRIMSON_GOLD = new float[]{1.00f, 0.22f, 0.26f};
    private static final float[] DAIMA_GLOW_MOTE = new float[]{1.00f, 0.94f, 0.56f};

    private static final float[] SILHOUETTE_METAMORU = new float[]{1.00f, 0.96f, 0.74f};
    private static final float[] SILHOUETTE_POTHARA_GOOD = new float[]{1.00f, 0.92f, 0.34f};
    private static final float[] SILHOUETTE_POTHARA_EVIL = new float[]{0.76f, 1.00f, 0.82f};
    private static final float[] SILHOUETTE_BEETLE = new float[]{0.92f, 1.00f, 0.62f};

    private static final class ActiveVortex {
        double x;
        double y;
        double z;
        final int leaderEntityId;
        final int maxTicks;
        final byte style;
        final ResourceKey<Level> dimension;
        int ageTicks = 0;

        ActiveVortex(double x, double y, double z, int leaderEntityId, int maxTicks, byte style, ResourceKey<Level> dimension) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.leaderEntityId = leaderEntityId;
            this.maxTicks = maxTicks;
            this.style = style;
            this.dimension = dimension;
        }
    }

    private static final List<ActiveVortex> VORTICES = new CopyOnWriteArrayList<>();

    private ClientFusionVortexRenderer() {}

    public static void spawn(double x, double y, double z, int leaderEntityId, int durationTicks, byte style) {
        if (!BetterFusionConfig.ENABLE_FUSION_VFX.get()) return;
        if (leaderEntityId >= 0) {
            VORTICES.removeIf(v -> v.leaderEntityId == leaderEntityId);
        }
        while (VORTICES.size() >= 6) {
            VORTICES.remove(0);
        }
        Minecraft mc = Minecraft.getInstance();
        ResourceKey<Level> dim = mc.level != null ? mc.level.dimension() : null;
        VORTICES.add(new ActiveVortex(x, y, z, leaderEntityId, durationTicks, style, dim));
    }

    public static void clear() {
        VORTICES.clear();
    }

    public static float getSilhouetteAlpha(int entityId, float partialTick) {
        if (VORTICES.isEmpty() || !BetterFusionConfig.ENABLE_SILHOUETTE_REVEAL.get()) return 0.0f;
        for (ActiveVortex v : VORTICES) {
            if (v.leaderEntityId == entityId) {
                float progress = Mth.clamp((v.ageTicks + partialTick) / (float) v.maxTicks, 0.0f, 1.0f);
                if (progress < 0.08f) {
                    return smoothstep(0.0f, 0.08f, progress);
                } else if (progress < 0.44f) {
                    return 1.0f;
                } else if (progress < 0.86f) {
                    float t = smoothstep(0.44f, 0.86f, progress);
                    float inv = 1.0f - t;
                    return inv * inv;
                }
                return 0.0f;
            }
        }
        return 0.0f;
    }

    public static float[] getActiveSilhouetteColor() {
        if (VORTICES.isEmpty() || !BetterFusionConfig.ENABLE_SILHOUETTE_REVEAL.get()) return null;
        for (ActiveVortex v : VORTICES) {
            if (v.leaderEntityId >= 0) {
                float progress = Mth.clamp(v.ageTicks / (float) v.maxTicks, 0.0f, 1.0f);
                if (progress < 0.86f) {
                    return resolveSilhouetteColor(v.style);
                }
            }
        }
        return null;
    }

    public static float[] getSilhouetteColorForEntity(int entityId) {
        if (VORTICES.isEmpty() || !BetterFusionConfig.ENABLE_SILHOUETTE_REVEAL.get()) return null;
        for (ActiveVortex v : VORTICES) {
            if (v.leaderEntityId == entityId) {
                return resolveSilhouetteColor(v.style);
            }
        }
        return null;
    }

    private static float[] resolveSilhouetteColor(byte style) {
        if (style == FusionVortexS2C.STYLE_POTHARA_EVIL) return SILHOUETTE_POTHARA_EVIL;
        if (style == FusionVortexS2C.STYLE_POTHARA_GOOD) return SILHOUETTE_POTHARA_GOOD;
        if (style == FusionVortexS2C.STYLE_BEETLE) return SILHOUETTE_BEETLE;
        return SILHOUETTE_METAMORU;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        VORTICES.clear();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || VORTICES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() || mc.level == null) return;

        ResourceKey<Level> curDim = mc.level.dimension();
        Iterator<ActiveVortex> it = VORTICES.iterator();
        while (it.hasNext()) {
            ActiveVortex v = it.next();
            if (v.dimension != null && !v.dimension.equals(curDim)) {
                VORTICES.remove(v);
                continue;
            }
            v.ageTicks++;
            if (v.leaderEntityId >= 0) {
                Entity e = mc.level.getEntity(v.leaderEntityId);
                if (e != null && e.isAlive()) {
                    v.x = Mth.lerp(0.35, v.x, e.getX());
                    v.y = Mth.lerp(0.35, v.y, e.getY());
                    v.z = Mth.lerp(0.35, v.z, e.getZ());
                }
            }
            if (v.ageTicks >= v.maxTicks) {
                VORTICES.remove(v);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (VORTICES.isEmpty() || IrisCompat.isRenderingShadowPass()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        PoseStack poseStack = event.getPoseStack();
        Camera camera = event.getCamera();
        Vec3 camPos = camera.getPosition();
        Vector3f camRight = camera.getLeftVector().mul(-1.0f, new Vector3f());
        Vector3f camUp = new Vector3f(camera.getUpVector());
        float partialTick = event.getPartialTick();
        ResourceKey<Level> curDim = mc.level.dimension();

        // PASS 1: 3D Feathered Ribbons, Columns, Halos, Rings & Flames (POSITION_COLOR)
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        for (ActiveVortex v : VORTICES) {
            if (v.dimension != null && !v.dimension.equals(curDim)) continue;
            float age = v.ageTicks + partialTick;
            if (age >= v.maxTicks) continue;

            double camDist = computeCamDist(camPos, v);
            float camDamp = computeCamDamp(camDist);

            poseStack.pushPose();
            poseStack.translate(v.x - camPos.x, v.y - camPos.y, v.z - camPos.z);
            Matrix4f matrix = poseStack.last().pose();

            if (v.style == FusionVortexS2C.STYLE_METAMORU) {
                renderBrolyMetamoruAnime(buffer, matrix, age, v.maxTicks, camDamp);
            } else if (v.style == FusionVortexS2C.STYLE_BEETLE) {
                renderBeetleDaimaAnime(buffer, matrix, age, v.maxTicks, camDamp);
            } else {
                renderPotharaAnime(buffer, matrix, age, v.maxTicks, camDamp, v.style == FusionVortexS2C.STYLE_POTHARA_EVIL);
            }

            if (camDist > 1.35) {
                renderAnimeKiFlameRing(buffer, matrix, age, age / (float) v.maxTicks, camDamp, resolvePalette(v.style));
            }

            poseStack.popPose();
        }
        tesselator.end();

        // PASS 2: Soft Radial Billboard Glows & Floating Energy Motes (POSITION_COLOR_TEX with soft_glow.png)
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, SOFT_GLOW_TEX);
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);

        for (ActiveVortex v : VORTICES) {
            if (v.dimension != null && !v.dimension.equals(curDim)) continue;
            float age = v.ageTicks + partialTick;
            if (age >= v.maxTicks) continue;

            float camDamp = computeCamDamp(computeCamDist(camPos, v));
            float progress = Mth.clamp(age / (float) v.maxTicks, 0.0f, 1.0f);
            float[][] pal = resolvePalette(v.style);

            poseStack.pushPose();
            poseStack.translate(v.x - camPos.x, v.y - camPos.y, v.z - camPos.z);
            Matrix4f matrix = poseStack.last().pose();

            renderSoftBillboardMotes(buffer, matrix, age, progress, camDamp, camRight, camUp, pal, v.style);

            poseStack.popPose();
        }
        tesselator.end();

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static double computeCamDist(Vec3 camPos, ActiveVortex v) {
        double dx = camPos.x - v.x;
        double dy = camPos.y - (v.y + 1.25);
        double dz = camPos.z - v.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static float computeCamDamp(double camDist) {
        float t = smoothstep(0.45f, 4.20f, (float) camDist);
        return Mth.lerp(t, 0.22f, 1.0f);
    }

    private static float[][] resolvePalette(byte style) {
        if (style == FusionVortexS2C.STYLE_POTHARA_EVIL) return POTHARA_EVIL_PALETTE;
        if (style == FusionVortexS2C.STYLE_POTHARA_GOOD) return POTHARA_GOOD_PALETTE;
        if (style == FusionVortexS2C.STYLE_BEETLE) return BEETLE_DAIMA_PALETTE;
        return BROLY_PALETTE;
    }

    private static void renderSoftBillboardMotes(
            VertexConsumer vc, Matrix4f mat,
            float age, float progress, float camDamp,
            Vector3f right, Vector3f up, float[][] pal, byte style
    ) {
        // Convergence orbs during Act 1 for Pothara & Beetle
        if (style != FusionVortexS2C.STYLE_METAMORU && progress < 0.28f) {
            float ct = easeOutCubic(Mth.clamp(progress / 0.24f, 0.0f, 1.0f));
            float pullAlpha = smoothstep(0.0f, 0.05f, progress) * (1.0f - smoothstep(0.18f, 0.28f, progress)) * camDamp * 0.95f;
            float dist = Mth.lerp(ct, style == FusionVortexS2C.STYLE_BEETLE ? 6.4f : 7.6f, 1.7f);
            float dir = (style == FusionVortexS2C.STYLE_POTHARA_EVIL) ? -1.0f : 1.0f;
            float ang = ct * (style == FusionVortexS2C.STYLE_BEETLE ? 2.2f : 1.35f) * dir;
            renderBillboardGlow(vc, mat, Mth.cos(ang) * dist, 1.45f, Mth.sin(ang) * dist, 0.72f, right, up, pal[0], pullAlpha);
            renderBillboardGlow(vc, mat, Mth.cos(ang + Mth.PI) * dist, 1.45f, Mth.sin(ang + Mth.PI) * dist, 0.72f, right, up, pal[1], pullAlpha);
        }

        // Special Zamasu Fusion Halo Rim Glow Nodes (soft divine orbs orbiting the halo)
        if (style == FusionVortexS2C.STYLE_POTHARA_EVIL) {
            float hIn = smoothstep(0.14f, 0.28f, progress);
            float hOut = 1.0f - smoothstep(0.68f, 0.98f, progress);
            float hAlpha = hIn * hOut * camDamp * 0.88f;
            if (hAlpha > 0.01f) {
                float expandH = 1.0f + easeOutCubic(Mth.clamp((progress - 0.66f) / 0.34f, 0.0f, 1.0f)) * 0.95f;
                float zR = 4.35f * expandH;
                float tilt = 1.32f;
                float cosT = Mth.cos(tilt);
                float sinT = Mth.sin(tilt);
                float spin = age * 0.055f;
                for (int n = 0; n < 8; n++) {
                    float a = (Mth.TWO_PI * n / 8.0f) + spin;
                    float nx = Mth.cos(a) * zR;
                    float nz = Mth.sin(a) * zR;
                    float ny = 4.55f + nz * sinT;
                    nz *= cosT;
                    float pulse = 0.72f + 0.28f * Mth.sin(age * 0.28f + n * 0.9f);
                    renderBillboardGlow(vc, mat, nx, ny, nz, 0.52f * pulse, right, up, POTHARA_EVIL_PALETTE[3], hAlpha * pulse);
                }
            }
        }

        // Floating luminous soft-glow motes / rising energy embers
        float fadeIn = smoothstep(0.14f, 0.30f, progress);
        float fadeOut = 1.0f - smoothstep(0.74f, 1.00f, progress);
        float alpha = fadeIn * fadeOut * camDamp * 0.86f;
        if (alpha <= 0.01f) return;

        float expand = 1.0f + easeOutCubic(Mth.clamp((progress - 0.66f) / 0.34f, 0.0f, 1.0f)) * 1.10f;
        float[] colA = (style == FusionVortexS2C.STYLE_METAMORU) ? DAIMA_GLOW_MOTE : pal[0];
        float[] colB = (style == FusionVortexS2C.STYLE_METAMORU) ? BROLY_PALETTE[0] : pal[2];

        int count = (style == FusionVortexS2C.STYLE_POTHARA_GOOD || style == FusionVortexS2C.STYLE_POTHARA_EVIL) ? 28 : 22;
        for (int i = 0; i < count; i++) {
            float speed = (style == FusionVortexS2C.STYLE_POTHARA_GOOD) ? (0.032f + (i % 5) * 0.008f) : (0.022f + (i % 5) * 0.006f);
            float phase = ((age * speed) + i * 0.27f) % 1.0f;
            float ang = (i * 2.39996f) + age * (0.055f + (i % 3) * 0.018f);
            float r = (2.45f + (i % 5) * 0.66f) * expand + Mth.sin(age * 0.14f + i) * 0.24f;
            float y = 0.40f + phase * 13.5f;
            float twinkle = 0.48f + 0.52f * Mth.sin(age * 0.34f + i * 1.9f);
            float mAlpha = Mth.sin(phase * Mth.PI) * alpha * twinkle;
            float sz = 0.24f + (i % 3) * 0.12f;
            float[] col = (i % 2 == 0) ? colA : colB;
            renderBillboardGlow(vc, mat, Mth.cos(ang) * r, y, Mth.sin(ang) * r, sz, right, up, col, mAlpha);
        }
    }

    private static void renderAnimeKiFlameRing(VertexConsumer vc, Matrix4f mat, float age, float progress, float camDamp, float[][] pal) {
        float fadeIn = smoothstep(0.08f, 0.20f, progress);
        float dissolve = smoothstep(0.62f, 0.96f, progress);
        float alpha = fadeIn * (1.0f - dissolve) * (1.0f - dissolve) * camDamp * 0.86f;
        if (alpha <= 0.01f) return;

        int flames = 14;
        float expand = 1.0f + easeOutCubic(dissolve) * 0.75f;
        for (int i = 0; i < flames; i++) {
            float cycle = ((age * (0.09f + (i % 4) * 0.02f)) + i * 0.37f) % 1.0f;
            float ang = (Mth.TWO_PI * i / flames) + Mth.sin(age * 0.15f + i) * 0.08f;
            float r = (1.15f + (i % 3) * 0.28f) * expand;
            float yBase = 0.08f + cycle * 0.45f;
            float height = (1.8f + (i % 4) * 0.65f) * (1.0f - cycle * 0.35f) * (1.0f - dissolve * 0.45f);
            float halfW = (0.20f + (i % 2) * 0.08f) * (1.0f - cycle * 0.4f);

            float fAlpha = Mth.sin(cycle * Mth.PI) * alpha;
            if (fAlpha <= 0.01f) continue;

            float[] col = pal[i % pal.length];
            float hr = Mth.lerp(0.45f, col[0], 1.0f);
            float hg = Mth.lerp(0.45f, col[1], 0.98f);
            float hb = Mth.lerp(0.45f, col[2], 0.85f);

            float cx = Mth.cos(ang) * r;
            float cz = Mth.sin(ang) * r;
            float tx = -Mth.sin(ang) * halfW;
            float tz = Mth.cos(ang) * halfW;
            float tipDrift = Mth.sin(age * 0.35f + i * 1.7f) * 0.16f;
            float tipX = cx + Mth.cos(ang + tipDrift) * 0.18f;
            float tipZ = cz + Mth.sin(ang + tipDrift) * 0.18f;

            vc.vertex(mat, cx - tx, yBase, cz - tz).color(col[0], col[1], col[2], 0.0f).endVertex();
            vc.vertex(mat, cx, yBase, cz).color(hr, hg, hb, fAlpha).endVertex();
            vc.vertex(mat, tipX, yBase + height, tipZ).color(col[0], col[1], col[2], 0.0f).endVertex();
            vc.vertex(mat, cx - tx * 0.35f, yBase + height * 0.55f, cz - tz * 0.35f).color(col[0], col[1], col[2], 0.0f).endVertex();

            vc.vertex(mat, cx, yBase, cz).color(hr, hg, hb, fAlpha).endVertex();
            vc.vertex(mat, cx + tx, yBase, cz + tz).color(col[0], col[1], col[2], 0.0f).endVertex();
            vc.vertex(mat, cx + tx * 0.35f, yBase + height * 0.55f, cz + tz * 0.35f).color(col[0], col[1], col[2], 0.0f).endVertex();
            vc.vertex(mat, tipX, yBase + height, tipZ).color(col[0], col[1], col[2], 0.0f).endVertex();
        }
    }

    private static void renderBrolyMetamoruAnime(VertexConsumer vc, Matrix4f mat, float age, int maxTicks, float camDamp) {
        float progress = Mth.clamp(age / (float) maxTicks, 0.0f, 1.0f);

        // Choreographed ignition ring right as the Impact Frame snaps open
        if (progress >= 0.10f && progress < 0.32f) {
            float it = Mth.clamp((progress - 0.10f) / 0.22f, 0.0f, 1.0f);
            float igAlpha = Mth.sin(it * Mth.PI) * camDamp;
            float ringR = 2.4f + easeOutCubic(it) * 6.8f;
            renderFeatheredFlatRing(vc, mat, 1.25f, ringR, 0.65f, BROLY_PALETTE[0], igAlpha * 0.78f);
            renderFeatheredFlatRing(vc, mat, 1.25f, ringR * 0.78f, 0.45f, BROLY_PALETTE[1], igAlpha * 0.72f);
        }

        // Vortex bursts smoothly as the Impact Frame releases (0.12 -> 0.24)
        float fadeIn = smoothstep(0.10f, 0.24f, progress);
        float dissolveT = smoothstep(0.66f, 1.00f, progress);
        float fadeOut = (1.0f - dissolveT) * (1.0f - dissolveT);
        float masterAlpha = fadeIn * fadeOut * camDamp;
        if (masterAlpha <= 0.006f) return;

        float auroraFade = 1.0f - smoothstep(0.58f, 0.88f, progress);
        float widthScale = Mth.lerp(dissolveT, 1.0f, 0.32f);
        float heightGrow = easeOutCubic(Mth.clamp((progress - 0.08f) / 0.22f, 0.10f, 1.0f));
        float maxHeight = (24.0f + dissolveT * 4.5f) * heightGrow;

        float radiusMult = 1.0f;
        float spinBoost = 1.0f;
        if (progress > 0.60f && progress <= 0.72f) {
            float t = (progress - 0.60f) / 0.12f;
            float s = Mth.sin(t * Mth.PI);
            radiusMult = 1.0f - 0.18f * s;
            spinBoost = 1.0f + 0.35f * s;
        } else if (progress > 0.72f) {
            float t = easeOutCubic(Mth.clamp((progress - 0.72f) / 0.28f, 0.0f, 1.0f));
            radiusMult = 1.0f + t * 1.45f;
            spinBoost = Mth.lerp(t, 1.0f, 0.55f);
        }

        float spin = age * 0.42f * spinBoost;

        renderPrismaticAuroraCurtain(vc, mat, maxHeight * 0.92f, radiusMult, spin * 0.36f, age, fadeIn * auroraFade * camDamp * 0.20f);

        renderFeatheredSpiralRibbon(vc, mat, spin * 1.28f, maxHeight, 30, radiusMult, 0.92f, 0.64f * widthScale, 3.2f,
                BROLY_PALETTE[1], BROLY_PALETTE[3], BROLY_PALETTE[0], masterAlpha * 0.92f, age, 101);
        renderFeatheredSpiralRibbon(vc, mat, spin * 1.28f + Mth.PI, maxHeight, 30, radiusMult, 0.92f, 0.64f * widthScale, 3.2f,
                BROLY_PALETTE[4], BROLY_PALETTE[0], BROLY_PALETTE[5], masterAlpha * 0.92f, age, 202);

        for (int r = 0; r < 6; r++) {
            float[] colA = BROLY_PALETTE[r % BROLY_PALETTE.length];
            float[] colB = BROLY_PALETTE[(r + 1) % BROLY_PALETTE.length];
            float[] colC = BROLY_PALETTE[(r + 2) % BROLY_PALETTE.length];
            float baseAngle = (Mth.TWO_PI * r / 6.0f) + spin * (r % 2 == 0 ? 1.0f : 1.16f);
            float ribbonHalfH = (r % 2 == 0 ? 0.56f : 0.42f) * widthScale;
            renderFeatheredSpiralRibbon(vc, mat, baseAngle, maxHeight, 26, radiusMult, 1.07f, ribbonHalfH, 2.8f + (r % 3) * 0.28f,
                    colA, colB, colC, masterAlpha * 0.78f, age, r);
        }

        for (int r = 0; r < 4; r++) {
            float[] colA = BROLY_INNER_PALETTE[r % BROLY_INNER_PALETTE.length];
            float[] colB = BROLY_PALETTE[(r * 2 + 1) % BROLY_PALETTE.length];
            float[] colC = BROLY_INNER_PALETTE[(r + 2) % BROLY_INNER_PALETTE.length];
            float baseAngle = (Mth.TWO_PI * r / 4.0f) + spin * 1.54f + 0.5f;
            renderFeatheredSpiralRibbon(vc, mat, baseAngle, maxHeight * 0.88f, 22, radiusMult, 0.82f, 0.28f, 3.5f,
                    colA, colB, colC, masterAlpha * 0.68f, age, r + 10);
        }

        for (int ring = 0; ring < 5; ring++) {
            float ringPhase = ((age * 0.056f) + ring * 0.20f) % 1.0f;
            float ringY = 0.45f + ringPhase * maxHeight * 0.88f;
            float ringR = funnelRadius(ringPhase) * radiusMult * 1.08f;
            float ringAlpha = Mth.sin(ringPhase * Mth.PI) * masterAlpha * 0.50f;
            float tilt = Mth.sin(age * 0.14f + ring * 1.3f) * 0.24f;
            float[] col = BROLY_PALETTE[(ring + (int) (age * 0.16f)) % BROLY_PALETTE.length];
            renderFeatheredTiltedRing(vc, mat, ringY, ringR, 0.42f, tilt, spin * 0.6f + ring, col, ringAlpha);
        }

        for (int s = 0; s < 18; s++) {
            float phase = ((age * (0.048f + (s % 4) * 0.012f)) + s * 0.19f) % 1.0f;
            float yBot = 0.35f + phase * maxHeight * 0.86f;
            float streakLen = 1.05f + (s % 3) * 0.48f;
            float r = funnelRadius(phase) * radiusMult * (1.10f + (s % 3) * 0.08f);
            float ang = (s * 2.39996f) + spin * 1.40f + phase * Mth.TWO_PI * 1.8f;
            float[] col = BROLY_PALETTE[s % BROLY_PALETTE.length];
            float sAlpha = Mth.sin(phase * Mth.PI) * masterAlpha * 0.74f;
            renderEnergyShard(vc, mat, ang, r, yBot, streakLen, 0.09f, col, sAlpha);
        }

        float groundR = (2.90f + Mth.sin(age * 0.28f) * 0.28f) * radiusMult;
        renderFeatheredFlatRing(vc, mat, 0.14f, groundR * 1.15f, 0.54f, BROLY_PALETTE[0], masterAlpha * 0.48f);
        renderFeatheredFlatRing(vc, mat, 0.18f, groundR * 0.88f, 0.38f, BROLY_PALETTE[1], masterAlpha * 0.56f);
        renderFeatheredFlatRing(vc, mat, 0.21f, groundR * 1.38f, 0.36f, BROLY_PALETTE[2], masterAlpha * 0.40f);

        if (progress > 0.71f) {
            float bt = Mth.clamp((progress - 0.71f) / 0.29f, 0.0f, 1.0f);
            float burstAlpha = (1.0f - bt) * (1.0f - bt) * camDamp;
            float pillarR = 2.85f + easeOutCubic(bt) * 2.2f;
            for (int p = 0; p < 8; p++) {
                float pAng = (Mth.TWO_PI * p / 8.0f) + bt * 0.8f;
                float[] pc = BROLY_PALETTE[p % BROLY_PALETTE.length];
                renderFeatheredVerticalBeam(vc, mat, Mth.cos(pAng) * pillarR, Mth.sin(pAng) * pillarR, pAng, 0.2f, 34.0f, 0.48f, pc, burstAlpha * 0.52f);
            }
            float waveR = 2.8f + easeOutCubic(bt) * 12.5f;
            renderFeatheredFlatRing(vc, mat, 0.26f, waveR, 1.08f * (1.0f - bt * 0.35f), BROLY_PALETTE[0], burstAlpha * 0.78f);
            renderFeatheredFlatRing(vc, mat, 0.32f, waveR * 0.82f, 0.74f * (1.0f - bt * 0.35f), BROLY_PALETTE[1], burstAlpha * 0.72f);
            renderFeatheredFlatRing(vc, mat, 2.2f + bt * 3.5f, waveR * 0.72f, 0.60f * (1.0f - bt * 0.35f), BROLY_PALETTE[2], burstAlpha * 0.54f);
        }

        renderFeatheredSpiralRibbon(vc, mat, -spin * 0.95f, maxHeight * 0.78f, 20, radiusMult, 1.14f, 0.24f * widthScale, 2.4f,
                DBGT_CRIMSON_GOLD, BROLY_PALETTE[1], DBGT_CRIMSON_GOLD, masterAlpha * 0.44f, age, 404);
    }

    private static void renderPotharaAnime(VertexConsumer vc, Matrix4f mat, float age, int maxTicks, float camDamp, boolean evil) {
        if (evil) {
            renderPotharaZamasuAnime(vc, mat, age, maxTicks, camDamp);
        } else {
            renderPotharaVegettoAnime(vc, mat, age, maxTicks, camDamp);
        }
    }

    /**
     * REMAKE — Pothara Bueno (Vegetto):
     * Act 1: Choque magnético de dos cometas (Dorado Goku + Azul Real Vegeta) con estelas cruzadas.
     * Act 2: Catedral de Luz Eléctrica con velo translúcido, doble hélice relámpago contrarrotante,
     *        columnas divinas con núcleo brillante y aros cruzados de alta velocidad.
     * Act 3: Doble onda expansiva de presión divina y disipación limpia en ascenso.
     */
    private static void renderPotharaVegettoAnime(VertexConsumer vc, Matrix4f mat, float age, int maxTicks, float camDamp) {
        float progress = Mth.clamp(age / (float) maxTicks, 0.0f, 1.0f);
        float dissolveT = smoothstep(0.64f, 1.00f, progress);
        float fadeOut = (1.0f - dissolveT) * (1.0f - dissolveT);
        float[][] pal = POTHARA_GOOD_PALETTE;

        // ACT 1 (0.00 -> 0.26): High-speed twin magnetic comet collision
        if (progress < 0.26f) {
            float ct = easeOutCubic(Mth.clamp(progress / 0.22f, 0.0f, 1.0f));
            float pullIn = smoothstep(0.0f, 0.04f, progress);
            float pullOut = 1.0f - smoothstep(0.16f, 0.26f, progress);
            float pullAlpha = pullIn * pullOut * camDamp * 0.94f;
            float dist = Mth.lerp(ct, 8.2f, 1.45f);
            float pullAng = ct * 1.95f;

            renderMagneticPullTrail(vc, mat, pullAng, dist, 1.35f, pal[0], pullAlpha);
            renderMagneticPullTrail(vc, mat, pullAng + Mth.PI, dist, 1.35f, pal[1], pullAlpha);
            renderMagneticPullTrail(vc, mat, pullAng + 0.28f, dist * 1.12f, 1.95f, pal[2], pullAlpha * 0.72f);
            renderMagneticPullTrail(vc, mat, pullAng + Mth.PI + 0.28f, dist * 1.12f, 1.95f, pal[3], pullAlpha * 0.72f);
        }

        // Ignition lens ring right as Impact Frame releases
        if (progress >= 0.10f && progress < 0.30f) {
            float it = Mth.clamp((progress - 0.10f) / 0.20f, 0.0f, 1.0f);
            float igAlpha = Mth.sin(it * Mth.PI) * camDamp;
            float lensR = 2.0f + easeOutCubic(it) * 7.8f;
            renderFeatheredFlatRing(vc, mat, 1.35f, lensR, 0.72f, pal[0], igAlpha * 0.82f);
            renderFeatheredFlatRing(vc, mat, 1.35f, lensR * 0.74f, 0.44f, pal[2], igAlpha * 0.76f);
        }

        // ACT 2 (0.12 -> 1.00): Electric Cathedral of Light
        float pillarIn = smoothstep(0.11f, 0.23f, progress);
        float masterAlpha = pillarIn * fadeOut * camDamp;
        if (masterAlpha <= 0.006f) return;

        float expandT = easeOutCubic(Mth.clamp((progress - 0.66f) / 0.34f, 0.0f, 1.0f));
        float expand = 1.0f + expandT * 1.18f;
        float widthScale = Mth.lerp(dissolveT, 1.0f, 0.22f);
        float maxHeight = (29.0f + dissolveT * 5.0f) * easeOutCubic(Mth.clamp((progress - 0.11f) / 0.18f, 0.15f, 1.0f));
        float baseRadius = 2.55f * expand;

        // 1. Soft translucent divine light veil (hollow cylinder around the warrior)
        float veilFade = 1.0f - smoothstep(0.56f, 0.86f, progress);
        renderPotaraLightVeil(vc, mat, maxHeight * 0.88f, baseRadius * 0.96f, age * 0.08f, age, pillarIn * veilFade * camDamp * 0.18f, pal[0], pal[1]);

        // 2. 10 Tall Vertical Divine Columns with alternating Gold & Royal Blue spines
        for (int i = 0; i < 10; i++) {
            float ang = (Mth.TWO_PI * i / 10.0f) + age * 0.045f;
            float[] c = (i % 2 == 0) ? pal[0] : pal[1];
            float pulse = 0.86f + 0.14f * Mth.sin(age * 0.26f + i * 1.2f);
            float halfW = (i % 2 == 0 ? 0.38f : 0.26f) * widthScale * pulse;
            renderFeatheredVerticalBeam(vc, mat, Mth.cos(ang) * baseRadius, Mth.sin(ang) * baseRadius, ang, 0.15f, maxHeight, halfW, c, masterAlpha * 0.80f);
        }

        // 3. Twin Counter-Rotating Electric Helices coiling up the pillar (signature Vegetto energy surge!)
        float spin = age * 0.38f;
        renderFeatheredSpiralRibbon(vc, mat, spin * 1.15f, maxHeight * 0.86f, 26, expand, 0.94f, 0.36f * widthScale, 2.8f,
                pal[0], pal[2], pal[0], masterAlpha * 0.86f, age, 501);
        renderFeatheredSpiralRibbon(vc, mat, -spin * 1.10f + Mth.PI, maxHeight * 0.86f, 26, expand, 0.98f, 0.34f * widthScale, 2.8f,
                pal[1], pal[2], pal[3], masterAlpha * 0.82f, age, 502);

        // 4. 8 High-Voltage Potara Lightning Bolts crackling sharply around the shaft
        float boltFade = 1.0f - smoothstep(0.56f, 0.86f, progress);
        if (boltFade > 0.02f) {
            int boltStep = ((int) age) / 2;
            for (int b = 0; b < 8; b++) {
                float boltAngle = (Mth.TWO_PI * b / 8.0f) + boltStep * 0.92f;
                float[] c = (b % 2 == 0) ? pal[2] : pal[0];
                renderBranchingLightningBolt(vc, mat, boltAngle, baseRadius * 1.08f, Math.min(maxHeight, 17.5f), boltStep + b * 23, c, masterAlpha * boltFade * 0.78f);
            }
        }

        // 5. Sleek Crossed Vegetto Orbiting Rings + Ascending Pressure Waves
        float haloR = 3.30f * expand;
        renderFeatheredTiltedRing(vc, mat, 2.15f, haloR, 0.30f * widthScale, 0.52f, age * 0.18f, pal[0], masterAlpha * 0.76f);
        renderFeatheredTiltedRing(vc, mat, 2.15f, haloR * 0.90f, 0.26f * widthScale, -0.52f, -age * 0.22f, pal[2], masterAlpha * 0.72f);

        for (int r = 0; r < 3; r++) {
            float rPhase = ((age * 0.064f) + r * 0.333f) % 1.0f;
            float rY = 0.40f + rPhase * Math.min(maxHeight * 0.72f, 15.0f);
            float rAlpha = Mth.sin(rPhase * Mth.PI) * masterAlpha * 0.58f;
            renderFeatheredFlatRing(vc, mat, rY, baseRadius * (1.16f + rPhase * 0.12f), Math.max(0.14f, 0.42f * widthScale), pal[r % 3], rAlpha);
        }

        // Ground wind ripples
        float ripplePulse = 1.0f + 0.06f * Mth.sin(age * 0.24f);
        renderFeatheredFlatRing(vc, mat, 0.14f, baseRadius * 1.32f * ripplePulse, 0.54f * widthScale, pal[0], masterAlpha * 0.58f);
        renderFeatheredFlatRing(vc, mat, 0.18f, baseRadius * 0.96f, 0.36f * widthScale, pal[1], masterAlpha * 0.52f);

        // ACT 3 (0.71 -> 1.00): Double Divine Pressure Shockwave
        if (progress > 0.71f) {
            float bt = easeOutCubic(Mth.clamp((progress - 0.71f) / 0.29f, 0.0f, 1.0f));
            float burstAlpha = (1.0f - bt) * (1.0f - bt) * camDamp;
            float waveR = 2.65f + bt * 12.2f;
            renderFeatheredFlatRing(vc, mat, 0.26f, waveR, 0.96f * (1.0f - bt * 0.42f), pal[0], burstAlpha * 0.80f);
            renderFeatheredFlatRing(vc, mat, 1.55f + bt * 2.2f, waveR * 0.80f, 0.62f * (1.0f - bt * 0.42f), pal[2], burstAlpha * 0.72f);
        }
    }

    /**
     * REMAKE — Pothara Malo (Zamasu Fusión):
     * Act 1: Convergencia divina corrupta (Carmesí Rosé de Goku Black + Esmeralda de Zamasu).
     * Act 2: Columna Celestial del Dios Absoluto con velo violeta-esmeralda, doble hélice oscura,
     *        relámpagos carmesí y un Aro Divino de Luz monumental de 16 rayos con doble anillo.
     * Act 3: Juicio Divino expansivo y disipación solemne.
     */
    private static void renderPotharaZamasuAnime(VertexConsumer vc, Matrix4f mat, float age, int maxTicks, float camDamp) {
        float progress = Mth.clamp(age / (float) maxTicks, 0.0f, 1.0f);
        float dissolveT = smoothstep(0.64f, 1.00f, progress);
        float fadeOut = (1.0f - dissolveT) * (1.0f - dissolveT);
        float[][] pal = POTHARA_EVIL_PALETTE;

        // ACT 1 (0.00 -> 0.27): Sinister graceful convergence (Emerald Zamasu + Rosé Goku Black)
        if (progress < 0.27f) {
            float ct = easeOutCubic(Mth.clamp(progress / 0.23f, 0.0f, 1.0f));
            float pullIn = smoothstep(0.0f, 0.05f, progress);
            float pullOut = 1.0f - smoothstep(0.17f, 0.27f, progress);
            float pullAlpha = pullIn * pullOut * camDamp * 0.94f;
            float dist = Mth.lerp(ct, 8.0f, 1.55f);
            float pullAng = -ct * 1.65f;

            renderMagneticPullTrail(vc, mat, pullAng, dist, 1.50f, pal[0], pullAlpha);
            renderMagneticPullTrail(vc, mat, pullAng + Mth.PI, dist, 1.50f, pal[2], pullAlpha);
            renderMagneticPullTrail(vc, mat, pullAng - 0.30f, dist * 1.10f, 2.15f, pal[1], pullAlpha * 0.70f);
            renderMagneticPullTrail(vc, mat, pullAng + Mth.PI - 0.30f, dist * 1.10f, 2.15f, pal[3], pullAlpha * 0.70f);
        }

        // ACT 2 (0.12 -> 1.00): Descent of the Absolute God
        float pillarIn = smoothstep(0.11f, 0.24f, progress);
        float masterAlpha = pillarIn * fadeOut * camDamp;
        if (masterAlpha <= 0.006f) return;

        float expandT = easeOutCubic(Mth.clamp((progress - 0.66f) / 0.34f, 0.0f, 1.0f));
        float expand = 1.0f + expandT * 1.05f;
        float widthScale = Mth.lerp(dissolveT, 1.0f, 0.24f);
        float maxHeight = (30.0f + dissolveT * 4.5f) * easeOutCubic(Mth.clamp((progress - 0.11f) / 0.20f, 0.15f, 1.0f));
        float baseRadius = 2.70f * expand;

        // 1. Regal translucent violet-emerald cathedral veil
        float veilFade = 1.0f - smoothstep(0.58f, 0.88f, progress);
        renderPotaraLightVeil(vc, mat, maxHeight * 0.90f, baseRadius * 0.98f, -age * 0.06f, age, pillarIn * veilFade * camDamp * 0.20f, pal[1], pal[0]);

        // 2. 12 Majestic Vertical Divine Columns (Emerald, Violet & Rosé)
        for (int i = 0; i < 12; i++) {
            float ang = (Mth.TWO_PI * i / 12.0f) - age * 0.032f;
            float[] c = pal[i % 3];
            float pulse = 0.88f + 0.12f * Mth.sin(age * 0.20f + i * 1.05f);
            float halfW = (i % 3 == 0 ? 0.40f : 0.25f) * widthScale * pulse;
            renderFeatheredVerticalBeam(vc, mat, Mth.cos(ang) * baseRadius, Mth.sin(ang) * baseRadius, ang, 0.16f, maxHeight, halfW, c, masterAlpha * 0.78f);
        }

        // 3. Slow, ominous twin Rosé & Emerald spiraling divine ribbons
        float spin = -age * 0.30f;
        renderFeatheredSpiralRibbon(vc, mat, spin, maxHeight * 0.84f, 24, expand, 1.02f, 0.38f * widthScale, 2.2f,
                pal[2], pal[1], pal[0], masterAlpha * 0.76f, age, 601);
        renderFeatheredSpiralRibbon(vc, mat, spin + Mth.PI, maxHeight * 0.84f, 24, expand, 1.02f, 0.36f * widthScale, 2.2f,
                pal[0], pal[3], pal[1], masterAlpha * 0.74f, age, 602);

        // 4. Grand Zamasu Fusion Divine Halo of Light (monumental 16-spoke golden halo with inner violet-rose ring)
        float zR = 4.35f * expand;
        float haloY = 4.55f;
        renderFeatheredTiltedRing(vc, mat, haloY, zR, 0.56f * widthScale, 1.32f, age * 0.055f, pal[3], masterAlpha * 0.88f);
        renderFeatheredTiltedRing(vc, mat, haloY, zR * 0.84f, 0.28f * widthScale, 1.32f, -age * 0.075f, pal[2], masterAlpha * 0.70f);
        renderFeatheredTiltedRing(vc, mat, haloY, zR * 0.70f, 0.20f * widthScale, 1.32f, age * 0.095f, pal[0], masterAlpha * 0.58f);
        renderZamasuHaloSpokes(vc, mat, haloY, zR, 1.32f, age * 0.055f, pal[3], masterAlpha * 0.84f);

        // 5. 6 Divine Rosé & Emerald Lightning Arcs
        float boltFade = 1.0f - smoothstep(0.56f, 0.86f, progress);
        if (boltFade > 0.02f) {
            int boltStep = ((int) age) / 3;
            for (int b = 0; b < 6; b++) {
                float boltAngle = (Mth.TWO_PI * b / 6.0f) - boltStep * 0.82f;
                float[] c = (b % 2 == 0) ? pal[2] : pal[0];
                renderBranchingLightningBolt(vc, mat, boltAngle, baseRadius * 1.06f, Math.min(maxHeight, 17.0f), boltStep + b * 19, c, masterAlpha * boltFade * 0.74f);
            }
        }

        // Ground divine ripples
        float ripplePulse = 1.0f + 0.05f * Mth.sin(age * 0.18f);
        renderFeatheredFlatRing(vc, mat, 0.14f, baseRadius * 1.34f * ripplePulse, 0.56f * widthScale, pal[0], masterAlpha * 0.56f);
        renderFeatheredFlatRing(vc, mat, 0.18f, baseRadius * 0.98f, 0.38f * widthScale, pal[1], masterAlpha * 0.54f);
        renderFeatheredFlatRing(vc, mat, 0.21f, baseRadius * 1.64f * ripplePulse, 0.32f * widthScale, pal[2], masterAlpha * 0.38f);

        // ACT 3 (0.72 -> 1.00): Divine Judgment Shockwave
        if (progress > 0.72f) {
            float bt = easeOutCubic(Mth.clamp((progress - 0.72f) / 0.28f, 0.0f, 1.0f));
            float burstAlpha = (1.0f - bt) * (1.0f - bt) * camDamp;
            float waveR = 2.80f + bt * 12.0f;
            renderFeatheredFlatRing(vc, mat, 0.26f, waveR, 0.96f * (1.0f - bt * 0.42f), pal[0], burstAlpha * 0.80f);
            renderFeatheredFlatRing(vc, mat, 0.32f, waveR * 0.78f, 0.62f * (1.0f - bt * 0.42f), pal[2], burstAlpha * 0.72f);
        }
    }

    private static void renderPotaraLightVeil(
            VertexConsumer vc, Matrix4f mat,
            float maxHeight, float radius, float spin, float age, float alpha,
            float[] colA, float[] colB
    ) {
        if (alpha <= 0.008f) return;
        int slices = 24;
        int stacks = 5;
        for (int s = 0; s < stacks; s++) {
            float t0 = (float) s / stacks;
            float t1 = (float) (s + 1) / stacks;
            float y0 = 0.25f + t0 * maxHeight;
            float y1 = 0.25f + t1 * maxHeight;
            float a0 = alpha * Mth.sin(t0 * Mth.PI);
            float a1 = alpha * Mth.sin(t1 * Mth.PI);

            for (int i = 0; i < slices; i++) {
                float ang0 = (Mth.TWO_PI * i / slices) + spin;
                float ang1 = (Mth.TWO_PI * (i + 1) / slices) + spin;
                float w0 = 1.0f + 0.03f * Mth.sin(ang0 * 4.0f - age * 0.20f);
                float w1 = 1.0f + 0.03f * Mth.sin(ang1 * 4.0f - age * 0.20f);

                float x00 = Mth.cos(ang0) * radius * w0, z00 = Mth.sin(ang0) * radius * w0;
                float x01 = Mth.cos(ang1) * radius * w1, z01 = Mth.sin(ang1) * radius * w1;

                float[] c = (i % 2 == 0) ? colA : colB;
                vc.vertex(mat, x00, y0, z00).color(c[0], c[1], c[2], a0).endVertex();
                vc.vertex(mat, x01, y0, z01).color(c[0], c[1], c[2], a0).endVertex();
                vc.vertex(mat, x01, y1, z01).color(c[0], c[1], c[2], a1).endVertex();
                vc.vertex(mat, x00, y1, z00).color(c[0], c[1], c[2], a1).endVertex();
            }
        }
    }

    private static void renderBeetleDaimaAnime(VertexConsumer vc, Matrix4f mat, float age, int maxTicks, float camDamp) {
        float progress = Mth.clamp(age / (float) maxTicks, 0.0f, 1.0f);
        float dissolveT = smoothstep(0.62f, 1.00f, progress);
        float fadeOut = (1.0f - dissolveT) * (1.0f - dissolveT);
        float[][] pal = BEETLE_DAIMA_PALETTE;

        if (progress < 0.26f) {
            float ct = easeOutCubic(Mth.clamp(progress / 0.22f, 0.0f, 1.0f));
            float pullAlpha = smoothstep(0.0f, 0.05f, progress) * (1.0f - smoothstep(0.16f, 0.26f, progress)) * camDamp * 0.90f;
            float dist = Mth.lerp(ct, 6.4f, 1.5f);
            float ang = ct * 2.2f;
            renderMagneticPullTrail(vc, mat, ang, dist, 1.4f, pal[0], pullAlpha);
            renderMagneticPullTrail(vc, mat, ang + Mth.PI, dist, 1.4f, pal[1], pullAlpha);
        }

        float fadeIn = smoothstep(0.10f, 0.22f, progress);
        float masterAlpha = fadeIn * fadeOut * camDamp;
        if (masterAlpha <= 0.006f) return;

        float expandT = easeOutCubic(Mth.clamp((progress - 0.66f) / 0.34f, 0.0f, 1.0f));
        float radiusMult = 0.92f + expandT * 1.15f;
        float widthScale = Mth.lerp(dissolveT, 1.0f, 0.26f);
        float maxHeight = (19.0f + dissolveT * 3.5f) * easeOutCubic(Mth.clamp((progress - 0.08f) / 0.20f, 0.14f, 1.0f));
        float spin = age * 0.48f;

        for (int r = 0; r < 4; r++) {
            float baseAng = (Mth.TWO_PI * r / 4.0f) + spin * (r % 2 == 0 ? 1.15f : -1.05f);
            renderFeatheredSpiralRibbon(vc, mat, baseAng, maxHeight, 24, radiusMult, 0.95f, 0.42f * widthScale, 2.6f,
                    pal[r % pal.length], pal[(r + 1) % pal.length], pal[(r + 2) % pal.length], masterAlpha * 0.84f, age, 300 + r);
        }

        float haloR = 3.10f * radiusMult;
        renderFeatheredTiltedRing(vc, mat, 1.95f, haloR, 0.32f * widthScale, 0.48f, age * 0.16f, pal[0], masterAlpha * 0.70f);
        renderFeatheredTiltedRing(vc, mat, 2.25f, haloR * 0.90f, 0.28f * widthScale, -0.48f, -age * 0.19f, pal[1], masterAlpha * 0.66f);

        renderFeatheredFlatRing(vc, mat, 0.14f, 2.85f * radiusMult, 0.48f * widthScale, pal[0], masterAlpha * 0.52f);
        renderFeatheredFlatRing(vc, mat, 0.18f, 2.35f * radiusMult, 0.34f * widthScale, pal[1], masterAlpha * 0.48f);

        if (progress > 0.72f) {
            float bt = easeOutCubic(Mth.clamp((progress - 0.72f) / 0.28f, 0.0f, 1.0f));
            float burstAlpha = (1.0f - bt) * (1.0f - bt) * camDamp;
            float waveR = 2.6f + bt * 10.5f;
            renderFeatheredFlatRing(vc, mat, 0.26f, waveR, 0.85f * (1.0f - bt * 0.45f), pal[0], burstAlpha * 0.75f);
            renderFeatheredFlatRing(vc, mat, 0.32f, waveR * 0.76f, 0.54f * (1.0f - bt * 0.45f), pal[1], burstAlpha * 0.68f);
        }
    }

    private static void renderPrismaticAuroraCurtain(
            VertexConsumer vc, Matrix4f mat,
            float maxHeight, float radiusMult, float spin, float age, float alpha
    ) {
        if (alpha <= 0.008f) return;
        int slices = 24;
        int stacks = 6;
        for (int s = 0; s < stacks; s++) {
            float t0 = (float) s / stacks;
            float t1 = (float) (s + 1) / stacks;
            float y0 = 0.4f + t0 * maxHeight;
            float y1 = 0.4f + t1 * maxHeight;
            float r0 = funnelRadius(t0) * radiusMult * 0.98f;
            float r1 = funnelRadius(t1) * radiusMult * 0.98f;
            float a0 = alpha * Mth.sin(t0 * Mth.PI);
            float a1 = alpha * Mth.sin(t1 * Mth.PI);

            for (int i = 0; i < slices; i++) {
                float ang0 = (Mth.TWO_PI * i / slices) + spin;
                float ang1 = (Mth.TWO_PI * (i + 1) / slices) + spin;
                float wave0 = 1.0f + 0.04f * Mth.sin(ang0 * 3.0f - age * 0.22f);
                float wave1 = 1.0f + 0.04f * Mth.sin(ang1 * 3.0f - age * 0.22f);

                float x00 = Mth.cos(ang0) * r0 * wave0, z00 = Mth.sin(ang0) * r0 * wave0;
                float x01 = Mth.cos(ang1) * r0 * wave1, z01 = Mth.sin(ang1) * r0 * wave1;
                float x10 = Mth.cos(ang0) * r1 * wave0, z10 = Mth.sin(ang0) * r1 * wave0;
                float x11 = Mth.cos(ang1) * r1 * wave1, z11 = Mth.sin(ang1) * r1 * wave1;

                float[] c0 = BROLY_PALETTE[(i / 4) % BROLY_PALETTE.length];
                float[] c1 = BROLY_PALETTE[((i / 4) + 1) % BROLY_PALETTE.length];

                vc.vertex(mat, x00, y0, z00).color(c0[0], c0[1], c0[2], a0).endVertex();
                vc.vertex(mat, x01, y0, z01).color(c1[0], c1[1], c1[2], a0).endVertex();
                vc.vertex(mat, x11, y1, z11).color(c1[0], c1[1], c1[2], a1).endVertex();
                vc.vertex(mat, x10, y1, z10).color(c0[0], c0[1], c0[2], a1).endVertex();
            }
        }
    }

    private static void renderZamasuHaloSpokes(
            VertexConsumer vc, Matrix4f mat,
            float centerY, float radius, float tiltRad, float spinRad, float[] col, float alpha
    ) {
        float cosT = Mth.cos(tiltRad);
        float sinT = Mth.sin(tiltRad);
        float rIn = radius * 0.92f;
        float rOut = radius * 1.24f;
        for (int i = 0; i < 16; i++) {
            float a = (Mth.TWO_PI * i / 16.0f) + spinRad;
            float c = Mth.cos(a), s = Mth.sin(a);
            float hw = 0.07f;
            float tx = -s * hw, tz = c * hw;

            float x0a = c * rIn - tx, z0a = s * rIn - tz;
            float x0b = c * rIn + tx, z0b = s * rIn + tz;
            float x1a = c * rOut - tx * 0.25f, z1a = s * rOut - tz * 0.25f;
            float x1b = c * rOut + tx * 0.25f, z1b = s * rOut + tz * 0.25f;

            float y0a = centerY + z0a * sinT; z0a *= cosT;
            float y0b = centerY + z0b * sinT; z0b *= cosT;
            float y1a = centerY + z1a * sinT; z1a *= cosT;
            float y1b = centerY + z1b * sinT; z1b *= cosT;

            vc.vertex(mat, x0a, y0a, z0a).color(col[0], col[1], col[2], alpha).endVertex();
            vc.vertex(mat, x0b, y0b, z0b).color(col[0], col[1], col[2], alpha).endVertex();
            vc.vertex(mat, x1b, y1b, z1b).color(col[0], col[1], col[2], 0.0f).endVertex();
            vc.vertex(mat, x1a, y1a, z1a).color(col[0], col[1], col[2], 0.0f).endVertex();
        }
    }
}

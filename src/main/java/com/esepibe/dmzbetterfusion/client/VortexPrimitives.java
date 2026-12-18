package com.esepibe.dmzbetterfusion.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class VortexPrimitives {

    private static final int RING_SEGMENTS = 36;
    private static final float[] COS_TABLE = new float[RING_SEGMENTS + 1];
    private static final float[] SIN_TABLE = new float[RING_SEGMENTS + 1];

    private static final float[] SCRATCH_C0 = new float[3];
    private static final float[] SCRATCH_C1 = new float[3];

    static {
        for (int i = 0; i <= RING_SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / RING_SEGMENTS;
            COS_TABLE[i] = Mth.cos(a);
            SIN_TABLE[i] = Mth.sin(a);
        }
    }

    private VortexPrimitives() {}

    public static float funnelRadius(float hNorm) {
        return 2.65f + (float) Math.pow(hNorm, 1.38) * 3.85f;
    }

    public static float smoothstep(float edge0, float edge1, float x) {
        float t = Mth.clamp((x - edge0) / (edge1 - edge0), 0.0f, 1.0f);
        return t * t * (3.0f - 2.0f * t);
    }

    public static float easeOutCubic(float t) {
        float inv = 1.0f - t;
        return 1.0f - inv * inv * inv;
    }

    public static void sampleThreeColor(float t, float[] a, float[] b, float[] c, float[] out) {
        if (t < 0.5f) {
            float k = t * 2.0f;
            out[0] = Mth.lerp(k, a[0], b[0]);
            out[1] = Mth.lerp(k, a[1], b[1]);
            out[2] = Mth.lerp(k, a[2], b[2]);
        } else {
            float k = (t - 0.5f) * 2.0f;
            out[0] = Mth.lerp(k, b[0], c[0]);
            out[1] = Mth.lerp(k, b[1], c[1]);
            out[2] = Mth.lerp(k, b[2], c[2]);
        }
    }

    public static void renderBillboardGlow(
            VertexConsumer vc, Matrix4f mat,
            float cx, float cy, float cz, float radius,
            Vector3f right, Vector3f up,
            float[] col, float alpha
    ) {
        if (alpha <= 0.01f || radius <= 0.005f) return;
        float rx = right.x() * radius;
        float ry = right.y() * radius;
        float rz = right.z() * radius;
        float ux = up.x() * radius;
        float uy = up.y() * radius;
        float uz = up.z() * radius;

        vc.vertex(mat, cx - rx - ux, cy - ry - uy, cz - rz - uz).color(col[0], col[1], col[2], alpha).uv(0.0f, 1.0f).endVertex();
        vc.vertex(mat, cx + rx - ux, cy + ry - uy, cz + rz - uz).color(col[0], col[1], col[2], alpha).uv(1.0f, 1.0f).endVertex();
        vc.vertex(mat, cx + rx + ux, cy + ry + uy, cz + rz + uz).color(col[0], col[1], col[2], alpha).uv(1.0f, 0.0f).endVertex();
        vc.vertex(mat, cx - rx + ux, cy - ry + uy, cz - rz + uz).color(col[0], col[1], col[2], alpha).uv(0.0f, 0.0f).endVertex();
    }

    public static void renderFeatheredFlatRing(
            VertexConsumer vc, Matrix4f mat,
            float y, float radius, float thickness,
            float[] col, float alpha
    ) {
        if (alpha <= 0.01f) return;
        float innerR = Math.max(0.2f, radius - thickness * 0.5f);
        float midR = radius;
        float outerR = radius + thickness * 0.5f;

        for (int i = 0; i < RING_SEGMENTS; i++) {
            float c0 = COS_TABLE[i], s0 = SIN_TABLE[i];
            float c1 = COS_TABLE[i + 1], s1 = SIN_TABLE[i + 1];

            vc.vertex(mat, c0 * innerR, y, s0 * innerR).color(col[0], col[1], col[2], 0.0f).endVertex();
            vc.vertex(mat, c1 * innerR, y, s1 * innerR).color(col[0], col[1], col[2], 0.0f).endVertex();
            vc.vertex(mat, c1 * midR, y, s1 * midR).color(col[0], col[1], col[2], alpha).endVertex();
            vc.vertex(mat, c0 * midR, y, s0 * midR).color(col[0], col[1], col[2], alpha).endVertex();

            vc.vertex(mat, c0 * midR, y, s0 * midR).color(col[0], col[1], col[2], alpha).endVertex();
            vc.vertex(mat, c1 * midR, y, s1 * midR).color(col[0], col[1], col[2], alpha).endVertex();
            vc.vertex(mat, c1 * outerR, y, s1 * outerR).color(col[0], col[1], col[2], 0.0f).endVertex();
            vc.vertex(mat, c0 * outerR, y, s0 * outerR).color(col[0], col[1], col[2], 0.0f).endVertex();
        }
    }

    public static void renderFeatheredTiltedRing(
            VertexConsumer vc, Matrix4f mat,
            float centerY, float radius, float thickness,
            float tiltRad, float spinRad, float[] col, float alpha
    ) {
        if (alpha <= 0.01f) return;
        float cosT = Mth.cos(tiltRad);
        float sinT = Mth.sin(tiltRad);
        float cosS = Mth.cos(spinRad);
        float sinS = Mth.sin(spinRad);
        float innerR = Math.max(0.2f, radius - thickness * 0.5f);
        float midR = radius;
        float outerR = radius + thickness * 0.5f;

        for (int i = 0; i < RING_SEGMENTS; i++) {
            float tc0 = COS_TABLE[i], ts0 = SIN_TABLE[i];
            float tc1 = COS_TABLE[i + 1], ts1 = SIN_TABLE[i + 1];
            float c0 = tc0 * cosS - ts0 * sinS;
            float s0 = ts0 * cosS + tc0 * sinS;
            float c1 = tc1 * cosS - ts1 * sinS;
            float s1 = ts1 * cosS + tc1 * sinS;

            float ix0 = c0 * innerR, iz0 = s0 * innerR;
            float mx0 = c0 * midR, mz0 = s0 * midR;
            float ox0 = c0 * outerR, oz0 = s0 * outerR;

            float ix1 = c1 * innerR, iz1 = s1 * innerR;
            float mx1 = c1 * midR, mz1 = s1 * midR;
            float ox1 = c1 * outerR, oz1 = s1 * outerR;

            float iy0 = centerY + iz0 * sinT; iz0 *= cosT;
            float my0 = centerY + mz0 * sinT; mz0 *= cosT;
            float oy0 = centerY + oz0 * sinT; oz0 *= cosT;

            float iy1 = centerY + iz1 * sinT; iz1 *= cosT;
            float my1 = centerY + mz1 * sinT; mz1 *= cosT;
            float oy1 = centerY + oz1 * sinT; oz1 *= cosT;

            vc.vertex(mat, ix0, iy0, iz0).color(col[0], col[1], col[2], 0.0f).endVertex();
            vc.vertex(mat, ix1, iy1, iz1).color(col[0], col[1], col[2], 0.0f).endVertex();
            vc.vertex(mat, mx1, my1, mz1).color(col[0], col[1], col[2], alpha).endVertex();
            vc.vertex(mat, mx0, my0, mz0).color(col[0], col[1], col[2], alpha).endVertex();

            vc.vertex(mat, mx0, my0, mz0).color(col[0], col[1], col[2], alpha).endVertex();
            vc.vertex(mat, mx1, my1, mz1).color(col[0], col[1], col[2], alpha).endVertex();
            vc.vertex(mat, ox1, oy1, oz1).color(col[0], col[1], col[2], 0.0f).endVertex();
            vc.vertex(mat, ox0, oy0, oz0).color(col[0], col[1], col[2], 0.0f).endVertex();
        }
    }

    public static void renderFeatheredSpiralRibbon(
            VertexConsumer vc, Matrix4f mat,
            float baseAngle, float maxHeight, int segments,
            float radiusMult, float layerScale, float halfHeight, float twistTurns,
            float[] colA, float[] colB, float[] colC, float alpha, float age, int seed
    ) {
        for (int i = 0; i < segments; i++) {
            float t0 = (float) i / segments;
            float t1 = (float) (i + 1) / segments;

            float y0 = 0.25f + t0 * maxHeight;
            float y1 = 0.25f + t1 * maxHeight;

            float a0 = baseAngle + t0 * Mth.TWO_PI * twistTurns;
            float a1 = baseAngle + t1 * Mth.TWO_PI * twistTurns;

            float wave0 = 1.0f + 0.06f * Mth.sin(t0 * 10.0f - age * 0.44f + seed);
            float wave1 = 1.0f + 0.06f * Mth.sin(t1 * 10.0f - age * 0.44f + seed);

            float r0 = funnelRadius(t0) * radiusMult * layerScale * wave0;
            float r1 = funnelRadius(t1) * radiusMult * layerScale * wave1;

            float x0 = Mth.cos(a0) * r0;
            float z0 = Mth.sin(a0) * r0;
            float x1 = Mth.cos(a1) * r1;
            float z1 = Mth.sin(a1) * r1;

            float env0 = Mth.sin(t0 * Mth.PI);
            float env1 = Mth.sin(t1 * Mth.PI);

            float w0 = halfHeight * (0.30f + 0.70f * env0);
            float w1 = halfHeight * (0.30f + 0.70f * env1);

            float aCore0 = alpha * (0.20f + 0.80f * env0);
            float aCore1 = alpha * (0.20f + 0.80f * env1);

            sampleThreeColor(t0, colA, colB, colC, SCRATCH_C0);
            sampleThreeColor(t1, colA, colB, colC, SCRATCH_C1);

            float hr0 = Mth.lerp(0.35f, SCRATCH_C0[0], 1.0f);
            float hg0 = Mth.lerp(0.35f, SCRATCH_C0[1], 0.98f);
            float hb0 = Mth.lerp(0.35f, SCRATCH_C0[2], 0.90f);
            float hr1 = Mth.lerp(0.35f, SCRATCH_C1[0], 1.0f);
            float hg1 = Mth.lerp(0.35f, SCRATCH_C1[1], 0.98f);
            float hb1 = Mth.lerp(0.35f, SCRATCH_C1[2], 0.90f);

            vc.vertex(mat, x0, y0 - w0, z0).color(SCRATCH_C0[0], SCRATCH_C0[1], SCRATCH_C0[2], 0.0f).endVertex();
            vc.vertex(mat, x1, y1 - w1, z1).color(SCRATCH_C1[0], SCRATCH_C1[1], SCRATCH_C1[2], 0.0f).endVertex();
            vc.vertex(mat, x1, y1, z1).color(hr1, hg1, hb1, Math.min(0.92f, aCore1 * 1.15f)).endVertex();
            vc.vertex(mat, x0, y0, z0).color(hr0, hg0, hb0, Math.min(0.92f, aCore0 * 1.15f)).endVertex();

            vc.vertex(mat, x0, y0, z0).color(hr0, hg0, hb0, Math.min(0.92f, aCore0 * 1.15f)).endVertex();
            vc.vertex(mat, x1, y1, z1).color(hr1, hg1, hb1, Math.min(0.92f, aCore1 * 1.15f)).endVertex();
            vc.vertex(mat, x1, y1 + w1, z1).color(SCRATCH_C1[0], SCRATCH_C1[1], SCRATCH_C1[2], 0.0f).endVertex();
            vc.vertex(mat, x0, y0 + w0, z0).color(SCRATCH_C0[0], SCRATCH_C0[1], SCRATCH_C0[2], 0.0f).endVertex();
        }
    }

    public static void renderFeatheredVerticalBeam(
            VertexConsumer vc, Matrix4f mat,
            float bx, float bz, float ang, float yBot, float yTop, float halfW,
            float[] col, float alpha
    ) {
        if (alpha <= 0.01f) return;
        float tx = -Mth.sin(ang) * halfW;
        float tz = Mth.cos(ang) * halfW;
        float aTop = alpha * 0.06f;

        float hr = Mth.lerp(0.38f, col[0], 1.0f);
        float hg = Mth.lerp(0.38f, col[1], 0.98f);
        float hb = Mth.lerp(0.38f, col[2], 0.90f);
        float aCoreTop = aTop * 1.25f;

        vc.vertex(mat, bx - tx, yBot, bz - tz).color(col[0], col[1], col[2], 0.0f).endVertex();
        vc.vertex(mat, bx, yBot, bz).color(hr, hg, hb, Math.min(0.92f, alpha * 1.12f)).endVertex();
        vc.vertex(mat, bx, yTop, bz).color(hr, hg, hb, aCoreTop).endVertex();
        vc.vertex(mat, bx - tx, yTop, bz - tz).color(col[0], col[1], col[2], 0.0f).endVertex();

        vc.vertex(mat, bx, yBot, bz).color(hr, hg, hb, Math.min(0.92f, alpha * 1.12f)).endVertex();
        vc.vertex(mat, bx + tx, yBot, bz + tz).color(col[0], col[1], col[2], 0.0f).endVertex();
        vc.vertex(mat, bx + tx, yTop, bz + tz).color(col[0], col[1], col[2], 0.0f).endVertex();
        vc.vertex(mat, bx, yTop, bz).color(hr, hg, hb, aCoreTop).endVertex();
    }

    public static void renderMagneticPullTrail(
            VertexConsumer vc, Matrix4f mat,
            float ang, float headDist, float y, float[] col, float alpha
    ) {
        if (alpha <= 0.01f) return;
        float tailDist = headDist + 3.6f;
        float c = Mth.cos(ang), s = Mth.sin(ang);
        float x0 = c * headDist, z0 = s * headDist;
        float x1 = c * tailDist, z1 = s * tailDist;
        float hw = 0.38f;

        vc.vertex(mat, x0, y - hw, z0).color(col[0], col[1], col[2], 0.0f).endVertex();
        vc.vertex(mat, x1, y - hw * 0.25f, z1).color(col[0], col[1], col[2], 0.0f).endVertex();
        vc.vertex(mat, x1, y, z1).color(col[0], col[1], col[2], 0.0f).endVertex();
        vc.vertex(mat, x0, y, z0).color(col[0], col[1], col[2], alpha).endVertex();

        vc.vertex(mat, x0, y, z0).color(col[0], col[1], col[2], alpha).endVertex();
        vc.vertex(mat, x1, y, z1).color(col[0], col[1], col[2], 0.0f).endVertex();
        vc.vertex(mat, x1, y + hw * 0.25f, z1).color(col[0], col[1], col[2], 0.0f).endVertex();
        vc.vertex(mat, x0, y + hw, z0).color(col[0], col[1], col[2], 0.0f).endVertex();
    }

    public static void renderEnergyShard(
            VertexConsumer vc, Matrix4f mat,
            float ang, float radius, float yBot, float length, float halfW, float[] col, float alpha
    ) {
        if (alpha <= 0.01f) return;
        float x0 = Mth.cos(ang) * radius;
        float z0 = Mth.sin(ang) * radius;
        float angTop = ang + 0.18f;
        float x1 = Mth.cos(angTop) * (radius + 0.14f);
        float z1 = Mth.sin(angTop) * (radius + 0.14f);
        float tx = -Mth.sin(ang) * halfW;
        float tz = Mth.cos(ang) * halfW;

        vc.vertex(mat, x0 - tx, yBot, z0 - tz).color(col[0], col[1], col[2], 0.0f).endVertex();
        vc.vertex(mat, x0 + tx, yBot, z0 + tz).color(col[0], col[1], col[2], 0.0f).endVertex();
        vc.vertex(mat, x1 + tx * 0.4f, yBot + length, z1 + tz * 0.4f).color(col[0], col[1], col[2], alpha).endVertex();
        vc.vertex(mat, x1 - tx * 0.4f, yBot + length, z1 - tz * 0.4f).color(col[0], col[1], col[2], alpha).endVertex();
    }

    public static void renderBranchingLightningBolt(
            VertexConsumer vc, Matrix4f mat,
            float baseAngle, float radius, float height, int seed, float[] col, float alpha
    ) {
        int segs = 12;
        float prevX = Mth.cos(baseAngle) * radius;
        float prevY = 0.25f;
        float prevZ = Mth.sin(baseAngle) * radius;
        float width = 0.085f;

        for (int i = 1; i <= segs; i++) {
            float t = (float) i / segs;
            float jitterA = ((hashFloat(seed * 31 + i) - 0.5f) * 0.40f);
            float jitterR = ((hashFloat(seed * 57 + i) - 0.5f) * 0.48f);
            float ang = baseAngle + jitterA;
            float r = radius + jitterR;
            float nx = Mth.cos(ang) * r;
            float ny = 0.25f + t * height;
            float nz = Mth.sin(ang) * r;

            float tx = -Mth.sin(ang) * width;
            float tz = Mth.cos(ang) * width;
            float segAlpha = alpha * (1.0f - t * 0.58f);

            vc.vertex(mat, prevX - tx, prevY, prevZ - tz).color(col[0], col[1], col[2], segAlpha).endVertex();
            vc.vertex(mat, prevX + tx, prevY, prevZ + tz).color(col[0], col[1], col[2], segAlpha).endVertex();
            vc.vertex(mat, nx + tx, ny, nz + tz).color(col[0], col[1], col[2], segAlpha).endVertex();
            vc.vertex(mat, nx - tx, ny, nz - tz).color(col[0], col[1], col[2], segAlpha).endVertex();

            if (i == 4 || i == 8) {
                float forkAng = ang + (i == 4 ? 0.32f : -0.32f);
                float forkR = r + 0.80f;
                float fx = Mth.cos(forkAng) * forkR;
                float fy = ny + 1.35f;
                float fz = Mth.sin(forkAng) * forkR;
                float ftx = -Mth.sin(forkAng) * (width * 0.55f);
                float ftz = Mth.cos(forkAng) * (width * 0.55f);
                vc.vertex(mat, nx - ftx, ny, nz - ftz).color(col[0], col[1], col[2], segAlpha * 0.85f).endVertex();
                vc.vertex(mat, nx + ftx, ny, nz + ftz).color(col[0], col[1], col[2], segAlpha * 0.85f).endVertex();
                vc.vertex(mat, fx + ftx * 0.4f, fy, fz + ftz * 0.4f).color(col[0], col[1], col[2], 0.0f).endVertex();
                vc.vertex(mat, fx - ftx * 0.4f, fy, fz - ftz * 0.4f).color(col[0], col[1], col[2], 0.0f).endVertex();
            }

            prevX = nx;
            prevY = ny;
            prevZ = nz;
        }
    }

    private static float hashFloat(int n) {
        int x = (n << 13) ^ n;
        return 1.0f - ((x * (x * x * 15731 + 789221) + 1376312589) & 0x7fffffff) / 1073741824.0f;
    }
}

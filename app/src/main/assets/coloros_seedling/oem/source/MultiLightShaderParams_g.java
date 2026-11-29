package com.oplus.systemui.plugins.shared.template.component.light;

import android.graphics.RuntimeShader;
import android.os.SystemClock;
import com.oplus.systemui.plugins.common.util.o;
import com.oplus.systemui.plugins.r8.AbstractC0423o8;
import com.oplus.systemui.plugins.r8.AbstractC0594uc;
import java.util.Arrays;
import kotlin.jvm.internal.Intrinsics;

/* JADX INFO: loaded from: classes.dex */
public final class g {
    public float A;
    public float f;
    public final float[] h;
    public final float[] i;
    public boolean j;
    public float k;
    public boolean l;
    public final float[] m;
    public final float[] n;
    public boolean o;
    public float p;
    public boolean q;
    public boolean r;
    public final float[] s;
    public final float[] t;
    public boolean u;
    public int v;
    public long w;
    public boolean x;
    public boolean y;
    public long z;
    public final RuntimeShader a = new RuntimeShader("\n// MultiLight Shader - SDF Multi-Effect Overlay\n// AGSL Version (converted from WebGL2 GLSL ES 3.00)\n\nuniform int u_cornerType;\nuniform float u_commonArray[12];\n\nuniform float u_shadow;\nuniform float u_shadowArray[16];\n\nuniform float u_edge;\nuniform float u_edgeArray[20];\n\nuniform float u_circle;\nuniform float u_circleArray[14];\nuniform float u_time;\n\nfloat getQuadrantValue(float2 pos, float4 values) {\n    float2 s = step(float2(0.0), pos);\n    float valueTop = mix(values.x, values.y, s.x);\n    float valueBot = mix(values.w, values.z, s.x);\n    float value = mix(valueTop, valueBot, s.y);\n    return value;\n}\n\nstruct CommonDataRect {\n    float2 halfResolution;\n    float2 pos;\n    float2 halfSize;\n    float coner;\n    float weight;\n    float preCalcMinC;\n};\n\nfloat RBoxConer(float2 p, float2 b, float r) {\n    float2 q = abs(p) - b + r;\n    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;\n}\n\nconst float EPS = 1e-6;\nconst float kAbs = 1.0;\nconst float rRef = 80.0;\nconst float kMax = 26.6;\nconst float junctionXBand = 70.0;\nconst float junctionYBand = 60.0;\nconst float junctionPower = 1.0;\n\nfloat smoothAbsVal(float x, float k) {\n    return sqrt(x * x + k * k);\n}\n\nfloat smoothMaxSqrt(float a, float b, float k) {\n    float d = a - b;\n    return 0.5 * (a + b + sqrt(d * d + k * k));\n}\n\nfloat sdCapsule(float2 pLocal, float2 halfSize) {\n    bool isVertical = halfSize.x < halfSize.y;\n    float2 hs = isVertical ? halfSize.yx : halfSize;\n    float2 pl = isVertical ? pLocal.yx : pLocal;\n\n    float2 q = float2(smoothAbsVal(pl.x, kAbs), smoothAbsVal(pl.y, kAbs));\n    float r = hs.y;\n    float a = max(hs.x - r, 0.0);\n    float sc = r / max(rRef, 1e-3);\n    float kMaxEff = kMax * sc;\n    float xBandEff = junctionXBand * sc;\n    float yBandEff = junctionYBand * sc;\n    float s = q.x - a;\n    float xHard = max(s, 0.0);\n    float xSoft = (kMaxEff > 0.0) ? smoothMaxSqrt(s, 0.0, kMaxEff) : xHard;\n    float wx = 1.0 - smoothstep(0.0, max(xBandEff, 1e-3), abs(s));\n    float wy = smoothstep(r - max(yBandEff, 1e-3), r, q.y);\n    float w = pow(clamp(wx * wy, 0.0, 1.0), junctionPower);\n    float x = mix(xHard, xSoft, w);\n    return length(float2(x, q.y)) - r;\n}\n\nfloat powFast(float x, float n) {\n    x = max(x, 1e-8);\n    return exp2(log2(x) * n);\n}\n\nfloat lpNorm(float2 v, float n) {\n    v = abs(v);\n    float m = max(v.x, v.y);\n    if (m < 1e-8) return 0.0;\n    float2 u = v / m;\n    float s = powFast(u.x, n) + powFast(u.y, n);\n    return m * exp2(log2(max(s, EPS)) / n);\n}\n\nfloat lpNorm4(float2 v) {\n    v = abs(v);\n    float2 v2 = v * v;\n    float2 v4 = v2 * v2;\n    return sqrt(sqrt(max(v4.x + v4.y, 0.0)));\n}\n\nfloat4 normalizeRadiiIndependent(float2 halfSize, float4 r) {\n    float W = 2.0 * halfSize.x;\n    float H = 2.0 * halfSize.y;\n\n    float kTop    = min(1.0, W / max(r.x + r.y, EPS));\n    float kBottom = min(1.0, W / max(r.w + r.z, EPS));\n    float kLeft   = min(1.0, H / max(r.x + r.w, EPS));\n    float kRight  = min(1.0, H / max(r.y + r.z, EPS));\n\n    float4 k;\n    k.x = min(kTop, kLeft);\n    k.y = min(kTop, kRight);\n    k.z = min(kBottom, kRight);\n    k.w = min(kBottom, kLeft);\n\n    return r * k;\n}\n\nfloat sdRoundRect(float2 p, float2 halfSize, float4 r4, float n) {\n    float2 s = step(float2(0.0), p);\n\n    float rTop = mix(r4.x, r4.y, s.x);\n    float rBot = mix(r4.w, r4.z, s.x);\n    float r = mix(rTop, rBot, s.y);\n\n    float2 q = abs(p) - halfSize + float2(r);\n\n    float nClamped = max(n, 2.0);\n    float dCorner = (abs(nClamped - 4.0) < 1e-3)\n        ? lpNorm4(max(q, 0.0))\n        : lpNorm(max(q, 0.0), nClamped);\n\n    if (q.x > 0.0 && q.y > 0.0) {\n        return dCorner - r;\n    } else {\n        return max(q.x, q.y) - r;\n    }\n}\n\nfloat4 getNormalizedRadius(float2 halfSize, float4 radiusVec) {\n    float rMax = min(halfSize.x, halfSize.y);\n    float4 rSafe = clamp(radiusVec, float4(0.0), float4(rMax));\n    return normalizeRadiiIndependent(halfSize, rSafe);\n}\n\nfloat smoothSDF_D(float2 p, float2 b, float corner, float weight) {\n    float4 cornerRadius_S1 = float4(corner);\n    float rectSdf = 0.0;\n    if (weight < 2.0) {\n        if (weight > 1.005) {\n            float4 r4 = getNormalizedRadius(b, cornerRadius_S1);\n            float t = smoothstep(2.0, 1.0, weight);\n            float d_G2 = sdRoundRect(p, b, r4, 2.0);\n            float d_Capsule = sdCapsule(p, b);\n            rectSdf = mix(d_G2, d_Capsule, t);\n        } else {\n            rectSdf = sdCapsule(p, b);\n        }\n    } else {\n        float4 r4 = getNormalizedRadius(b, cornerRadius_S1);\n        rectSdf = sdRoundRect(p, b, r4, weight);\n    }\n    return rectSdf;\n}\n\nfloat noise(float2 p) {\n    return fract(sin(dot(p.yx, float2(79.1214, 78.233))) * 43760.5453);\n}\n\nfloat softLight(float A, float B) {\n    float l = B - (1.0 - 2.0 * A) * B * (1.0 - B);\n    float h = B + (2.0 * A - 1.0) * (sqrt(B) - B);\n    return mix(l, h, step(0.5, A));\n}\n\nfloat4 blendShadowColor(CommonDataRect rectData, float4 color, float d, float2 fragCoord) {\n    float2 uFadeAlpha = float2(u_shadowArray[0], u_shadowArray[1]);\n    float3 uFadeInColor = float3(u_shadowArray[2], u_shadowArray[3], u_shadowArray[4]);\n    float uFadeIn = u_shadowArray[5];\n    float2 uFadeOffset = float2(u_shadowArray[6], u_shadowArray[7]);\n    float2 uFadeScale = float2(u_shadowArray[8], u_shadowArray[9]);\n    float uFadeInPara = u_shadowArray[10];\n    float3 uFadeOutColor = float3(u_shadowArray[11], u_shadowArray[12], u_shadowArray[13]);\n    float uFadeOut = u_shadowArray[14];\n    float uFadeOutPara = u_shadowArray[15];\n\n    float2 fadeConer = min(float2(rectData.preCalcMinC), float2(uFadeIn, uFadeOut) * 1.2);\n    fadeConer.y = max(fadeConer.y, rectData.coner);\n\n    float fadeInAlpha = 0.0;\n    float fadeOutAlpha = 0.0;\n\n    if (uFadeAlpha.x > 0.001) {\n        float2 pos_new = rectData.pos - uFadeOffset;\n        fadeConer.x = max(fadeConer.x, getQuadrantValue(pos_new,\n            float4(u_commonArray[6], u_commonArray[7], u_commonArray[8], u_commonArray[9])));\n        float fadeLine = uFadeIn * -1.0;\n        float fadeSdf = fadeLine;\n        float2 halfSizeFade = rectData.halfSize * uFadeScale;\n\n        if ((abs(pos_new.x) > (halfSizeFade.x - fadeConer.x))\n            || (abs(pos_new.y) > (halfSizeFade.y - fadeConer.x))\n            || (u_cornerType != 1 && rectData.weight < 2.0))\n        {\n            if (u_cornerType == 1) {\n                fadeSdf = RBoxConer(pos_new, halfSizeFade, fadeConer.x);\n            } else {\n                fadeSdf = smoothSDF_D(pos_new, halfSizeFade, fadeConer.x, rectData.weight);\n            }\n            float alpha = smoothstep(fadeLine, 0.0, fadeSdf);\n            float alpha_6 = alpha * alpha * alpha;\n            alpha_6 *= alpha_6;\n            alpha = mix(alpha, alpha_6, uFadeInPara);\n            alpha = alpha * uFadeAlpha.x;\n            fadeInAlpha = alpha;\n        }\n    }\n\n    if (uFadeAlpha.y > 0.001) {\n        float fadeLine = uFadeOut * -1.0;\n        float fadeSdf = fadeLine;\n\n        if ((abs(rectData.pos.x) > (rectData.halfSize.x - fadeConer.y))\n            || (abs(rectData.pos.y) > (rectData.halfSize.y - fadeConer.y))\n            || (u_cornerType != 1 && rectData.weight < 2.0))\n        {\n            if (abs(fadeConer.y - rectData.coner) < 0.001) {\n                fadeSdf = d;\n            } else {\n                if (u_cornerType == 1) {\n                    fadeSdf = RBoxConer(rectData.pos, rectData.halfSize, fadeConer.y);\n                } else {\n                    fadeSdf = smoothSDF_D(rectData.pos, rectData.halfSize, fadeConer.y, rectData.weight);\n                }\n            }\n            float alpha = smoothstep(fadeLine, 0.0, fadeSdf);\n            float alpha_6 = alpha * alpha * alpha;\n            alpha_6 *= alpha_6;\n            alpha = mix(alpha, alpha_6, uFadeOutPara);\n            alpha *= uFadeAlpha.y;\n            fadeOutAlpha = alpha;\n        }\n    }\n\n    float2 uv_pos = fragCoord / 1080.0;\n    float n = clamp((noise(uv_pos) - 0.5) * 0.01 + 0.5, 0.0, 1.0);\n    fadeInAlpha = clamp(softLight(n, fadeInAlpha), 0.0, 1.0);\n    fadeOutAlpha = clamp(softLight(n, fadeOutAlpha), 0.0, 1.0);\n\n    float4 colorIn = float4(uFadeInColor, fadeInAlpha);\n    colorIn.rgb *= colorIn.a;\n    float4 colorOut = float4(uFadeOutColor, fadeOutAlpha);\n    colorOut.rgb *= colorOut.a;\n\n    float4 fadeColor = float4(0.0);\n    fadeColor.rgb = colorIn.rgb * (1.0 - colorOut.a) + colorOut.rgb;\n    fadeColor.a = colorIn.a * (1.0 - colorOut.a) + colorOut.a;\n\n    float4 reColor = float4(0.0);\n    reColor.rgb = color.rgb * (1.0 - fadeColor.a) + fadeColor.rgb;\n    reColor.a = color.a * (1.0 - fadeColor.a) + fadeColor.a;\n    return reColor;\n}\n\nfloat getDis(float2 pos, float2 halfsize) {\n    float2 rect = abs(pos - halfsize);\n    return rect.x + rect.y;\n}\n\nfloat4 blendEdge(CommonDataRect rectData, float4 color, float d) {\n    float3 uRectLineColorStart = float3(u_edgeArray[0], u_edgeArray[1], u_edgeArray[2]);\n    float3 uRectLineColorEnd = float3(u_edgeArray[3], u_edgeArray[4], u_edgeArray[5]);\n    float2 uRectLineNear = float2(u_edgeArray[6], u_edgeArray[7]);\n    float2 uRectLineFar = float2(u_edgeArray[8], u_edgeArray[9]);\n    float2 uRectLineAlpha = float2(u_edgeArray[10], u_edgeArray[11]);\n    float4 uRectLineFade = float4(u_edgeArray[12], u_edgeArray[13], u_edgeArray[14], u_edgeArray[15]);\n    float uAngle = u_edgeArray[16];\n    float uRectLinePara = u_edgeArray[17];\n    float uRectLineColorPara = u_edgeArray[18];\n\n    float2 rectLineNear = uRectLineNear;\n    rectLineNear.y += uRectLineNear.x;\n    float2 rectLineFar = uRectLineFar;\n    rectLineFar.y += uRectLineFar.x;\n    float4 rectLineFade = uRectLineFade;\n    rectLineFade.yw += rectLineFade.xz;\n\n    if (d < -max(rectLineNear.y, rectLineFar.y)) {\n        return color;\n    }\n\n    float distanceAll = (rectData.halfSize.x + rectData.halfSize.y) * 2.0;\n    float2 halfSize = rectData.halfSize;\n\n    float ratio = mod(uAngle + rectData.halfSize.x / distanceAll * 0.5 + 0.5, 1.0);\n    float2 dir_pos = normalize(rectData.pos);\n    float2 dirAbs_pos = abs(dir_pos);\n    float2 pos_n = min(float2(dirAbs_pos.xy * halfSize.yx / max(float2(0.001), dirAbs_pos.yx)), halfSize) * sign(dir_pos);\n    float2 halfSize_symobol = float2(-halfSize.y, halfSize.x);\n    float flag = mix(-1.0, 1.0, step(ratio, 0.5)) * dot(halfSize_symobol, pos_n);\n    float dis_point = distanceAll * min(ratio, 1.0 - ratio) * 2.0;\n    float dis_pos = getDis(pos_n, halfSize);\n    float distance_near = mix(dis_point + dis_pos, abs(dis_point - dis_pos), step(0.0, flag));\n    distance_near = min(2.0 * distanceAll - distance_near, distance_near);\n    float lineNearAlpha = smoothstep(rectLineFade.y * distanceAll, rectLineFade.x * distanceAll, distance_near);\n    float lineFarAlpha = smoothstep(rectLineFade.w * distanceAll, rectLineFade.z * distanceAll, distanceAll - distance_near);\n\n    float lineNearSdf = smoothstep(-rectLineNear.y, -rectLineNear.x, d);\n    float lineFarSdf = smoothstep(-rectLineFar.y, -rectLineFar.x, d);\n\n    float lineNearSdf_6 = lineNearSdf * lineNearSdf * lineNearSdf;\n    lineNearSdf_6 *= lineNearSdf_6;\n    lineNearSdf = mix(lineNearSdf, lineNearSdf_6, uRectLinePara);\n    float lineFarSdf_6 = lineFarSdf * lineFarSdf * lineFarSdf;\n    lineFarSdf_6 *= lineFarSdf_6;\n    lineFarSdf = mix(lineFarSdf, lineFarSdf_6, uRectLinePara);\n\n    float colorNearMix = smoothstep(rectLineFade.y * distanceAll, 0.0, distance_near);\n    float colorNearMix_6 = colorNearMix * colorNearMix * colorNearMix;\n    colorNearMix_6 *= colorNearMix_6;\n    colorNearMix = mix(colorNearMix, colorNearMix_6, uRectLineColorPara);\n\n    float colorFarMix = smoothstep(rectLineFade.w * distanceAll, 0.0, distanceAll - distance_near);\n    float colorFarMix_6 = colorNearMix * colorNearMix * colorNearMix;\n    colorFarMix_6 *= colorFarMix_6;\n    colorFarMix = mix(colorFarMix, colorFarMix_6, uRectLineColorPara);\n\n    float4 colorNear = float4(mix(uRectLineColorEnd, uRectLineColorStart, colorNearMix), lineNearAlpha * uRectLineAlpha.x * lineNearSdf);\n    float4 colorFar = float4(mix(uRectLineColorEnd, uRectLineColorStart, colorFarMix), lineFarAlpha * uRectLineAlpha.y * lineFarSdf);\n\n    colorNear.rgb *= colorNear.a;\n    colorFar.rgb *= colorFar.a;\n\n    float4 rectLineColor;\n    rectLineColor.rgb = colorFar.rgb * (1.0 - colorNear.a) + colorNear.rgb;\n    rectLineColor.a = colorFar.a * (1.0 - colorNear.a) + colorNear.a;\n\n    float4 reColor = float4(0.0);\n    reColor.rgb = color.rgb * (1.0 - rectLineColor.a) + rectLineColor.rgb;\n    reColor.a = color.a * (1.0 - rectLineColor.a) + rectLineColor.a;\n    return reColor;\n}\n\n// Ring-band mask: rises from (factor.x - factor.z) to factor.x, plateau over\n// factor.y, then falls over factor.w. factor scaled by (u_resolution.x*0.000926)\n// where u_resolution.x is supplied via u_commonArray[0].\nfloat getCircleMask(float2 pos, float4 factor, float alpha, float2 scl) {\n    float2 circlePos1 = pos * scl;\n    float circleLen = length(circlePos1);\n    float ratio = u_commonArray[0] * 0.000926;\n    float4 u_CircleRadFactor = factor * ratio;\n    float circleMask = (smoothstep(u_CircleRadFactor.x - u_CircleRadFactor.z, u_CircleRadFactor.x, circleLen)\n        - smoothstep(u_CircleRadFactor.x + u_CircleRadFactor.y,\n                     u_CircleRadFactor.x + u_CircleRadFactor.y + u_CircleRadFactor.w,\n                     circleLen)) * alpha;\n    return circleMask;\n}\n\nfloat4 blendCircle(CommonDataRect rectData, float4 color) {\n    float2 uCirclePos = float2(u_circleArray[0], u_circleArray[1]); // reference pixels (same space as rectData.pos)\n    float uCircleSpeed = u_circleArray[2];\n    float uCircleFrequence = u_circleArray[3];\n    float uCircleAlpha = u_circleArray[4];\n    float3 uCircleColor = float3(u_circleArray[5], u_circleArray[6], u_circleArray[7]);\n    float2 uCircleWidth2 = float2(u_circleArray[8], u_circleArray[9]); // dist width range\n    float4 uCircleMaskDis = float4(u_circleArray[10], u_circleArray[11], u_circleArray[12], u_circleArray[13]); // ring mask params\n\n    float distFromCenter = length(rectData.pos - uCirclePos);\n\n    float circleMask = getCircleMask(rectData.pos - uCirclePos, uCircleMaskDis, 1.0, float2(1.0));\n    if (circleMask < 0.001)\n        return color;\n\n    float t = clamp(distFromCenter / uCircleMaskDis.x, 0.0, 1.0);\n    float widthByDist = mix(uCircleWidth2.x, uCircleWidth2.y, t);\n\n    // animation distance (same \"pixel space\" unit as distFromCenter)\n    float animDis = distFromCenter - u_time * uCircleSpeed * 1000.0;\n    float dis = sin(animDis * 6.2831285 / uCircleFrequence) + widthByDist;\n    dis = clamp(dis, 0.0, 1.0);\n    dis *= dis;\n    dis *= uCircleAlpha;\n\n    // apply mask falloff\n    dis *= circleMask;\n    if (dis < 0.001)\n        return color;\n\n    float4 maskColor = float4(uCircleColor, 1.0) * dis;\n    float4 retColor;\n    retColor.rgb = color.rgb * (1.0 - maskColor.a) + maskColor.rgb;\n    retColor.a = color.a * (1.0 - maskColor.a) + maskColor.a;\n    return retColor;\n}\n\nhalf4 main(float2 fragCoord) {\n    CommonDataRect rectData;\n    rectData.halfResolution = float2(u_commonArray[0], u_commonArray[1]) * 0.5;\n    rectData.pos = fragCoord - float2(u_commonArray[2], u_commonArray[3]) - rectData.halfResolution;\n    rectData.halfSize = float2(u_commonArray[4], u_commonArray[5]) * 0.5;\n    rectData.coner = getQuadrantValue(rectData.pos,\n        float4(u_commonArray[6], u_commonArray[7], u_commonArray[8], u_commonArray[9]));\n    rectData.weight = u_commonArray[10];\n    rectData.preCalcMinC = min(rectData.halfSize.x, rectData.halfSize.y);\n\n    float d = 0.0;\n    if (u_cornerType == 1) {\n        d = RBoxConer(rectData.pos, rectData.halfSize, rectData.coner);\n    } else {\n        d = smoothSDF_D(rectData.pos, rectData.halfSize, rectData.coner, rectData.weight);\n    }\n\n    float shape = smoothstep(1.0, -1.0, d);\n\n    if (shape < 0.001) {\n        return half4(0.0);\n    }\n\n    float4 color = float4(0.0);\n\n    if (u_shadow > 0.5) {\n        color = blendShadowColor(rectData, color, d, fragCoord);\n    }\n    if (u_circle > 0.5) {\n        color = blendCircle(rectData, color);\n    }\n    if (u_edge > 0.5) {\n        color = blendEdge(rectData, color, d);\n    }\n\n    return half4(color * shape);\n}\n");
    public int b = 2;
    public boolean c = true;
    public final float[] d = {1080.0f, 2400.0f, 0.0f, 0.0f, 984.0f, 258.0f, 70.0f, 70.0f, 70.0f, 70.0f, 3.0f, 0.0f};
    public boolean e = true;
    public boolean g = true;

    public g() {
        float[] fArr = {0.24f, 0.1f, 0.0f, 0.0f, 0.0f, 94.0f, -10.0f, 0.0f, 1.058f, 1.208f, 1.0f, 1.0f, 1.0f, 1.0f, 24.0f, 0.36f};
        this.h = fArr;
        float[] fArrCopyOf = Arrays.copyOf(fArr, 16);
        Intrinsics.checkNotNullExpressionValue(fArrCopyOf, "copyOf(...)");
        this.i = fArrCopyOf;
        this.j = true;
        this.l = true;
        float[] fArr2 = {1.0f, 0.0f, 0.0f, 1.0f, 1.0f, 1.0f, -2.6f, 20.0f, 0.0f, 0.0f, 0.5f, 0.0f, 0.01f, 0.81f, 1.0f, 1.0f, 0.182f, 0.8f, 0.0f, 0.0f};
        this.m = fArr2;
        float[] fArrCopyOf2 = Arrays.copyOf(fArr2, 20);
        Intrinsics.checkNotNullExpressionValue(fArrCopyOf2, "copyOf(...)");
        this.n = fArrCopyOf2;
        this.o = true;
        this.q = true;
        this.r = true;
        float[] fArr3 = {0.0f, 0.0f, 0.3f, 500.0f, 0.5f, 1.0f, 0.0f, 0.0f, 0.1f, -1.0f, 700.0f, 0.0f, 2000.0f, 50.0f};
        this.s = fArr3;
        float[] fArrCopyOf3 = Arrays.copyOf(fArr3, 14);
        Intrinsics.checkNotNullExpressionValue(fArrCopyOf3, "copyOf(...)");
        this.t = fArrCopyOf3;
        this.u = true;
        this.v = -1;
        this.w = SystemClock.uptimeMillis();
        this.y = true;
        this.A = (fArrCopyOf3[3] * 3.0f) / (fArrCopyOf3[2] * 4000.0f);
        a(true, true);
    }

    public final void a(boolean z, boolean z2) {
        long jUptimeMillis = this.z;
        if (jUptimeMillis == 0) {
            jUptimeMillis = SystemClock.uptimeMillis();
        }
        float f = (jUptimeMillis - this.w) / 1000.0f;
        float f2 = this.A + f;
        RuntimeShader runtimeShader = this.a;
        runtimeShader.setFloatUniform("u_time", f2);
        boolean z3 = this.x;
        float[] fArr = this.t;
        if (z3 && !this.y) {
            float f3 = fArr[3];
            if (f3 < 0.001f) {
                f3 = 0.001f;
            }
            float f4 = fArr[2];
            if (f4 < 0.001f) {
                f4 = 0.001f;
            }
            float f5 = this.v;
            float f6 = f5 - 1.0f;
            if (f6 < 0.0f) {
                f6 = 0.0f;
            }
            float f7 = f4 * 1000.0f;
            float f8 = (f6 * f3) / f7;
            float f9 = (f5 * f3) / f7;
            if (f >= f9) {
                fArr[12] = 200.0f;
                this.u = true;
                this.y = true;
            } else if (f >= f8) {
                float f10 = f9 - f8;
                fArr[12] = (AbstractC0594uc.d((f - f8) / (f10 >= 0.001f ? f10 : 0.001f), 0.0f, 1.0f) * (-1800.0f)) + 2000.0f;
                this.u = true;
            }
        }
        if (z || this.c) {
            runtimeShader.setIntUniform("u_cornerType", this.b);
            this.c = false;
        }
        if (z || this.e) {
            runtimeShader.setFloatUniform("u_commonArray", this.d);
            this.e = false;
        }
        if (z || this.g) {
            runtimeShader.setFloatUniform("u_shadow", this.f);
            this.g = false;
        }
        if (z || this.j) {
            runtimeShader.setFloatUniform("u_shadowArray", this.i);
            this.j = false;
        }
        if (z || this.l) {
            runtimeShader.setFloatUniform("u_edge", this.k);
            this.l = false;
        }
        if (z || this.o) {
            runtimeShader.setFloatUniform("u_edgeArray", this.n);
            this.o = false;
        }
        if (z || this.q || this.r != z2) {
            runtimeShader.setFloatUniform("u_circle", z2 ? this.p : 0.0f);
            this.q = false;
            this.r = z2;
        }
        if (z || this.u) {
            runtimeShader.setFloatUniform("u_circleArray", fArr);
            this.u = false;
        }
    }

    public final void b() {
        AbstractC0423o8.l(this.h, this.i);
        AbstractC0423o8.l(this.m, this.n);
        AbstractC0423o8.l(this.s, this.t);
        d(-1);
        this.j = true;
        this.o = true;
        this.u = true;
        c();
    }

    public final void c() {
        this.w = SystemClock.uptimeMillis();
        this.y = !this.x;
        this.z = 0L;
        float[] fArr = this.t;
        fArr[12] = 2000.0f;
        this.u = true;
        this.A = (fArr[3] * 3.0f) / (fArr[2] * 4000.0f);
    }

    public final void d(int i) {
        this.v = i;
        boolean z = i > 0;
        this.x = z;
        this.y = !z;
        if (z) {
            return;
        }
        this.t[12] = 2000.0f;
        this.u = true;
    }

    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    public final void e(String arrayName, int i, float f) {
        Intrinsics.checkNotNullParameter(arrayName, "arrayName");
        switch (arrayName.hashCode()) {
            case -2104134081:
                if (arrayName.equals("u_conerType")) {
                    this.b = (int) f;
                    this.c = true;
                    return;
                }
                break;
            case -1082077358:
                if (arrayName.equals("u_edgeArray")) {
                    if (i >= 0) {
                        float[] fArr = this.n;
                        if (i < fArr.length) {
                            fArr[i] = f;
                            this.o = true;
                            return;
                        }
                        return;
                    }
                    return;
                }
                break;
            case -901366822:
                if (arrayName.equals("u_circle")) {
                    this.p = f;
                    this.q = true;
                    return;
                }
                break;
            case -854513849:
                if (arrayName.equals("u_edge")) {
                    this.k = f;
                    this.l = true;
                    return;
                }
                break;
            case -684679521:
                if (arrayName.equals("u_circleArray")) {
                    if (i >= 0) {
                        float[] fArr2 = this.t;
                        if (i < fArr2.length) {
                            fArr2[i] = f;
                            this.u = true;
                            return;
                        }
                        return;
                    }
                    return;
                }
                break;
            case -444729302:
                if (arrayName.equals("u_shadow")) {
                    this.f = f;
                    this.g = true;
                    return;
                }
                break;
            case 1751984740:
                if (arrayName.equals("u_commonArray")) {
                    if (i >= 0) {
                        float[] fArr3 = this.d;
                        if (i < fArr3.length) {
                            fArr3[i] = f;
                            this.e = true;
                            return;
                        }
                        return;
                    }
                    return;
                }
                break;
            case 2113016911:
                if (arrayName.equals("u_shadowArray")) {
                    if (i >= 0) {
                        float[] fArr4 = this.i;
                        if (i < fArr4.length) {
                            fArr4[i] = f;
                            this.j = true;
                            return;
                        }
                        return;
                    }
                    return;
                }
                break;
        }
        o.j("Template", "MultiLightShaderParams", com.heytap.log.a.C("unknown name '", arrayName, "', skip"), 8);
    }

    public final void f(Float f, Float f2, Float f3, Float f4) {
        float fFloatValue = f.floatValue();
        float[] fArr = this.n;
        fArr[12] = fFloatValue;
        fArr[13] = f2.floatValue();
        fArr[14] = f3.floatValue();
        fArr[15] = f4.floatValue();
        this.o = true;
    }
}

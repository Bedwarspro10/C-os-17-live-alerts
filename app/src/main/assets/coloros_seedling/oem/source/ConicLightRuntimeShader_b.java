package com.oplus.systemui.plugins.shared.template.component.view.coniclight;

import android.graphics.RuntimeShader;
import com.oplus.systemui.plugins.r8.AbstractC0594uc;
import kotlin.jvm.internal.Intrinsics;

/* JADX INFO: loaded from: classes2.dex */
public final class b {
    public float j;
    public final RuntimeShader a = new RuntimeShader("\n// ═══════════════════════════════════════════════════════════════════════════════\n// SpreadLight Shader - Pixel-space cone spread/bloom (no input texture)\n// AGSL Version (converted from WebGL2 GLSL ES 3.00)\n// ═══════════════════════════════════════════════════════════════════════════════\n\nuniform float2 u_resolution;\nuniform float u_density;\nuniform float u_alpha;\nuniform float Anti;\n\nuniform float2 u_rectPos;\nuniform float is_RTL;\n\nuniform float u_spotRadius;\n\nuniform float u_alpha1;\nuniform float u_alpha2;\nuniform float3 u_startColor;\nuniform float3 u_endColor;\n\nuniform float u_height;\nuniform float u_height2;\nuniform float u_heightFalloff;\n\nuniform float w0;\nuniform float coneK;\nuniform float second_coneK;\nuniform float axialFalloff;\nuniform float radialFalloff;\n\nfloat4 getBloom(float2 q, float cone, float alpha, float pixelScale, float height, float2 fragCoord) {\n    float feather = 1.0 * pixelScale;\n    float xp = max(-q.x, 0.0);\n\n    float w0_px = w0 * pixelScale;\n    float wCone = cone * max(xp, 0.0) + w0_px;\n\n    float t = smoothstep(0.0, 0.0, xp);\n    float w = mix(w0_px, wCone, t);\n\n    float d = abs(q.y) - w;\n    float edgeMask = 1.0 - smoothstep(0.0, feather * 2.0, d);\n\n    float rNorm = abs(q.y) / (w + 1e-4);\n    float radial = exp(-radialFalloff * rNorm * rNorm);\n\n    float xpNorm = xp / (u_spotRadius + 1e-4);\n    float axial = exp(-axialFalloff * xpNorm);\n\n    float intensity = edgeMask * (alpha * radial * axial);\n    intensity *= smoothstep(0.0, 0.03 * pixelScale, xp);\n\n    float maxHeight = u_spotRadius * height;\n    float circDist = length(fragCoord - u_rectPos);\n    float circFactor = circDist / (maxHeight + 1e-4);\n    float heightAttenuation = exp(-u_heightFalloff * circFactor * circFactor);\n\n    float toPoint = 1.0 / 255.0;\n    float3 glowColor = mix(u_startColor, u_endColor, circFactor);\n    return float4(\n        glowColor * float3(intensity * heightAttenuation) * toPoint,\n        intensity * heightAttenuation\n    );\n}\n\nhalf4 main(float2 fragCoord) {\n    if (u_alpha <= 0.001) {\n        return half4(float4(0.0));\n    }\n\n    float globalDensity = u_density * 0.334;\n\n    // Pixel position relative to screen center\n    float2 pixelPos = fragCoord - u_resolution * 0.5;\n    float pixelScale = u_spotRadius;\n\n    float densityOffset = globalDensity * 0.015 * u_spotRadius;\n\n    float spotX = 0.0;\n    if (is_RTL < 0.5) {\n        spotX = u_rectPos.x - 0.5 * u_resolution.x + densityOffset;\n    } else {\n        spotX = u_rectPos.x - 0.5 * u_resolution.x - densityOffset;\n    }\n\n    float2 q = pixelPos - float2(spotX, u_rectPos.y - 0.5 * u_resolution.y);\n    if (is_RTL > 0.5) {\n        q.x = -q.x;\n    }\n\n    if (q.x > 0.0) {\n        return half4(float4(0.0));\n    }\n\n    float4 bloom1 = getBloom(q, coneK, u_alpha1 * u_alpha, pixelScale, u_height, fragCoord);\n    float4 bloom2 = getBloom(q, second_coneK, u_alpha2 * u_alpha, pixelScale, u_height2, fragCoord);\n    float4 outColor = bloom1 * (1.0 - bloom2.a) + bloom2;\n    return half4(outColor);\n}\n");
    public final float[] b = {800.0f, 600.0f};
    public boolean c = true;
    public float d = 3.0f;
    public boolean e = true;
    public float f = 0.1f;
    public boolean g = true;
    public float h = 2.0f;
    public boolean i = true;
    public boolean k = true;
    public final float[] l = {800.0f, 600.0f};
    public boolean m = true;
    public float n = 600.0f;
    public boolean o = true;
    public float p = 1.0f;
    public boolean q = true;
    public float r = 1.0f;
    public boolean s = true;
    public final float[] t = {255.0f, 255.0f, 255.0f};
    public boolean u = true;
    public final float[] v = {255.0f, 255.0f, 255.0f};
    public boolean w = true;
    public float x = 1.0f;
    public boolean y = true;
    public float z = 1.0f;
    public boolean A = true;
    public float B = 1.0f;
    public boolean C = true;
    public float D = 0.001f;
    public boolean E = true;
    public float F = 0.31f;
    public boolean G = true;
    public float H = 0.31f;
    public boolean I = true;
    public float J = 1.05f;
    public boolean K = true;
    public float L = 1.25f;
    public boolean M = true;

    public b() {
        a(true);
    }

    public final void a(boolean z) {
        RuntimeShader runtimeShader = this.a;
        if (z || this.c) {
            float[] fArr = this.b;
            runtimeShader.setFloatUniform("u_resolution", fArr[0], fArr[1]);
            this.c = false;
        }
        if (z || this.e) {
            runtimeShader.setFloatUniform("u_density", this.d);
            this.e = false;
        }
        if (z || this.g) {
            runtimeShader.setFloatUniform("u_alpha", this.f);
            this.g = false;
        }
        if (z || this.i) {
            runtimeShader.setFloatUniform("Anti", this.h);
            this.i = false;
        }
        if (z || this.m) {
            float[] fArr2 = this.l;
            runtimeShader.setFloatUniform("u_rectPos", fArr2[0], fArr2[1]);
            this.m = false;
        }
        if (z || this.k) {
            runtimeShader.setFloatUniform("is_RTL", this.j);
            this.k = false;
        }
        if (z || this.o) {
            runtimeShader.setFloatUniform("u_spotRadius", this.n);
            this.o = false;
        }
        if (z || this.q) {
            runtimeShader.setFloatUniform("u_alpha1", this.p);
            this.q = false;
        }
        if (z || this.s) {
            runtimeShader.setFloatUniform("u_alpha2", this.r);
            this.s = false;
        }
        if (z || this.u) {
            float[] fArr3 = this.t;
            runtimeShader.setFloatUniform("u_startColor", fArr3[0], fArr3[1], fArr3[2]);
            this.u = false;
        }
        if (z || this.w) {
            float[] fArr4 = this.v;
            runtimeShader.setFloatUniform("u_endColor", fArr4[0], fArr4[1], fArr4[2]);
            this.w = false;
        }
        if (z || this.y) {
            runtimeShader.setFloatUniform("u_height", this.x);
            this.y = false;
        }
        if (z || this.A) {
            runtimeShader.setFloatUniform("u_height2", this.z);
            this.A = false;
        }
        if (z || this.C) {
            runtimeShader.setFloatUniform("u_heightFalloff", this.B);
            this.C = false;
        }
        if (z || this.E) {
            runtimeShader.setFloatUniform("w0", this.D);
            this.E = false;
        }
        if (z || this.G) {
            runtimeShader.setFloatUniform("coneK", this.F);
            this.G = false;
        }
        if (z || this.I) {
            runtimeShader.setFloatUniform("second_coneK", this.H);
            this.I = false;
        }
        if (z || this.K) {
            runtimeShader.setFloatUniform("axialFalloff", this.J);
            this.K = false;
        }
        if (z || this.M) {
            runtimeShader.setFloatUniform("radialFalloff", this.L);
            this.M = false;
        }
    }

    public final void b(float f) {
        this.f = AbstractC0594uc.d(f, 0.0f, 1.0f);
        this.g = true;
    }

    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    public final void c(String name, float f) {
        Intrinsics.checkNotNullParameter(name, "name");
        switch (name.hashCode()) {
            case -1665892701:
                if (name.equals("u_heightFalloff")) {
                    this.B = AbstractC0594uc.d(f, 0.0f, 5.0f);
                    this.C = true;
                    break;
                }
                break;
            case -1616265995:
                if (name.equals("radialFalloff")) {
                    this.L = AbstractC0594uc.d(f, 0.0f, 3.0f);
                    this.M = true;
                    break;
                }
                break;
            case -1402800354:
                if (name.equals("u_density")) {
                    this.d = AbstractC0594uc.d(f, 0.0f, 10.0f);
                    this.e = true;
                    break;
                }
                break;
            case -1179789899:
                if (name.equals("is_RTL")) {
                    this.j = AbstractC0594uc.d(f, 0.0f, 1.0f);
                    this.k = true;
                    break;
                }
                break;
            case -955909731:
                if (name.equals("u_alpha1")) {
                    this.p = AbstractC0594uc.d(f, 0.0f, 1.0f);
                    this.q = true;
                    break;
                }
                break;
            case -955909730:
                if (name.equals("u_alpha2")) {
                    this.r = AbstractC0594uc.d(f, 0.0f, 1.0f);
                    this.s = true;
                    break;
                }
                break;
            case -762179535:
                if (name.equals("u_height")) {
                    this.x = AbstractC0594uc.d(f, 0.0f, 2.0f);
                    this.y = true;
                    break;
                }
                break;
            case -723572460:
                if (name.equals("u_alpha")) {
                    b(f);
                    break;
                }
                break;
            case -376523267:
                if (name.equals("second_coneK")) {
                    this.H = AbstractC0594uc.d(f, 0.0f, 1.0f);
                    this.I = true;
                    break;
                }
                break;
            case -194645442:
                if (name.equals("u_spotRadius")) {
                    this.n = AbstractC0594uc.d(f, 10.0f, 2000.0f);
                    this.o = true;
                    break;
                }
                break;
            case 3737:
                if (name.equals("w0")) {
                    this.D = AbstractC0594uc.d(f, 0.0f, 0.1f);
                    this.E = true;
                    break;
                }
                break;
            case 2045826:
                if (name.equals("Anti")) {
                    this.h = AbstractC0594uc.d(f, 0.0f, 10.0f);
                    this.i = true;
                    break;
                }
                break;
            case 94844296:
                if (name.equals("coneK")) {
                    this.F = AbstractC0594uc.d(f, 0.0f, 1.0f);
                    this.G = true;
                    break;
                }
                break;
            case 187616919:
                if (name.equals("axialFalloff")) {
                    this.J = AbstractC0594uc.d(f, 0.0f, 3.0f);
                    this.K = true;
                    break;
                }
                break;
            case 2142238241:
                if (name.equals("u_height2")) {
                    this.z = AbstractC0594uc.d(f, 0.0f, 2.0f);
                    this.A = true;
                    break;
                }
                break;
        }
    }
}

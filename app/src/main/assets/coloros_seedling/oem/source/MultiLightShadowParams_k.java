package com.oplus.systemui.plugins.shared.template.component.light;

import kotlin.jvm.internal.Intrinsics;

/* JADX INFO: loaded from: classes.dex */
public final class k {
    public static final k m = new k(0.25f, 0.1f, 120.0f, -40.0f, 14.0f, 1.08f, 1.15f, 0.5f);
    public static final k n = new k(0.25f, 0.1f, 120.0f, 40.0f, 14.0f, 1.08f, 1.15f, 0.5f);
    public static final k o = new k(0.2f, 0.0f, 120.0f, 0.0f, 20.0f, 1.08f, 1.15f, 0.5f);
    public static final k p = new k(0.2f, 0.0f, 40.0f, 0.0f, 4.0f, 1.05f, 1.05f, 0.6f);
    public static final k q = new k(0.4f, 0.0f, 36.0f, 0.0f, 10.0f, 1.098f, 1.3f, 0.5f, 2.0f, 1.0f, 528.0f, 150.0f);
    public static final k r = new k(0.2f, 1.0f, 80.0f, 0.0f, 100.0f, 1.1f, 1.4f, 0.3f, 0.0f, 1.0f, 1159.0f, 497.0f);
    public final float a;
    public final float b;
    public final float c;
    public final float d;
    public final float e;
    public final float f;
    public final float g;
    public final float h;
    public final float i;
    public final float j;
    public final float k;
    public final float l;

    public /* synthetic */ k(float f, float f2, float f3, float f4, float f5, float f6, float f7, float f8) {
        this(f, f2, f3, f4, f5, f6, f7, f8, 0.0f, 0.0f, 984.0f, 252.0f);
    }

    public final void a(g target) {
        Intrinsics.checkNotNullParameter(target, "target");
        float[] fArr = target.i;
        fArr[0] = this.a;
        fArr[1] = this.b;
        target.j = true;
        float f = fArr[5];
        float f2 = this.c;
        if (f != f2) {
            fArr[5] = f2;
            target.j = true;
        }
        float[] fArr2 = target.i;
        fArr2[6] = this.d;
        fArr2[7] = this.e;
        target.j = true;
        fArr2[8] = this.f;
        fArr2[9] = this.g;
        target.j = true;
        float f3 = fArr2[10];
        float f4 = this.h;
        if (f3 != f4) {
            fArr2[10] = f4;
            target.j = true;
        }
        float f5 = fArr2[14];
        float f6 = this.i;
        if (f5 != f6) {
            fArr2[14] = f6;
            target.j = true;
        }
        float f7 = fArr2[15];
        float f8 = this.j;
        if (f7 == f8) {
            return;
        }
        fArr2[15] = f8;
        target.j = true;
    }

    public final boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof k)) {
            return false;
        }
        k kVar = (k) obj;
        return Float.compare(this.a, kVar.a) == 0 && Float.compare(this.b, kVar.b) == 0 && Float.compare(this.c, kVar.c) == 0 && Float.compare(this.d, kVar.d) == 0 && Float.compare(this.e, kVar.e) == 0 && Float.compare(this.f, kVar.f) == 0 && Float.compare(this.g, kVar.g) == 0 && Float.compare(this.h, kVar.h) == 0 && Float.compare(this.i, kVar.i) == 0 && Float.compare(this.j, kVar.j) == 0 && Float.compare(this.k, kVar.k) == 0 && Float.compare(this.l, kVar.l) == 0;
    }

    public final int hashCode() {
        return Float.hashCode(this.l) + com.heytap.log.a.b(this.k, com.heytap.log.a.b(this.j, com.heytap.log.a.b(this.i, com.heytap.log.a.b(this.h, com.heytap.log.a.b(this.g, com.heytap.log.a.b(this.f, com.heytap.log.a.b(this.e, com.heytap.log.a.b(this.d, com.heytap.log.a.b(this.c, com.heytap.log.a.b(this.b, Float.hashCode(this.a) * 31, 31), 31), 31), 31), 31), 31), 31), 31), 31), 31);
    }

    public final String toString() {
        return "ShadowParams(fadeAlphaX=" + this.a + ", fadeAlphaY=" + this.b + ", fadeIn=" + this.c + ", fadeOffsetX=" + this.d + ", fadeOffsetY=" + this.e + ", fadeScaleX=" + this.f + ", fadeScaleY=" + this.g + ", fadeInPara=" + this.h + ", fadeOut=" + this.i + ", fadeOutPara=" + this.j + ", standardWidth=" + this.k + ", standardHeight=" + this.l + ")";
    }

    public k(float f, float f2, float f3, float f4, float f5, float f6, float f7, float f8, float f9, float f10, float f11, float f12) {
        this.a = f;
        this.b = f2;
        this.c = f3;
        this.d = f4;
        this.e = f5;
        this.f = f6;
        this.g = f7;
        this.h = f8;
        this.i = f9;
        this.j = f10;
        this.k = f11;
        this.l = f12;
    }
}

package com.oplus.systemui.plugins.shared.template.component.light;

import kotlin.jvm.internal.Intrinsics;

/* JADX INFO: loaded from: classes.dex */
public final class i {
    public static final i p;
    public static final i q;
    public static final i r = new i(4.0f, 0.15f, 0.1f, 0.34f, 0.35f, 0.5f, 1.0f);
    public static final i s = new i(4.0f, 0.15f, 0.1f, 0.34f, 0.35f, 0.5f, 1.0f);
    public static final i t = new i(3.0f, 36.0f, 0.0f, 0.0f, 0.2f, 0.0f, 0.25f, 0.35f, 0.0f, 0.0f, 0.5f, 1.0f, 0.0f, 528.0f, 150.0f);
    public static final i u = new i(2.0f, 20.0f, 2.0f, 4.0f, 0.3f, 0.25f, 0.2f, 0.3f, 0.25f, 0.15f, 1.5f, 0.6f, 0.0f, 1159.0f, 497.0f);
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
    public final float m;
    public final float n;
    public final float o;

    static {
        float f = 0.35f;
        p = new i(1.0f, 0.25f, 0.35f, f, 0.3f, 0.0f, -10.0f);
        q = new i(1.0f, 0.25f, f, 0.35f, 0.3f, 0.0f, -10.0f);
    }

    public /* synthetic */ i(float f, float f2, float f3, float f4, float f5, float f6, float f7) {
        this(1.0f, f, 2.0f, 3.0f, f2, f3, f4, 0.14f, f5, 0.15f, f6, 0.7f, f7, 984.0f, 252.0f);
    }

    public final void a(g target) {
        Intrinsics.checkNotNullParameter(target, "target");
        float[] fArr = target.n;
        fArr[6] = this.a;
        fArr[7] = this.b;
        target.o = true;
        float[] fArr2 = target.n;
        fArr2[8] = this.c;
        fArr2[9] = this.d;
        target.o = true;
        fArr2[10] = this.e;
        fArr2[11] = this.f;
        target.o = true;
        target.f(Float.valueOf(this.g), Float.valueOf(this.h), Float.valueOf(this.i), Float.valueOf(this.j));
        float f = fArr2[17];
        float f2 = this.l;
        if (f != f2) {
            fArr2[17] = f2;
            target.o = true;
        }
        float f3 = fArr2[16];
        float f4 = this.k;
        if (f3 != f4) {
            fArr2[16] = f4;
            target.o = true;
        }
        float f5 = fArr2[18];
        float f6 = this.m;
        if (f5 == f6) {
            return;
        }
        fArr2[18] = f6;
        target.o = true;
    }

    public final boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof i)) {
            return false;
        }
        i iVar = (i) obj;
        return Float.compare(this.a, iVar.a) == 0 && Float.compare(this.b, iVar.b) == 0 && Float.compare(this.c, iVar.c) == 0 && Float.compare(this.d, iVar.d) == 0 && Float.compare(this.e, iVar.e) == 0 && Float.compare(this.f, iVar.f) == 0 && Float.compare(this.g, iVar.g) == 0 && Float.compare(this.h, iVar.h) == 0 && Float.compare(this.i, iVar.i) == 0 && Float.compare(this.j, iVar.j) == 0 && Float.compare(this.k, iVar.k) == 0 && Float.compare(this.l, iVar.l) == 0 && Float.compare(this.m, iVar.m) == 0 && Float.compare(this.n, iVar.n) == 0 && Float.compare(this.o, iVar.o) == 0;
    }

    public final int hashCode() {
        return Float.hashCode(this.o) + com.heytap.log.a.b(this.n, com.heytap.log.a.b(this.m, com.heytap.log.a.b(this.l, com.heytap.log.a.b(this.k, com.heytap.log.a.b(this.j, com.heytap.log.a.b(this.i, com.heytap.log.a.b(this.h, com.heytap.log.a.b(this.g, com.heytap.log.a.b(this.f, com.heytap.log.a.b(this.e, com.heytap.log.a.b(this.d, com.heytap.log.a.b(this.c, com.heytap.log.a.b(this.b, Float.hashCode(this.a) * 31, 31), 31), 31), 31), 31), 31), 31), 31), 31), 31), 31), 31), 31);
    }

    public final String toString() {
        return "OutlineParams(rectLineNearX=" + this.a + ", rectLineNearY=" + this.b + ", rectLineFarX=" + this.c + ", rectLineFarY=" + this.d + ", rectLineAlphaX=" + this.e + ", rectLineAlphaY=" + this.f + ", rectLineFadeX=" + this.g + ", rectLineFadeY=" + this.h + ", rectLineFadeZ=" + this.i + ", rectLineFadeW=" + this.j + ", angle=" + this.k + ", rectLinePara=" + this.l + ", rectLineColorPara=" + this.m + ", standardWidth=" + this.n + ", standardHeight=" + this.o + ")";
    }

    public i(float f, float f2, float f3, float f4, float f5, float f6, float f7, float f8, float f9, float f10, float f11, float f12, float f13, float f14, float f15) {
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
        this.m = f13;
        this.n = f14;
        this.o = f15;
    }
}

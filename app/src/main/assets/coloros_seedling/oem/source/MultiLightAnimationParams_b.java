package com.oplus.systemui.plugins.shared.template.component.light;

import kotlin.jvm.internal.Intrinsics;

/* JADX INFO: loaded from: classes.dex */
public final class b {
    public static final b d = new b(0.3f, 500.0f, 2000.0f);
    public static final b e = new b(0.6f, 1000.0f, 1000.0f);
    public final float a;
    public final float b;
    public final float c;

    public b(float f, float f2, float f3) {
        this.a = f;
        this.b = f2;
        this.c = f3;
    }

    public final void a(g target) {
        Intrinsics.checkNotNullParameter(target, "target");
        float[] fArr = target.t;
        fArr[2] = this.a;
        fArr[3] = this.b;
        target.u = true;
        target.t[12] = Float.valueOf(this.c).floatValue();
        target.u = true;
    }

    public final boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof b)) {
            return false;
        }
        b bVar = (b) obj;
        return Float.compare(this.a, bVar.a) == 0 && Float.compare(this.b, bVar.b) == 0 && Float.compare(this.c, bVar.c) == 0;
    }

    public final int hashCode() {
        return Float.hashCode(this.c) + com.heytap.log.a.b(this.b, Float.hashCode(this.a) * 31, 31);
    }

    public final String toString() {
        return "CircleParams(speed=" + this.a + ", freq=" + this.b + ", fadeIn=" + this.c + ")";
    }
}

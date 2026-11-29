package com.oplus.systemui.plugins.shared.template.component.view.coniclight;

import android.content.res.Resources;
import android.graphics.Canvas;
import com.oplus.systemui.plugins.common.util.o;
import com.oplus.systemui.plugins.r8.AbstractC0594uc;
import com.oplus.systemui.plugins.r8.C0086c5;
import com.oplus.systemui.plugins.shared.data.media.model.w;
import com.oplus.systemui.plugins.shared.template.component.view.m;
import java.util.Map;
import kotlin.jvm.internal.Intrinsics;

/* JADX INFO: loaded from: classes2.dex */
public final class c {
    public static final Object k = a.c;
    public static final Object l = a.d;
    public final m a;
    public a b;
    public f c;
    public boolean d;
    public boolean e;
    public boolean f;
    public boolean g;
    public boolean h;
    public float i;
    public float j;

    public c(m requestInvalidate) {
        Intrinsics.checkNotNullParameter(requestInvalidate, "requestInvalidate");
        this.a = requestInvalidate;
        this.e = true;
        this.i = Float.NaN;
        this.j = Float.NaN;
    }

    public final void a(Map map, float f) {
        b bVar;
        b bVar2;
        for (Map.Entry entry : map.entrySet()) {
            String str = (String) entry.getKey();
            float fFloatValue = ((Number) entry.getValue()).floatValue();
            a aVar = this.b;
            if (aVar != null && (bVar2 = aVar.a) != null) {
                bVar2.c(str, fFloatValue);
            }
        }
        a aVar2 = this.b;
        if (aVar2 == null || (bVar = aVar2.a) == null) {
            return;
        }
        bVar.b(f);
    }

    public final void b(Canvas canvas, int i, int i2, float f, float f2, boolean z, boolean z2) {
        b bVar;
        b bVar2;
        b bVar3;
        b bVar4;
        Intrinsics.checkNotNullParameter(canvas, "canvas");
        if (!this.d || this.b == null) {
            return;
        }
        this.i = f;
        this.j = f2;
        f fVar = this.c;
        if (z2 || this.h || ((fVar != null && fVar.f.i) || (fVar != null && fVar.e.i))) {
            float f3 = Float.isNaN(f) ? this.i : f;
            float f4 = Float.isNaN(f2) ? this.j : f2;
            if (Float.isNaN(f3) || Float.isNaN(f4)) {
                return;
            }
            a aVar = this.b;
            if (aVar != null && (bVar4 = aVar.a) != null) {
                bVar4.j = AbstractC0594uc.d(z ? 1.0f : 0.0f, 0.0f, 1.0f);
                bVar4.k = true;
            }
            a aVar2 = this.b;
            if (aVar2 != null && (bVar3 = aVar2.a) != null) {
                float[] fArr = bVar3.l;
                fArr[0] = f3;
                fArr[1] = f4;
                bVar3.m = true;
            }
            if (fVar != null && fVar.e.i) {
                fVar.a(fVar.c, true);
                a aVar3 = this.b;
                if (aVar3 != null && (bVar2 = aVar3.a) != null) {
                    bVar2.b(1.0f);
                }
            } else if ((fVar != null && fVar.f.i) || this.h) {
                float f5 = fVar != null ? fVar.c : 0.0f;
                if (fVar != null) {
                    fVar.a(f5, false);
                }
                a aVar4 = this.b;
                if (aVar4 != null && (bVar = aVar4.a) != null) {
                    bVar.b(1.0f);
                }
            } else if ((this.f || this.g) && this.g) {
                g();
            } else {
                f();
            }
            a aVar5 = this.b;
            if (aVar5 != null) {
                float f6 = i;
                float f7 = i2;
                Intrinsics.checkNotNullParameter(canvas, "canvas");
                b bVar5 = aVar5.a;
                float[] fArr2 = bVar5.b;
                fArr2[0] = f6;
                fArr2[1] = f7;
                bVar5.c = true;
                bVar5.a(false);
                canvas.drawRect(0.0f, 0.0f, f6, f7, aVar5.b);
            }
            if (d() || this.f) {
                this.a.invoke();
            }
        }
    }

    public final void c() {
        if (this.b != null) {
            return;
        }
        a aVar = new a();
        this.b = aVar;
        b bVar = aVar.a;
        bVar.getClass();
        bVar.h = AbstractC0594uc.d(2.0f, 0.0f, 10.0f);
        bVar.i = true;
        float f = Resources.getSystem().getDisplayMetrics().density;
        bVar.d = AbstractC0594uc.d(f, 0.0f, 10.0f);
        bVar.e = true;
        bVar.n = AbstractC0594uc.d(f * 64.0f, 10.0f, 2000.0f);
        bVar.o = true;
        bVar.D = AbstractC0594uc.d(0.026f, 0.0f, 0.1f);
        bVar.E = true;
        bVar.J = AbstractC0594uc.d(1.2f, 0.0f, 3.0f);
        bVar.K = true;
        bVar.L = AbstractC0594uc.d(1.74f, 0.0f, 3.0f);
        bVar.M = true;
        f();
    }

    public final boolean d() {
        if (this.h) {
            return true;
        }
        f fVar = this.c;
        if (fVar != null) {
            return fVar.e.i || fVar.f.i;
        }
        return false;
    }

    public final void e() {
        c();
        this.h = false;
        if (!this.e) {
            g();
            return;
        }
        a aVar = this.b;
        if (aVar == null) {
            throw new IllegalStateException("lightPaintHost must be initialized before ProgressLightAnimation");
        }
        f fVar = this.c;
        if (fVar == null) {
            fVar = new f(aVar.a, this.a);
            this.c = fVar;
        }
        C0086c5 c0086c5 = fVar.e;
        if (c0086c5.i) {
            return;
        }
        fVar.b();
        fVar.c = 0.0f;
        fVar.a(0.0f, true);
        fVar.a.b(1.0f);
        c0086c5.j(0.0f);
        c0086c5.p();
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r0v0, types: [java.lang.Object, java.util.Map] */
    public final void f() {
        a(k, 0.0f);
        f fVar = this.c;
        if (fVar != null) {
            fVar.a.b(0.0f);
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r0v0, types: [java.lang.Object, java.util.Map] */
    public final void g() {
        a(l, 1.0f);
        f fVar = this.c;
        if (fVar != null) {
            fVar.a.b(1.0f);
        }
    }

    public final void h(boolean z) {
        f fVar;
        if (!z && (fVar = this.c) != null && fVar.e.i) {
            o.d("Template", "ProgressConicLight", "syncConicDisplay suppressed hide during segment open", null, 8);
            return;
        }
        boolean z2 = this.g;
        if (z2 == z) {
            return;
        }
        this.g = z;
        if (this.d) {
            o.d("Template", "ProgressConicLight", "syncConicDisplay shouldDisplay=" + z + " wasDisplaying=" + z2, null, 8);
            if (z) {
                f fVar2 = this.c;
                if (fVar2 == null || !fVar2.e.i) {
                    e();
                    return;
                }
                return;
            }
            if (!this.e) {
                f();
                return;
            }
            this.h = true;
            a aVar = this.b;
            if (aVar == null) {
                throw new IllegalStateException("lightPaintHost must be initialized before ProgressLightAnimation");
            }
            f fVar3 = this.c;
            m mVar = this.a;
            if (fVar3 == null) {
                fVar3 = new f(aVar.a, mVar);
                this.c = fVar3;
            }
            fVar3.d = new w(9, this);
            o.t("Template", "ProgressConicLight", "requestHideTransition");
            C0086c5 c0086c5 = fVar3.f;
            if (!c0086c5.i) {
                fVar3.b();
                fVar3.c = 0.0f;
                fVar3.a(0.0f, false);
                fVar3.a.b(1.0f);
                c0086c5.j(0.0f);
                c0086c5.p();
            }
            mVar.invoke();
        }
    }
}

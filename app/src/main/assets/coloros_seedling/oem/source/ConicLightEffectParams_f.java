package com.oplus.systemui.plugins.shared.template.component.view.coniclight;

import com.oplus.systemui.plugins.r8.AbstractC0029a4;
import com.oplus.systemui.plugins.r8.C0086c5;
import com.oplus.systemui.plugins.r8.C0253i5;
import com.oplus.systemui.plugins.r8.Pa;
import com.oplus.systemui.plugins.r8.Y3;
import com.oplus.systemui.plugins.r8.Z3;
import com.oplus.systemui.plugins.shared.data.media.model.w;
import com.oplus.systemui.plugins.shared.template.component.view.m;
import java.util.Iterator;
import java.util.Map;
import kotlin.jvm.internal.Intrinsics;

/* JADX INFO: loaded from: classes2.dex */
public final class f {
    public final b a;
    public final m b;
    public float c;
    public w d;
    public final C0086c5 e;
    public final C0086c5 f;

    public f(b shaderParams, m requestInvalidate) {
        Intrinsics.checkNotNullParameter(shaderParams, "shaderParams");
        Intrinsics.checkNotNullParameter(requestInvalidate, "requestInvalidate");
        this.a = shaderParams;
        this.b = requestInvalidate;
        C0086c5 c0086c5C = c(0.08f);
        final int i = 0;
        c0086c5C.b(new Z3(this) { // from class: com.oplus.systemui.plugins.shared.template.component.view.coniclight.d
            public final /* synthetic */ f b;

            {
                this.b = this;
            }

            @Override // com.oplus.systemui.plugins.r8.Z3
            public final void a(float f) {
                switch (i) {
                    case 0:
                        f fVar = this.b;
                        fVar.c = f;
                        fVar.a(f, true);
                        fVar.a.b(1.0f);
                        fVar.b.invoke();
                        break;
                    default:
                        f fVar2 = this.b;
                        fVar2.c = f;
                        fVar2.a(f, false);
                        fVar2.a.b(1.0f);
                        fVar2.b.invoke();
                        break;
                }
            }
        });
        c0086c5C.a(new Y3(this) { // from class: com.oplus.systemui.plugins.shared.template.component.view.coniclight.e
            public final /* synthetic */ f b;

            {
                this.b = this;
            }

            /* JADX WARN: Type inference failed for: r1v2, types: [java.lang.Object, java.util.Map] */
            /* JADX WARN: Type inference failed for: r1v6, types: [java.lang.Object, java.util.Map] */
            @Override // com.oplus.systemui.plugins.r8.Y3
            public final void a(AbstractC0029a4 abstractC0029a4, boolean z, float f, float f2) {
                b bVar;
                switch (i) {
                    case 0:
                        f fVar = this.b;
                        fVar.getClass();
                        Iterator it = a.d.entrySet().iterator();
                        while (true) {
                            boolean zHasNext = it.hasNext();
                            b bVar2 = fVar.a;
                            if (!zHasNext) {
                                bVar2.b(1.0f);
                                fVar.b.invoke();
                            } else {
                                Map.Entry entry = (Map.Entry) it.next();
                                bVar2.c((String) entry.getKey(), ((Number) entry.getValue()).floatValue());
                            }
                            break;
                        }
                        break;
                    default:
                        f fVar2 = this.b;
                        fVar2.getClass();
                        Iterator it2 = a.c.entrySet().iterator();
                        while (true) {
                            boolean zHasNext2 = it2.hasNext();
                            bVar = fVar2.a;
                            if (!zHasNext2) {
                                break;
                            }
                            Map.Entry entry2 = (Map.Entry) it2.next();
                            bVar.c((String) entry2.getKey(), ((Number) entry2.getValue()).floatValue());
                        }
                        bVar.b(0.0f);
                        w wVar = fVar2.d;
                        if (wVar != null) {
                            wVar.invoke();
                        }
                        fVar2.b.invoke();
                        break;
                }
            }
        });
        this.e = c0086c5C;
        C0086c5 c0086c5C2 = c(0.3f);
        final int i2 = 1;
        c0086c5C2.b(new Z3(this) { // from class: com.oplus.systemui.plugins.shared.template.component.view.coniclight.d
            public final /* synthetic */ f b;

            {
                this.b = this;
            }

            @Override // com.oplus.systemui.plugins.r8.Z3
            public final void a(float f) {
                switch (i2) {
                    case 0:
                        f fVar = this.b;
                        fVar.c = f;
                        fVar.a(f, true);
                        fVar.a.b(1.0f);
                        fVar.b.invoke();
                        break;
                    default:
                        f fVar2 = this.b;
                        fVar2.c = f;
                        fVar2.a(f, false);
                        fVar2.a.b(1.0f);
                        fVar2.b.invoke();
                        break;
                }
            }
        });
        c0086c5C2.a(new Y3(this) { // from class: com.oplus.systemui.plugins.shared.template.component.view.coniclight.e
            public final /* synthetic */ f b;

            {
                this.b = this;
            }

            /* JADX WARN: Type inference failed for: r1v2, types: [java.lang.Object, java.util.Map] */
            /* JADX WARN: Type inference failed for: r1v6, types: [java.lang.Object, java.util.Map] */
            @Override // com.oplus.systemui.plugins.r8.Y3
            public final void a(AbstractC0029a4 abstractC0029a4, boolean z, float f, float f2) {
                b bVar;
                switch (i2) {
                    case 0:
                        f fVar = this.b;
                        fVar.getClass();
                        Iterator it = a.d.entrySet().iterator();
                        while (true) {
                            boolean zHasNext = it.hasNext();
                            b bVar2 = fVar.a;
                            if (!zHasNext) {
                                bVar2.b(1.0f);
                                fVar.b.invoke();
                            } else {
                                Map.Entry entry = (Map.Entry) it.next();
                                bVar2.c((String) entry.getKey(), ((Number) entry.getValue()).floatValue());
                            }
                            break;
                        }
                        break;
                    default:
                        f fVar2 = this.b;
                        fVar2.getClass();
                        Iterator it2 = a.c.entrySet().iterator();
                        while (true) {
                            boolean zHasNext2 = it2.hasNext();
                            bVar = fVar2.a;
                            if (!zHasNext2) {
                                break;
                            }
                            Map.Entry entry2 = (Map.Entry) it2.next();
                            bVar.c((String) entry2.getKey(), ((Number) entry2.getValue()).floatValue());
                        }
                        bVar.b(0.0f);
                        w wVar = fVar2.d;
                        if (wVar != null) {
                            wVar.invoke();
                        }
                        fVar2.b.invoke();
                        break;
                }
            }
        });
        this.f = c0086c5C2;
    }

    public static C0086c5 c(float f) {
        C0086c5 c0086c5 = new C0086c5(new Pa(0.0f));
        c0086c5.h(0.01f);
        c0086c5.c = 0.0f;
        C0253i5 c0253i5 = new C0253i5();
        c0253i5.a(0.0f);
        c0253i5.b(f);
        c0253i5.i = 1.0f;
        c0086c5.z = c0253i5;
        return c0086c5;
    }

    /* JADX WARN: Type inference failed for: r0v0, types: [java.lang.Object, java.util.Map] */
    /* JADX WARN: Type inference failed for: r2v0, types: [java.lang.Object, java.util.Map] */
    /* JADX WARN: Type inference failed for: r3v0, types: [java.lang.Object, java.util.Map] */
    public final void a(float f, boolean z) {
        for (String str : a.d.keySet()) {
            Float f2 = (Float) a.c.get(str);
            if (f2 == null) {
                return;
            }
            float fFloatValue = f2.floatValue();
            Float f3 = (Float) a.d.get(str);
            if (f3 == null) {
                return;
            }
            float fFloatValue2 = f3.floatValue();
            this.a.c(str, z ? com.heytap.log.a.a(fFloatValue2, fFloatValue, f, fFloatValue) : fFloatValue2 - ((fFloatValue2 - fFloatValue) * f));
        }
    }

    public final void b() {
        C0086c5 c0086c5 = this.f;
        if (c0086c5.i) {
            c0086c5.c();
        }
        C0086c5 c0086c6 = this.e;
        if (c0086c6.i) {
            c0086c6.c();
        }
    }
}

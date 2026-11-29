package com.oplus.systemui.plugins.shared.template.component.light;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.view.animation.LinearInterpolator;
import com.oplus.systemui.livealert.classic.origin.m;
import com.oplus.systemui.plugins.common.util.o;
import com.oplus.systemui.plugins.r8.AbstractC0517rj;
import com.oplus.systemui.plugins.r8.AbstractC0594uc;
import com.oplus.systemui.plugins.r8.C0709yf;
import com.oplus.systemui.plugins.r8.F2;
import com.oplus.systemui.plugins.r8.InterfaceC0206ge;
import com.oplus.systemui.plugins.shared.data.media.model.w;
import com.oplus.systemui.plugins.shared.template.component.model.F;
import com.oplus.systemui.plugins.shared.template.component.model.PositionEnum;
import com.oplus.wrapper.os.SystemProperties;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import kotlin.Pair;
import kotlin.Result;
import kotlin.Unit;
import kotlin.jvm.functions.Function3;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;
import org.json.JSONTokener;

/* JADX INFO: loaded from: classes.dex */
public final class f extends Drawable {
    public final Context a;
    public String b;
    public final long c;
    public final InterfaceC0206ge d;
    public final g e;
    public Pair f;
    public Pair g;
    public Pair h;
    public PositionEnum i;
    public float j;
    public float k;
    public boolean l;
    public int m;
    public MultiLightDrawable$CircleAnimState n;
    public c o;
    public a p;
    public long q;
    public final ValueAnimator r;
    public final Paint s;

    public f(Context context, String name) {
        Intrinsics.checkNotNullParameter(context, "context");
        Intrinsics.checkNotNullParameter(name, "name");
        this.a = context;
        this.b = name;
        this.c = SystemProperties.getLong("persist.systemui.ml_interval", 33L);
        this.d = kotlin.a.b(new w(1, this));
        g gVar = new g();
        this.e = gVar;
        Float fValueOf = Float.valueOf(0.0f);
        this.f = new Pair(fValueOf, fValueOf);
        this.m = -1;
        this.n = MultiLightDrawable$CircleAnimState.b;
        ValueAnimator valueAnimatorOfFloat = ValueAnimator.ofFloat(0.0f, 1.0f);
        valueAnimatorOfFloat.setInterpolator(new LinearInterpolator());
        valueAnimatorOfFloat.setDuration(1000L);
        valueAnimatorOfFloat.addUpdateListener(new C0709yf(12, this));
        e eVar = new e(this);
        valueAnimatorOfFloat.addListener(eVar);
        valueAnimatorOfFloat.addPauseListener(eVar);
        this.r = valueAnimatorOfFloat;
        Paint paint = new Paint(1);
        this.s = paint;
        paint.setShader(gVar.a);
    }

    public static void a(int i, Function3 function3) {
        function3.invoke(Float.valueOf(Color.red(i) / 255.0f), Float.valueOf(Color.green(i) / 255.0f), Float.valueOf(Color.blue(i) / 255.0f));
    }

    public final void b(List lights) {
        boolean z;
        Object objA;
        Intrinsics.checkNotNullParameter(lights, "lights");
        o.t("Template", "MultiLightDrawable", "[" + this.b + "] applyLight with " + lights);
        ArrayList arrayList = new ArrayList();
        for (Object obj : lights) {
            if ((((F) obj).c & 16777215) != 0) {
                arrayList.add(obj);
            }
        }
        if (arrayList.isEmpty()) {
            z = false;
            break;
        }
        int size = arrayList.size();
        int i = 0;
        while (true) {
            if (i >= size) {
                z = false;
                break;
            }
            Object obj2 = arrayList.get(i);
            i++;
            if (((F) obj2).b == 3) {
                z = true;
                break;
            }
        }
        boolean z2 = this.l;
        g params = this.e;
        if (z2) {
            params.b();
            this.l = false;
        }
        o(null);
        n(null);
        if (!z) {
            p(null);
        }
        int size2 = arrayList.size();
        int i2 = 0;
        while (i2 < size2) {
            Object obj3 = arrayList.get(i2);
            i2++;
            F f = (F) obj3;
            if (StringsKt.isBlank(f.h)) {
                if (this.l) {
                    params.b();
                    this.l = false;
                }
                int i3 = f.b;
                if (i3 == 1) {
                    o(F.b(f, null, false, 2039));
                } else if (i3 == 2) {
                    n(f);
                } else if (i3 != 3) {
                    o.j("Template", "MultiLightDrawable", "applyParams error: unsupported type " + i3, 8);
                } else {
                    p(f);
                }
            } else {
                String json = f.h;
                Intrinsics.checkNotNullParameter(json, "str");
                try {
                    this.g = null;
                    this.h = null;
                    this.i = null;
                    Set set = l.a;
                    Intrinsics.checkNotNullParameter(json, "json");
                    Intrinsics.checkNotNullParameter(params, "params");
                    l.d(new JSONTokener(json).nextValue(), params);
                    invalidateSelf();
                    objA = Unit.a;
                } catch (Throwable th) {
                    objA = kotlin.b.a(th);
                }
                Throwable thA = Result.a(objA);
                if (thA != null) {
                    o.j("Template", "MultiLightDrawable", "applyParams error: " + thA, 8);
                }
                this.l = true;
            }
        }
    }

    public final void c(View targetView) {
        Intrinsics.checkNotNullParameter(targetView, "targetView");
        targetView.setBackground(this);
        targetView.setLayerType(2, null);
        float width = targetView.getWidth();
        float height = targetView.getHeight();
        Float fValueOf = Float.valueOf(0.0f);
        l(width, height, fValueOf, fValueOf);
    }

    public final void d(String reason) {
        Intrinsics.checkNotNullParameter(reason, "reason");
        if (com.oplus.systemui.plugins.common.config.b.d.q().a) {
            g gVar = this.e;
            gVar.getClass();
            Intrinsics.checkNotNullParameter(reason, "reason");
            StringBuilder sb = new StringBuilder();
            sb.append("[" + reason + "] u_commonArray: ");
            sb.append(F2.T(gVar.d, new m(18)));
            sb.append(", u_edgeArray: ");
            sb.append(F2.T(gVar.n, new m(19)));
            sb.append(", u_shadowArray: ");
            sb.append(F2.T(gVar.i, new m(20)));
            sb.append(", u_circleArray: ");
            sb.append(F2.T(gVar.t, new m(21)));
            sb.append(", u_cornerType: " + gVar.b + ", u_edge: " + gVar.k + ", u_shadow: " + gVar.f + ", ");
            float f = gVar.p;
            int i = gVar.v;
            StringBuilder sb2 = new StringBuilder("u_circle: ");
            sb2.append(f);
            sb2.append(", circleRepeatCount: ");
            sb2.append(i);
            sb.append(sb2.toString());
            o.t("Template", "MultiLightShaderParams", sb.toString());
            String str = this.b;
            int iHashCode = hashCode();
            Pair pair = this.f;
            Pair pair2 = this.g;
            Pair pair3 = this.h;
            PositionEnum positionEnum = this.i;
            float f2 = this.j;
            float f3 = this.k;
            int i2 = this.m;
            MultiLightDrawable$CircleAnimState multiLightDrawable$CircleAnimState = this.n;
            boolean zIsRunning = this.r.isRunning();
            StringBuilder sbM = AbstractC0517rj.m("[", reason, "] [", str, "@");
            sbM.append(iHashCode);
            sbM.append("] curSize: ");
            sbM.append(pair);
            sbM.append(", outlinePos: ");
            sbM.append(pair2);
            sbM.append(", innerShadowPos: ");
            sbM.append(pair3);
            sbM.append(", circlePos: ");
            sbM.append(positionEnum);
            sbM.append(", (");
            sbM.append(f2);
            sbM.append("/");
            sbM.append(f3);
            sbM.append("), repeatCount: ");
            sbM.append(i2);
            sbM.append(", circleAnimState: ");
            sbM.append(multiLightDrawable$CircleAnimState);
            sbM.append(", frameInterval: ");
            sbM.append(this.c);
            sbM.append(", isRunning: ");
            sbM.append(zIsRunning);
            o.t("Template", "MultiLightDrawable", sbM.toString());
        }
    }

    @Override // android.graphics.drawable.Drawable
    public final void draw(Canvas canvas) {
        MultiLightDrawable$CircleAnimState multiLightDrawable$CircleAnimState;
        Intrinsics.checkNotNullParameter(canvas, "canvas");
        g gVar = this.e;
        boolean z = true;
        if ((gVar.p == 0.0f) || ((multiLightDrawable$CircleAnimState = this.n) != MultiLightDrawable$CircleAnimState.c && multiLightDrawable$CircleAnimState != MultiLightDrawable$CircleAnimState.d)) {
            z = false;
        }
        if (gVar.f == 0.0f && gVar.k == 0.0f && !z) {
            return;
        }
        if (!canvas.isHardwareAccelerated()) {
            o.j("Template", "MultiLightDrawable", "called on non-hardware accelerated canvas.", 8);
        } else {
            gVar.a(false, z);
            canvas.drawRect(getBounds(), this.s);
        }
    }

    public final void e() {
        Pair pair;
        PositionEnum positionEnum = this.i;
        if (positionEnum == null) {
            return;
        }
        Pair pair2 = (Pair) ((Map) this.d.getValue()).get(positionEnum);
        if (pair2 == null) {
            pair2 = new Pair(Float.valueOf(0.0f), Float.valueOf(0.0f));
        }
        if (positionEnum == PositionEnum.DEFAULT) {
            positionEnum = PositionEnum.LEFT;
        }
        PositionEnum positionEnumH = h(positionEnum);
        Pair pair3 = this.f;
        float fFloatValue = ((Number) pair3.a()).floatValue();
        float fFloatValue2 = ((Number) pair3.b()).floatValue();
        int i = positionEnumH == null ? -1 : d.a[positionEnumH.ordinal()];
        if (i == 1) {
            pair = new Pair(Float.valueOf(-((fFloatValue / 2.0f) - ((Number) pair2.c()).floatValue())), pair2.d());
        } else if (i == 2) {
            pair = new Pair(Float.valueOf((fFloatValue / 2.0f) - ((Number) pair2.c()).floatValue()), pair2.d());
        } else if (i == 3) {
            pair = new Pair(Float.valueOf(0.0f), Float.valueOf((-fFloatValue2) / 2.0f));
        } else if (i != 4) {
            pair = i != 5 ? new Pair(Float.valueOf(0.0f), Float.valueOf(0.0f)) : new Pair(Float.valueOf(this.j), Float.valueOf(this.k));
        } else {
            pair = new Pair(Float.valueOf(0.0f), Float.valueOf(fFloatValue2 / 2.0f));
        }
        float fFloatValue3 = ((Number) pair.a()).floatValue();
        float fFloatValue4 = ((Number) pair.b()).floatValue();
        g gVar = this.e;
        float[] fArr = gVar.t;
        fArr[0] = fFloatValue3;
        fArr[1] = fFloatValue4;
        gVar.u = true;
    }

    public final void f() {
        Pair pair = this.h;
        k kVar = null;
        PositionEnum positionEnumH = h(pair != null ? (PositionEnum) pair.c() : null);
        Pair pair2 = this.h;
        if (pair2 != null) {
            if (pair2.d() != null) {
                kVar = (k) pair2.d();
            } else {
                int i = positionEnumH == null ? -1 : j.a[positionEnumH.ordinal()];
                if (i != -1) {
                    if (i == 1) {
                        kVar = k.n;
                    } else if (i != 2) {
                        kVar = (i == 3 || i != 4) ? k.o : k.p;
                    } else {
                        kVar = k.m;
                    }
                }
            }
            if (kVar == null) {
                return;
            }
            g gVar = this.e;
            kVar.a(gVar);
            Pair pair3 = this.f;
            float fFloatValue = ((Number) pair3.a()).floatValue();
            float fFloatValue2 = ((Number) pair3.b()).floatValue();
            float f = kVar.k;
            float f2 = kVar.l;
            float f3 = (kVar.c * ((fFloatValue + fFloatValue2) * 2.0f)) / ((f + f2) * 2.0f);
            float[] fArr = gVar.i;
            if (fArr[5] != f3) {
                fArr[5] = f3;
                gVar.j = true;
            }
            int i2 = positionEnumH != null ? d.a[positionEnumH.ordinal()] : -1;
            float f4 = kVar.d;
            float f5 = kVar.e;
            if (i2 == 1 || i2 == 2) {
                fArr[6] = (f4 * fFloatValue) / f;
                fArr[7] = -f5;
                gVar.j = true;
            } else {
                fArr[6] = f4;
                fArr[7] = -((f5 * fFloatValue2) / f2);
                gVar.j = true;
            }
        }
    }

    public final void g() {
        i iVar = i.p;
        Pair pair = this.g;
        PositionEnum positionEnumH = h(pair != null ? (PositionEnum) pair.c() : null);
        Pair pair2 = this.g;
        if (pair2 != null) {
            if (pair2.d() != null) {
                iVar = (i) pair2.d();
            } else {
                int i = positionEnumH == null ? -1 : h.a[positionEnumH.ordinal()];
                if (i == -1) {
                    iVar = null;
                } else if (i == 1) {
                    iVar = i.q;
                } else if (i != 2) {
                    iVar = i != 3 ? i.s : i.r;
                }
            }
            if (iVar == null) {
                return;
            }
            g gVar = this.e;
            iVar.a(gVar);
            Pair pair3 = this.f;
            float fFloatValue = ((Number) pair3.a()).floatValue();
            float fFloatValue2 = ((Number) pair3.b()).floatValue();
            if (fFloatValue <= 0.0f || fFloatValue2 <= 0.0f || positionEnumH == PositionEnum.LEFT || positionEnumH == PositionEnum.RIGHT) {
                return;
            }
            Context context = this.a;
            float f = (fFloatValue2 + fFloatValue) * 2.0f;
            float f2 = fFloatValue / f;
            gVar.f(Float.valueOf(f2), Float.valueOf((o.f(context, 30.0f) * 2.0f) / f), Float.valueOf(f2), Float.valueOf((o.f(context, 38.0f) * 2.0f) / f));
        }
    }

    @Override // android.graphics.drawable.Drawable
    public final int getIntrinsicHeight() {
        return (int) ((Number) this.f.d()).floatValue();
    }

    @Override // android.graphics.drawable.Drawable
    public final int getIntrinsicWidth() {
        return (int) ((Number) this.f.c()).floatValue();
    }

    @Override // android.graphics.drawable.Drawable
    public final int getOpacity() {
        return -3;
    }

    public final PositionEnum h(PositionEnum positionEnum) {
        if (positionEnum == null) {
            return null;
        }
        if (o.u(this.a)) {
            int iOrdinal = positionEnum.ordinal();
            if (iOrdinal == 1) {
                return PositionEnum.RIGHT;
            }
            if (iOrdinal == 3) {
                return PositionEnum.LEFT;
            }
        }
        return positionEnum;
    }

    public final void i() {
        ValueAnimator valueAnimator = this.r;
        if (valueAnimator.isRunning()) {
            g gVar = this.e;
            if (gVar.z == 0) {
                gVar.z = SystemClock.uptimeMillis();
            }
            this.n = MultiLightDrawable$CircleAnimState.d;
            valueAnimator.pause();
            invalidateSelf();
        }
    }

    public final void j() {
        o.t("Template", "MultiLightDrawable", "release shader " + this.b);
        ValueAnimator valueAnimator = this.r;
        if (valueAnimator.isRunning()) {
            valueAnimator.cancel();
        }
        this.s.setShader(null);
        setCallback(null);
    }

    public final void k() {
        MultiLightDrawable$CircleAnimState multiLightDrawable$CircleAnimState;
        if (this.o == null || (multiLightDrawable$CircleAnimState = this.n) == MultiLightDrawable$CircleAnimState.e) {
            return;
        }
        g gVar = this.e;
        if ((gVar.p == 0.0f) || this.m == 0) {
            return;
        }
        if (multiLightDrawable$CircleAnimState != MultiLightDrawable$CircleAnimState.d) {
            q(false);
            return;
        }
        if (gVar.z != 0) {
            gVar.w = (SystemClock.uptimeMillis() - gVar.z) + gVar.w;
            gVar.z = 0L;
        }
        this.n = MultiLightDrawable$CircleAnimState.c;
        this.r.resume();
        invalidateSelf();
    }

    public final void l(float f, float f2, Float f3, Float f4) {
        o.d("Template", "MultiLightDrawable", "setCommonSizeParams: " + f + ", " + f2 + ", " + f3 + ", " + f4, null, 8);
        this.f = new Pair(Float.valueOf(f), Float.valueOf(f2));
        g gVar = this.e;
        float[] fArr = gVar.d;
        if (fArr[0] != f || fArr[1] != f2) {
            fArr[0] = f;
            fArr[1] = f2;
            gVar.e = true;
        }
        if (f3 != null) {
            fArr[2] = f3.floatValue();
        }
        if (f4 != null) {
            fArr[3] = f4.floatValue();
        }
        if (f3 != null || f4 != null) {
            gVar.e = true;
        }
        float[] fArr2 = gVar.d;
        fArr2[4] = f;
        fArr2[5] = f2;
        gVar.e = true;
        f();
        e();
        g();
        invalidateSelf();
    }

    public final void m(Integer num, Float f, Float f2) {
        g gVar = this.e;
        if (num != null) {
            int iIntValue = num.intValue();
            gVar.getClass();
            gVar.b = AbstractC0594uc.e(iIntValue, 1, 2);
            gVar.c = true;
        }
        float[] fArr = gVar.d;
        fArr[6] = f.floatValue();
        fArr[7] = f.floatValue();
        fArr[8] = f.floatValue();
        fArr[9] = f.floatValue();
        gVar.e = true;
        if (f2 != null) {
            float fFloatValue = f2.floatValue();
            gVar.getClass();
            gVar.d[10] = AbstractC0594uc.d(fFloatValue, 0.0f, 3.0f);
            gVar.e = true;
        }
        invalidateSelf();
    }

    public final void n(F f) {
        boolean z = f != null;
        g gVar = this.e;
        gVar.getClass();
        gVar.f = z ? 1.0f : 0.0f;
        gVar.g = true;
        this.h = new Pair(f != null ? f.e : null, null);
        if (f != null) {
            a(f.c, new MultiLightDrawable$setInnerShadowLightParam$1(3, gVar, g.class, "setFadeOutColor", "setFadeOutColor(FFF)V", 0));
            Integer num = f.d;
            a(num != null ? num.intValue() : -1, new MultiLightDrawable$setInnerShadowLightParam$2(3, gVar, g.class, "setFadeInColor", "setFadeInColor(FFF)V", 0));
            f();
        }
        invalidateSelf();
    }

    public final void o(F f) {
        this.g = new Pair(f != null ? f.e : null, null);
        boolean z = f != null;
        g gVar = this.e;
        gVar.getClass();
        gVar.k = z ? 1.0f : 0.0f;
        gVar.l = true;
        if (f != null) {
            Integer num = f.d;
            a(num != null ? num.intValue() : -1, new MultiLightDrawable$setOutlineLightParam$1(3, gVar, g.class, "setRectLineColorEnd", "setRectLineColorEnd(FFF)V", 0));
            a(f.c, new MultiLightDrawable$setOutlineLightParam$2(3, gVar, g.class, "setRectLineColorStart", "setRectLineColorStart(FFF)V", 0));
            g();
        }
        invalidateSelf();
    }

    @Override // android.graphics.drawable.Drawable
    public final void onBoundsChange(Rect bounds) {
        Intrinsics.checkNotNullParameter(bounds, "bounds");
        l(bounds.width(), bounds.height(), null, null);
    }

    @Override // android.graphics.drawable.Drawable
    public final boolean onLayoutDirectionChanged(int i) {
        Pair pair = this.g;
        boolean z = (pair == null && this.h == null && this.i == null) ? false : true;
        if (z) {
            if (pair != null) {
                g();
            }
            if (this.h != null) {
                f();
            }
            if (this.i != null) {
                e();
            }
            invalidateSelf();
        }
        return z;
    }

    public final void p(F model) {
        boolean z = (model == null || model.g == 0 || !(model != null && model.f)) ? false : true;
        this.i = (!z || model == null) ? null : model.e;
        g gVar = this.e;
        if (!z) {
            this.o = null;
            this.j = 0.0f;
            this.k = 0.0f;
            int i = model != null ? model.g : 0;
            this.m = i;
            gVar.d(i);
            gVar.p = 0.0f;
            gVar.q = true;
            r();
            invalidateSelf();
            return;
        }
        if (model != null) {
            this.j = model.j;
            this.k = model.k;
            Intrinsics.checkNotNullParameter(model, "model");
            c cVar = new c(model.g, model.c, model.e, model.j, model.k);
            boolean zAreEqual = Intrinsics.areEqual(this.o, cVar);
            int i2 = model.g;
            this.m = i2;
            gVar.d(i2);
            if (zAreEqual && this.n == MultiLightDrawable$CircleAnimState.e) {
                invalidateSelf();
                return;
            }
            gVar.p = 1.0f;
            gVar.q = true;
            e();
            (this.m < 0 ? b.d : b.e).a(gVar);
            a(model.c, new MultiLightDrawable$setSpreadLightParam$1(3, gVar, g.class, "setCircleColor", "setCircleColor(FFF)V", 0));
            if (!zAreEqual) {
                r();
                this.o = cVar;
                q(true);
            } else if (this.n == MultiLightDrawable$CircleAnimState.b) {
                q(false);
            }
        }
        invalidateSelf();
    }

    public final void q(boolean z) {
        MultiLightDrawable$CircleAnimState multiLightDrawable$CircleAnimState;
        int i;
        if (this.o == null || (multiLightDrawable$CircleAnimState = this.n) == MultiLightDrawable$CircleAnimState.e) {
            return;
        }
        g gVar = this.e;
        if ((gVar.p == 0.0f) || this.m == 0) {
            return;
        }
        if (multiLightDrawable$CircleAnimState == MultiLightDrawable$CircleAnimState.d) {
            k();
            return;
        }
        MultiLightDrawable$CircleAnimState multiLightDrawable$CircleAnimState2 = MultiLightDrawable$CircleAnimState.c;
        if (multiLightDrawable$CircleAnimState != multiLightDrawable$CircleAnimState2) {
            ValueAnimator valueAnimator = this.r;
            if (valueAnimator.isRunning()) {
                return;
            }
            if (z) {
                gVar.c();
            }
            valueAnimator.setRepeatCount(this.m < 0 ? -1 : 0);
            long j = 1000;
            if (this.m >= 0 && (i = gVar.v) >= 0) {
                float[] fArr = gVar.t;
                float f = fArr[3];
                if (f < 0.001f) {
                    f = 0.001f;
                }
                float f2 = fArr[2];
                j = (long) (((i * f) / ((f2 >= 0.001f ? f2 : 0.001f) * 1000.0f)) * 1000.0f);
                if (j < 1) {
                    j = 1;
                }
            }
            valueAnimator.setDuration(j);
            this.n = multiLightDrawable$CircleAnimState2;
            valueAnimator.start();
            invalidateSelf();
        }
    }

    public final void r() {
        ValueAnimator valueAnimator = this.r;
        if (!valueAnimator.isStarted()) {
            this.n = MultiLightDrawable$CircleAnimState.b;
            return;
        }
        MultiLightDrawable$CircleAnimState multiLightDrawable$CircleAnimState = MultiLightDrawable$CircleAnimState.f;
        this.n = multiLightDrawable$CircleAnimState;
        valueAnimator.cancel();
        if (this.n == multiLightDrawable$CircleAnimState) {
            this.n = MultiLightDrawable$CircleAnimState.b;
        }
    }

    @Override // android.graphics.drawable.Drawable
    public final void setAlpha(int i) {
        this.s.setAlpha(i);
        invalidateSelf();
    }

    @Override // android.graphics.drawable.Drawable
    public final void setColorFilter(ColorFilter colorFilter) {
        this.s.setColorFilter(colorFilter);
        invalidateSelf();
    }
}

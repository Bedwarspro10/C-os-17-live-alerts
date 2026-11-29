package com.oplus.systemui.plugins.shared.template.component.media.view;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.ViewParent;
import com.coui.appcompat.vibrateutil.VibrateUtils;
import java.lang.reflect.Field;
import kotlin.NoWhenBranchMatchedException;
import kotlin.Result;
import kotlin.Unit;
import kotlin.jvm.internal.Intrinsics;

/* JADX INFO: loaded from: classes.dex */
public final class DirectionAwareSeekBar extends com.coui.appcompat.seekbar.a {
    public final int A0;
    public float B0;
    public float C0;
    public Boolean D0;
    public MotionEvent E0;

    /* JADX WARN: 'super' call moved to the top of the method (can break code semantics) */
    public DirectionAwareSeekBar(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        Intrinsics.checkNotNullParameter(context, "context");
        this.A0 = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    public static void X(Context context) {
        Object objA;
        try {
            int i = VibrateUtils.STRENGTH_MIN_STEP;
            Field declaredField = VibrateUtils.class.getDeclaredField("sContext");
            declaredField.setAccessible(true);
            declaredField.set(null, context);
            objA = Unit.a;
        } catch (Throwable th) {
            objA = kotlin.b.a(th);
        }
        Throwable thA = Result.a(objA);
        if (thA != null) {
            com.oplus.systemui.plugins.common.util.o.h("Template", "DirectionAwareSeekBar", "Failed to fix context", thA);
        }
    }

    public final void Y() {
        MotionEvent motionEvent = this.E0;
        if (motionEvent != null) {
            motionEvent.recycle();
        }
        this.E0 = null;
    }

    public final void Z() {
        this.B0 = 0.0f;
        this.C0 = 0.0f;
        this.D0 = null;
        ViewParent parent = getParent();
        if (parent != null) {
            parent.requestDisallowInterceptTouchEvent(false);
        }
    }

    @Override // com.coui.appcompat.seekbar.core.a, com.coui.appcompat.seekbar.core.b, android.widget.ProgressBar, android.view.View
    public final void onAttachedToWindow() {
        X(getContext());
        super.onAttachedToWindow();
    }

    @Override // com.coui.appcompat.seekbar.a, com.coui.appcompat.seekbar.core.a, com.coui.appcompat.seekbar.core.b, android.widget.ProgressBar, android.view.View
    public final void onDetachedFromWindow() {
        X(null);
        super.onDetachedFromWindow();
        Y();
    }

    @Override // com.coui.appcompat.seekbar.a, com.coui.appcompat.seekbar.core.a, com.coui.appcompat.seekbar.core.b, android.widget.AbsSeekBar, android.view.View
    public final boolean onTouchEvent(MotionEvent event) {
        Intrinsics.checkNotNullParameter(event, "event");
        boolean zOnTouchEvent = false;
        if (isEnabled()) {
            int action = event.getAction();
            if (action == 0) {
                this.B0 = event.getX();
                this.C0 = event.getY();
                this.D0 = null;
                this.E0 = MotionEvent.obtain(event);
                return true;
            }
            if (action == 1) {
                Boolean bool = this.D0;
                if (Intrinsics.areEqual(bool, Boolean.TRUE)) {
                    boolean zOnTouchEvent2 = super.onTouchEvent(event);
                    Y();
                    Z();
                    return zOnTouchEvent2;
                }
                if (Intrinsics.areEqual(bool, Boolean.FALSE)) {
                    Y();
                    Z();
                    return false;
                }
                if (bool != null) {
                    throw new NoWhenBranchMatchedException();
                }
                MotionEvent motionEvent = this.E0;
                if (motionEvent != null) {
                    super.onTouchEvent(motionEvent);
                    zOnTouchEvent = super.onTouchEvent(event);
                }
                Y();
                Z();
                return zOnTouchEvent;
            }
            if (action != 2) {
                if (action != 3) {
                    return super.onTouchEvent(event);
                }
                Y();
                Z();
                return false;
            }
            Boolean bool2 = this.D0;
            if (bool2 == null) {
                float fAbs = Math.abs(event.getX() - this.B0);
                float fAbs2 = Math.abs(event.getY() - this.C0);
                if (Math.max(fAbs, fAbs2) <= this.A0) {
                    return true;
                }
                Boolean boolValueOf = Boolean.valueOf(fAbs > fAbs2);
                this.D0 = boolValueOf;
                if (!Intrinsics.areEqual(boolValueOf, Boolean.TRUE)) {
                    ViewParent parent = getParent();
                    if (parent != null) {
                        parent.requestDisallowInterceptTouchEvent(false);
                    }
                    Y();
                    return false;
                }
                MotionEvent motionEvent2 = this.E0;
                if (motionEvent2 != null) {
                    super.onTouchEvent(motionEvent2);
                    ViewParent parent2 = getParent();
                    if (parent2 != null) {
                        parent2.requestDisallowInterceptTouchEvent(true);
                    }
                }
                return super.onTouchEvent(event);
            }
            if (bool2.booleanValue()) {
                return super.onTouchEvent(event);
            }
        }
        return false;
    }
}

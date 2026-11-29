package com.oplus.systemui.plugins.shared.template.section.media;

import android.animation.AnimatorSet;
import android.animation.LayoutTransition;
import android.animation.ValueAnimator;
import android.content.ContentResolver;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.MotionEvent;
import android.view.TouchDelegate;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import androidx.appcompat.widget.AppCompatTextView;
import com.oplus.systemui.plugins.R;
import com.oplus.systemui.plugins.r8.A6;
import com.oplus.systemui.plugins.r8.AbstractC0517rj;
import com.oplus.systemui.plugins.r8.C0057b4;
import com.oplus.systemui.plugins.r8.C0086c5;
import com.oplus.systemui.plugins.r8.C0294jj;
import com.oplus.systemui.plugins.r8.C0445p2;
import com.oplus.systemui.plugins.r8.H6;
import com.oplus.systemui.plugins.r8.InterfaceC0206ge;
import com.oplus.systemui.plugins.r8.L6;
import com.oplus.systemui.plugins.r8.Lg;
import com.oplus.systemui.plugins.r8.Lm;
import com.oplus.systemui.plugins.r8.Nf;
import com.oplus.systemui.plugins.r8.R8;
import com.oplus.systemui.plugins.r8.Y4;
import com.oplus.systemui.plugins.shared.data.media.model.C0844a;
import com.oplus.systemui.plugins.shared.data.model.LACardSectionStyle;
import com.oplus.systemui.plugins.shared.template.component.media.view.DirectionAwareSeekBar;
import com.oplus.systemui.plugins.shared.template.component.media.view.LiveAlertTextView;
import com.oplus.systemui.plugins.shared.template.component.media.view.MediaBackGroundView;
import com.oplus.systemui.plugins.shared.template.component.media.view.OplusLottieAnimationView;
import com.oplus.systemui.plugins.shared.template.component.media.view.RotatableImageView;
import com.oplus.systemui.plugins.shared.template.component.model.PositionEnum;
import com.oplus.systemui.plugins.shared.template.component.view.CustomLottieView;
import com.oplus.utrace.db.UTraceSQLiteHelperKt;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import kotlin.Pair;
import kotlin.Result;
import kotlin.Triple;
import kotlin.Unit;
import kotlin.collections.EmptyList;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;
import pantanal.internal.datachannel.CardAction;

/* JADX INFO: loaded from: classes.dex */
public final class s1 extends com.oplus.systemui.plugins.shared.template.section.entity.x {
    public static final InterfaceC0206ge B0 = kotlin.a.b(new com.oplus.systemui.plugins.seedling.notification.rule.c(23));
    public static final InterfaceC0206ge C0 = kotlin.a.b(new com.oplus.systemui.plugins.seedling.notification.rule.c(24));
    public final com.oplus.systemui.plugins.shared.template.component.media.view.r A;
    public final f1 A0;
    public final com.oplus.systemui.plugins.shared.template.component.media.view.r B;
    public final CustomLottieView C;
    public final AppCompatTextView D;
    public final AppCompatTextView E;
    public final ViewGroup F;
    public final DirectionAwareSeekBar G;
    public long H;
    public boolean I;
    public boolean J;
    public boolean K;
    public p1 L;
    public int M;
    public o1 N;
    public final ViewGroup O;
    public final ArrayList P;
    public final ArrayList Q;
    public final OplusLottieAnimationView R;
    public final RelativeLayout S;
    public final FrameLayout T;
    public final int U;
    public final int V;
    public j1 W;
    public final LinkedHashSet X;
    public final ArrayList Y;
    public com.heytap.log.util.e Z;
    public T0 a0;
    public com.oplus.systemui.plugins.shared.template.animator.page.d b0;
    public final LinkedHashMap c0;
    public boolean d0;
    public final Handler e0;
    public String f0;
    public int g0;
    public final f1 h0;
    public Boolean i0;
    public Bitmap j0;
    public final K0 k;
    public com.oplus.systemui.plugins.shared.template.common.c k0;
    public final ViewGroup l;
    public String l0;
    public final com.oplus.systemui.plugins.shared.template.page.entity.t m;
    public int m0;
    public final LACardSectionStyle n;
    public View n0;
    public final Map o;
    public final InterfaceC0206ge o0;
    public com.oplus.systemui.plugins.shared.template.common.a p;
    public final Context p0;
    public final MediaBackGroundView q;
    public final com.oplus.systemui.plugins.seedling.capsule.a q0;
    public final RotatableImageView r;
    public boolean r0;
    public final ViewGroup s;
    public final float[] s0;
    public final ViewGroup t;
    public final InterfaceC0206ge t0;
    public final OplusLottieAnimationView u;
    public long u0;
    public final OplusLottieAnimationView v;
    public boolean v0;
    public final OplusLottieAnimationView w;
    public boolean w0;
    public final OplusLottieAnimationView x;
    public final l1 x0;
    public final OplusLottieAnimationView y;
    public final m1 y0;
    public final OplusLottieAnimationView z;
    public final n1 z0;

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r1v2, types: [com.oplus.systemui.plugins.shared.template.section.media.l1] */
    public s1(Context context, K0 vm, ViewGroup containerView, com.oplus.systemui.plugins.shared.template.page.entity.t tVar) {
        int i = 4;
        int i2 = 2;
        Intrinsics.checkNotNullParameter(context, "context");
        Intrinsics.checkNotNullParameter(vm, "vm");
        Intrinsics.checkNotNullParameter(containerView, "containerView");
        this.k = vm;
        this.l = containerView;
        this.m = tVar;
        this.n = LACardSectionStyle.m;
        this.o = kotlin.collections.a.E();
        MediaBackGroundView mediaBackGroundView = (MediaBackGroundView) containerView.findViewById(R.id.bg_1);
        boolean z = ((com.oplus.systemui.plugins.shared.data.model.g) vm.b.getValue()).n;
        mediaBackGroundView.getClass();
        if (z) {
            Context context2 = mediaBackGroundView.getContext();
            Intrinsics.checkNotNullExpressionValue(context2, "getContext(...)");
            com.oplus.systemui.plugins.shared.template.component.light.f fVar = new com.oplus.systemui.plugins.shared.template.component.light.f(context2, "MediaBackGroundView");
            mediaBackGroundView.F = fVar;
            mediaBackGroundView.setBackground(fVar);
        }
        mediaBackGroundView.setShape(CustomLottieView.Shape.d);
        mediaBackGroundView.setStrokeColor(mediaBackGroundView.getContext().getResources().getColor(R.color.media_style_item_stroke_color));
        mediaBackGroundView.setStrokeWidth(mediaBackGroundView.getContext().getResources().getDimension(R.dimen.media_card_stroke_width));
        mediaBackGroundView.setStrokeAlpha(0.0f);
        C0294jj c0294jj = vm.U;
        mediaBackGroundView.setName("MP_".concat(((Boolean) ((kotlinx.coroutines.flow.p) c0294jj.b).getValue()).booleanValue() ? "Notification" : "StatusBar"));
        mediaBackGroundView.setDiffusionCallback(new k1(this));
        this.q = mediaBackGroundView;
        View viewFindViewById = containerView.findViewById(R.id.img_album_art);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById, "findViewById(...)");
        this.r = (RotatableImageView) viewFindViewById;
        View viewFindViewById2 = containerView.findViewById(R.id.title_text_container);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById2, "findViewById(...)");
        this.s = (ViewGroup) viewFindViewById2;
        View viewFindViewById3 = containerView.findViewById(R.id.content_text_container);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById3, "findViewById(...)");
        this.t = (ViewGroup) viewFindViewById3;
        View viewFindViewById4 = containerView.findViewById(R.id.img_top_right_icon);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById4, "findViewById(...)");
        this.u = (OplusLottieAnimationView) viewFindViewById4;
        View viewFindViewById5 = containerView.findViewById(R.id.btn_left);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById5, "findViewById(...)");
        this.v = (OplusLottieAnimationView) viewFindViewById5;
        View viewFindViewById6 = containerView.findViewById(R.id.btn_right);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById6, "findViewById(...)");
        this.w = (OplusLottieAnimationView) viewFindViewById6;
        View viewFindViewById7 = containerView.findViewById(R.id.btn_prev);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById7, "findViewById(...)");
        this.x = (OplusLottieAnimationView) viewFindViewById7;
        View viewFindViewById8 = containerView.findViewById(R.id.btn_next);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById8, "findViewById(...)");
        this.y = (OplusLottieAnimationView) viewFindViewById8;
        View viewFindViewById9 = containerView.findViewById(R.id.btn_play_pause);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById9, "findViewById(...)");
        this.z = (OplusLottieAnimationView) viewFindViewById9;
        String strConcat = "title".concat(((Boolean) ((kotlinx.coroutines.flow.p) c0294jj.b).getValue()).booleanValue() ? "_Ntf" : "_Bar");
        View viewFindViewById10 = containerView.findViewById(R.id.title_text_a);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById10, "findViewById(...)");
        int i3 = 0;
        View viewFindViewById11 = containerView.findViewById(R.id.title_text_b);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById11, "findViewById(...)");
        this.A = new com.oplus.systemui.plugins.shared.template.component.media.view.r(strConcat, (LiveAlertTextView) viewFindViewById10, (LiveAlertTextView) viewFindViewById11);
        String strConcat2 = "content".concat(((Boolean) ((kotlinx.coroutines.flow.p) c0294jj.b).getValue()).booleanValue() ? "_Ntf" : "_Bar");
        View viewFindViewById12 = containerView.findViewById(R.id.content_text_a);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById12, "findViewById(...)");
        View viewFindViewById13 = containerView.findViewById(R.id.content_text_b);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById13, "findViewById(...)");
        this.B = new com.oplus.systemui.plugins.shared.template.component.media.view.r(strConcat2, (LiveAlertTextView) viewFindViewById12, (LiveAlertTextView) viewFindViewById13);
        View viewFindViewById14 = containerView.findViewById(R.id.img_content_label);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById14, "findViewById(...)");
        this.C = (CustomLottieView) viewFindViewById14;
        View viewFindViewById15 = containerView.findViewById(R.id.tv_time);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById15, "findViewById(...)");
        this.D = (AppCompatTextView) viewFindViewById15;
        View viewFindViewById16 = containerView.findViewById(R.id.tv_duration);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById16, "findViewById(...)");
        this.E = (AppCompatTextView) viewFindViewById16;
        View viewFindViewById17 = containerView.findViewById(R.id.seekbar_container);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById17, "findViewById(...)");
        this.F = (ViewGroup) viewFindViewById17;
        View viewFindViewById18 = containerView.findViewById(R.id.seekbar_progress);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById18, "findViewById(...)");
        this.G = (DirectionAwareSeekBar) viewFindViewById18;
        this.M = context.getResources().getConfiguration().orientation;
        View viewFindViewById19 = containerView.findViewById(R.id.layout_recommend);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById19, "findViewById(...)");
        this.O = (ViewGroup) viewFindViewById19;
        CustomLottieView[] elements = {containerView.findViewById(R.id.image_0), containerView.findViewById(R.id.image_1), containerView.findViewById(R.id.image_2), containerView.findViewById(R.id.image_3), containerView.findViewById(R.id.image_4), containerView.findViewById(R.id.image_5)};
        Intrinsics.checkNotNullParameter(elements, "elements");
        this.P = new ArrayList(new C0445p2(elements, true));
        Lm[] elements2 = {vm.G, vm.H, vm.I, vm.J, vm.K, vm.L};
        Intrinsics.checkNotNullParameter(elements2, "elements");
        this.Q = new ArrayList(new C0445p2(elements2, true));
        View viewFindViewById20 = containerView.findViewById(R.id.img_top_right_Immersive_icon);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById20, "findViewById(...)");
        this.R = (OplusLottieAnimationView) viewFindViewById20;
        View viewFindViewById21 = containerView.findViewById(R.id.layout_operate_core);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById21, "findViewById(...)");
        this.S = (RelativeLayout) viewFindViewById21;
        View viewFindViewById22 = containerView.findViewById(R.id.btn_play_pause_container);
        Intrinsics.checkNotNullExpressionValue(viewFindViewById22, "findViewById(...)");
        this.T = (FrameLayout) viewFindViewById22;
        this.U = context.getResources().getDimensionPixelSize(R.dimen.media_card_button_max_spacing);
        this.V = context.getResources().getDimensionPixelSize(R.dimen.media_card_button_hot_area_padding);
        this.X = new LinkedHashSet();
        this.Y = new ArrayList();
        this.c0 = new LinkedHashMap();
        this.e0 = new Handler(Looper.getMainLooper());
        this.f0 = "";
        this.g0 = -1;
        this.h0 = new f1(this, i2);
        this.m0 = -1;
        this.o0 = kotlin.a.b(new com.oplus.systemui.plugins.seedling.card.ui.view.a(context, 3));
        this.p0 = containerView.getContext();
        this.q0 = new com.oplus.systemui.plugins.seedling.capsule.a(i, this);
        this.s0 = new float[]{0.0f, 0.0f};
        this.t0 = kotlin.a.b(new com.oplus.systemui.plugins.seedling.card.ui.view.a(context, 4));
        this.v0 = true;
        com.oplus.systemui.plugins.common.util.m.e.s(context);
        this.w0 = com.oplus.systemui.plugins.common.util.m.g;
        this.x0 = new View.OnTouchListener() { // from class: com.oplus.systemui.plugins.shared.template.section.media.l1
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                int action = motionEvent.getAction();
                s1 s1Var = this.b;
                if (action == 0) {
                    s1Var.r0 = false;
                    float rawX = motionEvent.getRawX();
                    float[] fArr = s1Var.s0;
                    fArr[0] = rawX;
                    fArr[1] = motionEvent.getRawY();
                    Intrinsics.checkNotNull(view);
                    view.animate().scaleX(0.92f).scaleY(0.92f).setDuration(200L).setInterpolator((PathInterpolator) s1.B0.getValue()).start();
                    return true;
                }
                if (action == 1) {
                    Intrinsics.checkNotNull(view);
                    s1Var.getClass();
                    view.animate().scaleX(1.0f).scaleY(1.0f).setDuration(340L).setInterpolator((PathInterpolator) s1.C0.getValue()).start();
                    if (s1Var.r0) {
                        return false;
                    }
                    view.performClick();
                    return true;
                }
                if (action != 2) {
                    if (action == 3) {
                        Intrinsics.checkNotNull(view);
                        s1Var.getClass();
                        view.animate().scaleX(1.0f).scaleY(1.0f).setDuration(340L).setInterpolator((PathInterpolator) s1.C0.getValue()).start();
                        return true;
                    }
                } else if (!s1Var.r0) {
                    float[] fArr2 = s1Var.s0;
                    float fAbs = Math.abs(fArr2[0] - motionEvent.getRawX());
                    float fAbs2 = Math.abs(fArr2[1] - motionEvent.getRawY());
                    boolean z2 = Math.sqrt((double) ((fAbs2 * fAbs2) + (fAbs * fAbs))) > ((double) ((Number) s1Var.t0.getValue()).intValue());
                    s1Var.r0 = z2;
                    if (z2) {
                        Intrinsics.checkNotNull(view);
                        view.animate().scaleX(1.0f).scaleY(1.0f).setDuration(340L).setInterpolator((PathInterpolator) s1.C0.getValue()).start();
                    }
                }
                return true;
            }
        };
        this.y0 = new m1(this);
        this.z0 = new n1(this);
        this.A0 = new f1(this, i3);
    }

    public static void I(s1 s1Var, OplusLottieAnimationView oplusLottieAnimationView, com.oplus.systemui.plugins.shared.data.media.model.y yVar, boolean z, int i) {
        com.oplus.systemui.plugins.shared.data.media.model.A a;
        if ((i & 4) != 0) {
            z = false;
        }
        s1Var.getClass();
        Drawable drawable = null;
        com.oplus.systemui.plugins.shared.data.media.model.q qVar = yVar != null ? yVar.b : null;
        String str = qVar != null ? qVar.b : null;
        LinkedHashSet linkedHashSet = s1Var.X;
        LinkedHashMap linkedHashMap = s1Var.c0;
        if (str == null) {
            if (yVar != null && (a = yVar.a) != null) {
                drawable = a.a;
            }
            oplusLottieAnimationView.setImageDrawable(drawable);
            linkedHashMap.remove(oplusLottieAnimationView);
            linkedHashSet.remove(oplusLottieAnimationView);
            return;
        }
        oplusLottieAnimationView.getLottieView().setRepeatCount(qVar.d);
        Object obj = linkedHashMap.get(oplusLottieAnimationView);
        String str2 = qVar.a;
        if (!Intrinsics.areEqual(obj, str2)) {
            linkedHashMap.put(oplusLottieAnimationView, str2);
            oplusLottieAnimationView.setAnimationFromJson(qVar, z, true);
        }
        boolean z2 = qVar.c;
        if (z2 && !z) {
            oplusLottieAnimationView.playAnimation();
        }
        if (z2 && qVar.d == -1) {
            linkedHashSet.add(oplusLottieAnimationView);
        } else {
            linkedHashSet.remove(oplusLottieAnimationView);
        }
    }

    public static final void q(s1 s1Var) {
        if (!((Boolean) ((kotlinx.coroutines.flow.p) s1Var.k.Q.b).getValue()).booleanValue()) {
            T0 t0 = s1Var.a0;
            if (t0 == null || !t0.g) {
                return;
            }
            com.oplus.systemui.plugins.common.util.o.d("Template", "MediaPlayerImmersiveAdapter[section]", "exitImmersiveMode", null, 8);
            t0.g = false;
            t0.e.setVisibility(0);
            return;
        }
        T0 t1 = s1Var.a0;
        if (t1 == null || t1.g) {
            return;
        }
        com.oplus.systemui.plugins.common.util.o.d("Template", "MediaPlayerImmersiveAdapter[section]", "enterImmersiveMode", null, 8);
        t1.g = true;
        Bundle bundle = new Bundle();
        bundle.putBoolean(CardAction.LIFE_CIRCLE_VALUE_SHOW, false);
        com.oplus.systemui.plugins.shared.template.animator.page.d dVar = t1.d;
        if (dVar != null) {
            dVar.onStatusChanged("showMediaCardAlbumArt", bundle);
        }
    }

    public static final void r(s1 s1Var) {
        K0 k0 = s1Var.k;
        boolean zBooleanValue = ((Boolean) ((kotlinx.coroutines.flow.p) k0.R.b).getValue()).booleanValue();
        MediaBackGroundView mediaBackGroundView = s1Var.q;
        if (zBooleanValue) {
            int i = ((C0844a) ((kotlinx.coroutines.flow.p) k0.N.b).getValue()).a;
            com.oplus.systemui.plugins.shared.template.component.light.f fVar = mediaBackGroundView.F;
            if (fVar != null) {
                com.oplus.systemui.plugins.shared.template.component.model.F f = new com.oplus.systemui.plugins.shared.template.component.model.F(null, 2, i, Integer.valueOf(i), PositionEnum.BOTTOM, false, 0, null, null, 0.0f, 0.0f, 1953);
                com.oplus.systemui.plugins.shared.template.component.model.F f2 = new com.oplus.systemui.plugins.shared.template.component.model.F(null, 1, i, Integer.valueOf(i), null, false, 0, null, null, 0.0f, 0.0f, 1969);
                fVar.n(f);
                com.oplus.systemui.plugins.shared.template.component.light.k shadow = com.oplus.systemui.plugins.shared.template.component.light.k.r;
                Intrinsics.checkNotNullParameter(shadow, "shadow");
                com.oplus.systemui.plugins.shared.template.component.light.g gVar = fVar.e;
                shadow.a(gVar);
                fVar.h = new Pair(null, shadow);
                fVar.f();
                fVar.invalidateSelf();
                fVar.o(f2);
                com.oplus.systemui.plugins.shared.template.component.light.i outline = com.oplus.systemui.plugins.shared.template.component.light.i.u;
                Intrinsics.checkNotNullParameter(outline, "outline");
                outline.a(gVar);
                fVar.g = null;
                fVar.invalidateSelf();
            }
        } else {
            com.oplus.systemui.plugins.shared.template.component.light.f fVar2 = mediaBackGroundView.F;
            if (fVar2 != null) {
                fVar2.b(EmptyList.b);
            }
        }
        s1Var.L();
    }

    public final void A(com.oplus.systemui.plugins.shared.data.media.model.y yVar) {
        com.oplus.systemui.plugins.shared.data.media.model.A a;
        K0 k0 = this.k;
        if (((Boolean) ((kotlinx.coroutines.flow.p) k0.U.b).getValue()).booleanValue()) {
            int i = this.m0;
            Lm lm = k0.b;
            int i2 = ((com.oplus.systemui.plugins.shared.data.model.g) lm.getValue()).u;
            Object value = ((kotlinx.coroutines.flow.p) k0.h.b).getValue();
            StringBuilder sbN = com.heytap.log.a.n("notifyAlbumArtUpdate. position: ", i, i2, " media:", " pkg:");
            sbN.append(value);
            Bitmap bitmap = null;
            com.oplus.systemui.plugins.common.util.o.d("Template", "MediaPlayerSection", sbN.toString(), null, 8);
            int i3 = this.m0;
            if (i3 == -1 || i3 != ((com.oplus.systemui.plugins.shared.data.model.g) lm.getValue()).u) {
                return;
            }
            if (yVar != null && (a = yVar.a) != null) {
                bitmap = a.b;
            }
            if (bitmap != null) {
                Bundle bundle = new Bundle();
                bundle.putInt("from", 241);
                bundle.putParcelable("albumArtIcon", bitmap);
                com.oplus.systemui.plugins.shared.template.animator.page.d dVar = this.b0;
                if (dVar != null) {
                    dVar.onStatusChanged("onExtensionClick", bundle);
                }
            }
        }
    }

    /* JADX WARN: Code duplicated, block: B:34:0x00e9  */
    public final void B() {
        int i;
        K0 k0 = this.k;
        List list = (List) ((kotlinx.coroutines.flow.p) k0.F.b).getValue();
        if (list == null) {
            return;
        }
        Context context = this.p0;
        Resources resources = context.getResources();
        DisplayMetrics displayMetrics = resources.getDisplayMetrics();
        boolean z = resources.getConfiguration().orientation == 2;
        Intrinsics.checkNotNullExpressionValue(context, "context");
        float f = displayMetrics.widthPixels;
        Intrinsics.checkNotNullParameter(context, "context");
        int i2 = (int) ((f / context.getResources().getDisplayMetrics().density) + 0.5f);
        Intrinsics.checkNotNullExpressionValue(context, "context");
        float f2 = displayMetrics.heightPixels;
        Intrinsics.checkNotNullParameter(context, "context");
        int i3 = (int) ((f2 / context.getResources().getDisplayMetrics().density) + 0.5f);
        com.oplus.systemui.plugins.common.util.o.d("Template", "MediaPlayerSection", "isLandscape:" + z + ", screenWidthDp:" + i2 + ", screenHeightDp:" + i3, null, 8);
        int i4 = (Math.min(i2, i3) >= 600 || z) ? 6 : 4;
        int iMin = Math.min(list.size(), i4);
        com.oplus.systemui.plugins.common.util.o.d("Template", "MediaPlayerSection", AbstractC0517rj.g(list.size(), i4, "picListSize=", " columnCount="), null, 8);
        List list2 = (List) ((kotlinx.coroutines.flow.p) k0.F.b).getValue();
        if (list2 == null) {
            list2 = EmptyList.b;
        }
        ArrayList arrayList = this.P;
        int size = arrayList.size();
        int i5 = 0;
        int i6 = 0;
        while (i6 < size) {
            Object obj = arrayList.get(i6);
            i6++;
            int i7 = i5 + 1;
            if (i5 < 0) {
                H6.V();
                throw null;
            }
            CustomLottieView customLottieView = (CustomLottieView) obj;
            if (i5 >= iMin) {
                i = 8;
            } else {
                com.oplus.systemui.plugins.shared.data.media.model.o oVar = (com.oplus.systemui.plugins.shared.data.media.model.o) L6.d0(list2, i5);
                if ((oVar != null ? oVar.c : null) == null) {
                    i = 8;
                } else {
                    com.oplus.systemui.plugins.shared.data.media.model.A a = oVar.b.a;
                    if ((a != null ? a.a : null) != null) {
                        i = 0;
                    } else {
                        i = 8;
                    }
                }
            }
            customLottieView.setVisibility(i);
            i5 = i7;
        }
    }

    public final void C(boolean z) {
        for (OplusLottieAnimationView oplusLottieAnimationView : this.X) {
            if (z) {
                oplusLottieAnimationView.pauseAnimation();
            } else {
                oplusLottieAnimationView.playAnimation();
            }
        }
    }

    public final boolean D() {
        return ((kotlinx.coroutines.flow.p) this.k.X.b).getValue() instanceof com.oplus.systemui.plugins.shared.template.section.model.media.i;
    }

    public final void E(com.oplus.systemui.plugins.shared.data.media.model.o oVar, Bundle bundle) {
        Object objA;
        Bundle bundle2;
        try {
            String str = oVar.c;
            Bundle bundle3 = oVar.d;
            String str2 = oVar.a;
            if (str != null) {
                ContentResolver contentResolver = this.p0.getContentResolver();
                if (bundle3 == null && bundle == null) {
                    bundle2 = null;
                } else if (bundle3 == null) {
                    bundle2 = bundle;
                } else {
                    if (bundle != null) {
                        bundle3.putAll(bundle);
                    }
                    bundle2 = bundle3;
                }
                contentResolver.call(str, "buttonClick", str2, bundle2);
            }
            com.oplus.systemui.plugins.common.util.o.t("Template", "MediaPlayerSection", "triggerAction " + str2 + " with " + bundle3 + ", extra: " + bundle);
            objA = Unit.a;
        } catch (Throwable th) {
            objA = kotlin.b.a(th);
        }
        Throwable thA = Result.a(objA);
        if (thA != null) {
            com.oplus.systemui.plugins.common.util.o.h("Template", "MediaPlayerSection", com.heytap.log.a.C("triggerAction ", oVar.a, " failure"), thA);
        }
    }

    public final void F(com.oplus.systemui.plugins.shared.data.media.model.y yVar) {
        com.oplus.systemui.plugins.shared.data.media.model.A a;
        com.oplus.systemui.plugins.shared.data.media.model.h hVar;
        final int i = 0;
        final int i2 = 1;
        Bitmap bitmap = (yVar == null || (a = yVar.a) == null || (hVar = a.d) == null) ? null : hVar.a;
        if (com.heytap.log.strategy.f.k(this.j0, bitmap)) {
            return;
        }
        this.j0 = bitmap;
        A(yVar);
        final RotatableImageView rotatableImageView = this.r;
        if (bitmap == null) {
            com.oplus.systemui.plugins.common.util.o.d("Template", "MediaPlayerSection", "updateAlbumArtIcon iconBitmap is null", null, 8);
            rotatableImageView.f();
            rotatableImageView.l = null;
            rotatableImageView.s = true;
            return;
        }
        boolean z = this.v0;
        rotatableImageView.m = z;
        com.oplus.systemui.plugins.common.util.o.d("Template", "RotatableImageView", "onReceiveCanStartAnimation canStartAnimation:" + z + ", needShake:" + rotatableImageView.n, null, 8);
        if (z && Intrinsics.areEqual(rotatableImageView.n, Boolean.TRUE)) {
            com.oplus.systemui.plugins.common.util.o.d("Template", "RotatableImageView", "doShakeAnimation", null, 8);
            rotatableImageView.f();
            if (rotatableImageView.n == null) {
                com.oplus.systemui.plugins.common.util.o.d("Template", "RotatableImageView", "Not set shake animation", null, 8);
            } else {
                rotatableImageView.n = Boolean.FALSE;
                ValueAnimator duration = ValueAnimator.ofFloat(0.0f, 0.0f).setDuration(700L);
                duration.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: com.oplus.systemui.plugins.shared.template.component.media.view.v
                    @Override // android.animation.ValueAnimator.AnimatorUpdateListener
                    public final void onAnimationUpdate(ValueAnimator it) {
                        RotatableImageView rotatableImageView2 = rotatableImageView;
                        switch (i) {
                            case 0:
                                int i3 = RotatableImageView.v;
                                Intrinsics.checkNotNullParameter(it, "it");
                                Object animatedValue = it.getAnimatedValue();
                                Intrinsics.checkNotNull(animatedValue, "null cannot be cast to non-null type kotlin.Float");
                                rotatableImageView2.e(((Float) animatedValue).floatValue());
                                break;
                            default:
                                int i4 = RotatableImageView.v;
                                Intrinsics.checkNotNullParameter(it, "it");
                                Object animatedValue2 = it.getAnimatedValue();
                                Intrinsics.checkNotNull(animatedValue2, "null cannot be cast to non-null type kotlin.Float");
                                rotatableImageView2.e(((Float) animatedValue2).floatValue());
                                break;
                        }
                    }
                });
                ValueAnimator duration2 = ValueAnimator.ofFloat(0.0f, rotatableImageView.j).setDuration(700L);
                duration2.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: com.oplus.systemui.plugins.shared.template.component.media.view.v
                    @Override // android.animation.ValueAnimator.AnimatorUpdateListener
                    public final void onAnimationUpdate(ValueAnimator it) {
                        RotatableImageView rotatableImageView2 = rotatableImageView;
                        switch (i2) {
                            case 0:
                                int i3 = RotatableImageView.v;
                                Intrinsics.checkNotNullParameter(it, "it");
                                Object animatedValue = it.getAnimatedValue();
                                Intrinsics.checkNotNull(animatedValue, "null cannot be cast to non-null type kotlin.Float");
                                rotatableImageView2.e(((Float) animatedValue).floatValue());
                                break;
                            default:
                                int i4 = RotatableImageView.v;
                                Intrinsics.checkNotNullParameter(it, "it");
                                Object animatedValue2 = it.getAnimatedValue();
                                Intrinsics.checkNotNull(animatedValue2, "null cannot be cast to non-null type kotlin.Float");
                                rotatableImageView2.e(((Float) animatedValue2).floatValue());
                                break;
                        }
                    }
                });
                AnimatorSet animatorSet = new AnimatorSet();
                rotatableImageView.k = animatorSet;
                animatorSet.addListener(new com.oplus.systemui.plugins.seedling.capsule.data.model.b(4, rotatableImageView));
                AnimatorSet animatorSet2 = rotatableImageView.k;
                if (animatorSet2 != null) {
                    animatorSet2.playSequentially(duration, duration2);
                }
                AnimatorSet animatorSet3 = rotatableImageView.k;
                if (animatorSet3 != null) {
                    animatorSet3.start();
                }
            }
        }
        rotatableImageView.setEffectBitmap(bitmap);
        rotatableImageView.g();
        K0 k0 = this.k;
        if (((Boolean) ((kotlinx.coroutines.flow.p) k0.T.b).getValue()).booleanValue()) {
            String str = ((kotlinx.coroutines.flow.p) k0.p.b).getValue() + "/" + ((kotlinx.coroutines.flow.p) k0.q.b).getValue();
            if (Intrinsics.areEqual(str, this.f0)) {
                return;
            }
            this.f0 = str;
            if (rotatableImageView.getAlpha() == 0.0f || ((Boolean) k0.c.g().getValue()).booleanValue()) {
                return;
            }
            ViewGroup viewGroup = this.l;
            Pair pair = new Pair(Float.valueOf(((rotatableImageView.getWidth() / 2.0f) + rotatableImageView.getX()) - (viewGroup.getWidth() / 2.0f)), Float.valueOf(((rotatableImageView.getHeight() / 2.0f) + rotatableImageView.getY()) - (viewGroup.getHeight() / 2.0f)));
            float fFloatValue = ((Number) pair.a()).floatValue();
            float fFloatValue2 = ((Number) pair.b()).floatValue();
            com.oplus.systemui.plugins.shared.template.component.light.f fVar = this.q.F;
            if (fVar != null) {
                com.oplus.systemui.plugins.shared.template.component.model.F f = new com.oplus.systemui.plugins.shared.template.component.model.F(null, 3, -1, null, PositionEnum.SPECIFIED, true, 1, null, null, fFloatValue, fFloatValue2, 393);
                fVar.p(null);
                fVar.p(f);
                com.oplus.systemui.plugins.shared.template.component.light.b circle = com.oplus.systemui.plugins.shared.template.component.light.b.e;
                Intrinsics.checkNotNullParameter(circle, "circle");
                circle.a(fVar.e);
                fVar.i = null;
                fVar.invalidateSelf();
            }
        }
    }

    public final void G(com.oplus.systemui.plugins.shared.data.media.model.y yVar) {
        com.oplus.systemui.plugins.shared.data.media.model.A a;
        this.C.setVisibility((((yVar == null || (a = yVar.a) == null) ? null : a.a) == null || ((Boolean) ((kotlinx.coroutines.flow.p) this.k.Q.b).getValue()).booleanValue()) ? 8 : 0);
    }

    /* JADX WARN: Code duplicated, block: B:20:0x0041  */
    public final void H(OplusLottieAnimationView oplusLottieAnimationView, com.oplus.systemui.plugins.shared.data.media.model.o oVar, boolean z) {
        int i;
        com.oplus.systemui.plugins.shared.data.media.model.A a;
        com.oplus.systemui.plugins.shared.data.media.model.q qVar;
        com.oplus.systemui.plugins.common.util.o.d("Template", "MediaPlayerSection", "updateLottieView: oplusLottieView=" + oplusLottieAnimationView + ", play=" + z, null, 8);
        com.oplus.systemui.plugins.shared.data.media.model.y yVar = oVar != null ? oVar.b : null;
        if (((yVar == null || (qVar = yVar.b) == null) ? null : qVar.b) != null) {
            i = 0;
        } else {
            if (((yVar == null || (a = yVar.a) == null) ? null : a.a) != null) {
                i = 0;
            } else {
                i = 8;
            }
        }
        oplusLottieAnimationView.setVisibility(i);
        I(this, oplusLottieAnimationView, oVar != null ? oVar.b : null, z, 8);
        oplusLottieAnimationView.setContentDescription(oVar != null ? oVar.g : null);
    }

    public final void J(boolean z) {
        Long l;
        Handler handler = this.e0;
        f1 f1Var = this.h0;
        handler.removeCallbacks(f1Var);
        if (this.d0) {
            K0 k0 = this.k;
            if ((!((Boolean) ((kotlinx.coroutines.flow.p) k0.Q.b).getValue()).booleanValue() || ((Boolean) ((kotlinx.coroutines.flow.p) k0.U.b).getValue()).booleanValue()) && (l = (Long) ((kotlinx.coroutines.flow.p) k0.t.b).getValue()) != null) {
                long jLongValue = l.longValue();
                ArrayList arrayList = new ArrayList();
                List list = (List) ((kotlinx.coroutines.flow.p) k0.o.b).getValue();
                if (list != null) {
                    arrayList.addAll(list);
                }
                if (arrayList.isEmpty()) {
                    return;
                }
                int iO = com.heytap.log.strategy.f.o(arrayList, jLongValue, -1);
                com.oplus.systemui.plugins.shared.template.component.media.view.r rVar = this.A;
                if (iO == -1) {
                    rVar.c(((kotlinx.coroutines.flow.p) k0.p.b).getValue() + " - " + ((kotlinx.coroutines.flow.p) k0.q.b).getValue(), z);
                    return;
                }
                com.oplus.systemui.plugins.shared.data.media.model.r rVar2 = (com.oplus.systemui.plugins.shared.data.media.model.r) L6.d0(arrayList, iO);
                if (rVar2 != null) {
                    rVar.c(rVar2.b, z);
                }
                Pair pairC = com.heytap.log.strategy.f.C(jLongValue, arrayList);
                long jLongValue2 = ((Number) pairC.c()).longValue() - jLongValue;
                if (1 > jLongValue2 || jLongValue2 >= 1000 || !Intrinsics.areEqual(((kotlinx.coroutines.flow.p) k0.w.b).getValue(), Boolean.TRUE)) {
                    return;
                }
                this.g0 = ((Number) pairC.d()).intValue();
                handler.postDelayed(f1Var, jLongValue2);
            }
        }
    }

    /* JADX WARN: Code duplicated, block: B:12:0x0014  */
    public final void K(com.oplus.systemui.plugins.shared.data.media.model.o oVar, boolean z) {
        com.oplus.systemui.plugins.shared.data.media.model.o oVar2;
        String str;
        if (oVar != null) {
            String str2 = oVar.a;
            String str3 = null;
            if (str2 == null) {
                oVar2 = oVar.i;
                if (oVar2 != null && (str = oVar2.a) != null && !StringsKt.isBlank(str)) {
                    str3 = str;
                }
            } else {
                if (StringsKt.isBlank(str2)) {
                    str2 = null;
                }
                if (str2 == null) {
                    oVar2 = oVar.i;
                    if (oVar2 != null) {
                        str3 = str;
                    }
                } else {
                    str3 = str2;
                }
            }
            if (str3 != null) {
                if (!Intrinsics.areEqual(this.l0, str3)) {
                    w();
                    this.l0 = str3;
                }
                com.oplus.systemui.plugins.shared.template.page.entity.t tVar = this.m;
                if (tVar != null) {
                    tVar.p(kotlin.collections.a.I(new Pair(str3, Boolean.valueOf(z))));
                    return;
                }
                return;
            }
        }
        w();
    }

    public final void L() {
        K0 k0 = this.k;
        if (!((Boolean) ((kotlinx.coroutines.flow.p) k0.R.b).getValue()).booleanValue() || ((Boolean) k0.c.g().getValue()).booleanValue()) {
            com.heytap.log.util.e eVar = this.Z;
            if (eVar != null) {
                eVar.b(false, true);
                return;
            }
            return;
        }
        com.heytap.log.util.e eVar2 = this.Z;
        if (eVar2 == null) {
            eVar2 = new com.heytap.log.util.e(this.z);
            this.Z = eVar2;
        }
        eVar2.b(true, true);
    }

    public final void M() {
        K0 k0 = this.k;
        boolean zBooleanValue = ((Boolean) ((kotlinx.coroutines.flow.p) k0.T.b).getValue()).booleanValue();
        C0294jj c0294jj = k0.N;
        DirectionAwareSeekBar directionAwareSeekBar = this.G;
        if (zBooleanValue) {
            directionAwareSeekBar.setConicLightColor(((C0844a) ((kotlinx.coroutines.flow.p) c0294jj.b).getValue()).a);
            return;
        }
        ColorStateList colorStateListValueOf = ColorStateList.valueOf(((C0844a) ((kotlinx.coroutines.flow.p) c0294jj.b).getValue()).a);
        if (colorStateListValueOf == null) {
            directionAwareSeekBar.getClass();
            return;
        }
        directionAwareSeekBar.n0 = Integer.valueOf(com.coui.appcompat.seekbar.core.b.h(directionAwareSeekBar, colorStateListValueOf, directionAwareSeekBar.getContext().getColor(R.color.coui_seekbar_progress_selector)));
        directionAwareSeekBar.l0 = false;
        directionAwareSeekBar.N();
        directionAwareSeekBar.c0 = false;
        directionAwareSeekBar.W();
        directionAwareSeekBar.invalidate();
    }

    public final void N(DirectionAwareSeekBar directionAwareSeekBar, int i, boolean z) {
        if (this.I) {
            com.oplus.systemui.plugins.common.util.o.d("Template", "MediaPlayerSection", "seekBar is touching. Don't update progress", null, 8);
            return;
        }
        if (SystemClock.elapsedRealtime() - this.H < 1000) {
            com.oplus.systemui.plugins.common.util.o.d("Template", "MediaPlayerSection", "updateSeekBarProgress ignore", null, 8);
            return;
        }
        if (!directionAwareSeekBar.isShown()) {
            if (z) {
                directionAwareSeekBar.s(i, false, false);
            }
        } else {
            if (!((Boolean) this.k.c.g().getValue()).booleanValue() || z) {
                if (this.J) {
                    directionAwareSeekBar.s(i, false, false);
                    return;
                } else {
                    directionAwareSeekBar.s(i, this.v0, false);
                    return;
                }
            }
            long jElapsedRealtime = SystemClock.elapsedRealtime();
            if (jElapsedRealtime - this.u0 > 5000) {
                this.u0 = jElapsedRealtime;
                directionAwareSeekBar.s(i, false, false);
            }
        }
    }

    public final void O(boolean z) {
        Collection collection;
        K0 k0 = this.k;
        boolean zBooleanValue = ((Boolean) ((kotlinx.coroutines.flow.p) k0.Q.b).getValue()).booleanValue();
        C0294jj c0294jj = k0.q;
        C0294jj c0294jj2 = k0.p;
        com.oplus.systemui.plugins.shared.template.component.media.view.r rVar = this.B;
        if (zBooleanValue || (collection = (Collection) ((kotlinx.coroutines.flow.p) k0.o.b).getValue()) == null || collection.isEmpty()) {
            this.d0 = false;
            this.A.c((String) ((kotlinx.coroutines.flow.p) c0294jj2.b).getValue(), z);
            rVar.c((String) ((kotlinx.coroutines.flow.p) c0294jj.b).getValue(), z);
            return;
        }
        this.d0 = true;
        J(z);
        rVar.c(((kotlinx.coroutines.flow.p) c0294jj2.b).getValue() + " - " + ((kotlinx.coroutines.flow.p) c0294jj.b).getValue(), z);
    }

    public final void P(TextView textView, Long l) {
        String strQ;
        K0 k0 = this.k;
        if (!((Boolean) ((kotlinx.coroutines.flow.p) k0.u.b).getValue()).booleanValue() || ((Boolean) k0.c.g().getValue()).booleanValue()) {
            AppCompatTextView appCompatTextView = this.D;
            if (!Intrinsics.areEqual(appCompatTextView.getText(), "--:--")) {
                appCompatTextView.setText("--:--");
            }
            AppCompatTextView appCompatTextView2 = this.E;
            if (Intrinsics.areEqual(appCompatTextView2.getText(), "--:--")) {
                return;
            }
            appCompatTextView2.setText("--:--");
            return;
        }
        Context context = this.p0;
        if (l == null) {
            Intrinsics.checkNotNullExpressionValue(context, "context");
            strQ = com.heytap.log.core.bean.b.Q(context, 0L);
        } else {
            Intrinsics.checkNotNullExpressionValue(context, "context");
            strQ = com.heytap.log.core.bean.b.Q(context, l.longValue());
        }
        if (Intrinsics.areEqual(textView.getText(), strQ)) {
            return;
        }
        textView.setText(strQ);
    }

    public final void Q(boolean z) {
        this.k.d.g(Boolean.valueOf(z));
    }

    @Override // com.oplus.systemui.plugins.shared.template.section.entity.w
    public final Object a() {
        return this.n;
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r19v0, types: [com.oplus.systemui.plugins.shared.template.section.entity.x, com.oplus.systemui.plugins.shared.template.section.media.s1, java.lang.Object] */
    /* JADX WARN: Type inference failed for: r8v46, types: [int] */
    /* JADX WARN: Type inference failed for: r8v57 */
    /* JADX WARN: Type inference failed for: r8v65 */
    /* JADX WARN: Type inference fix 'apply assigned field type' failed
    java.lang.UnsupportedOperationException: ArgType.getObject(), call class: class jadx.core.dex.instructions.args.ArgType$PrimitiveArg
    	at jadx.core.dex.instructions.args.ArgType.getObject(ArgType.java:596)
    	at jadx.core.dex.attributes.nodes.ClassTypeVarsAttr.getTypeVarsMapFor(ClassTypeVarsAttr.java:35)
    	at jadx.core.dex.nodes.utils.TypeUtils.replaceClassGenerics(TypeUtils.java:177)
    	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.insertExplicitUseCast(FixTypesVisitor.java:397)
    	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.tryFieldTypeWithNewCasts(FixTypesVisitor.java:359)
    	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.applyFieldType(FixTypesVisitor.java:309)
    	at jadx.core.dex.visitors.typeinference.FixTypesVisitor.visit(FixTypesVisitor.java:94)
     */
    @Override // com.oplus.systemui.plugins.shared.template.section.entity.x, com.oplus.systemui.plugins.shared.template.section.entity.d, com.oplus.systemui.plugins.shared.template.section.entity.w
    public final com.oplus.systemui.plugins.shared.template.common.a b() {
        boolean z;
        com.oplus.systemui.plugins.shared.data.media.model.A a;
        int i = 0;
        int i2 = 1;
        super.b();
        K0 k0 = this.k;
        com.oplus.systemui.plugins.common.util.o.d("Template", "MediaPlayerSection", "initView isNotificationCard=" + ((kotlinx.coroutines.flow.p) k0.U.b).getValue() + " this=" + ((Object) this), null, 8);
        C0294jj c0294jj = k0.U;
        if (((Boolean) ((kotlinx.coroutines.flow.p) c0294jj.b).getValue()).booleanValue()) {
            com.oplus.systemui.plugins.common.util.o.d("Template", "MediaPlayerSection", "initView this=" + ((Object) this), null, 8);
            Context context = this.p0;
            Intrinsics.checkNotNullExpressionValue(context, "context");
            T0 t0 = new T0(context, this.l, this.k, this.b0, this.A, this.B);
            this.a0 = t0;
            View view = this.n0;
            if (t0.j != view) {
                t0.j = view;
                t0.i.l = view;
                com.oplus.systemui.plugins.shared.template.animator.media.card.b bVarA = t0.a();
                View view2 = t0.j;
                if (bVarA.p != view2) {
                    bVarA.p = view2;
                    if (view2 != null) {
                        bVarA.o = new com.oplus.systemui.plugins.shared.template.animator.immersive.a(view2, new com.oplus.systemui.plugins.seedling.card.ui.viewmodel.e(23));
                    }
                }
            }
            y(this.R, false);
            T0 t1 = this.a0;
            if (t1 != null) {
                OplusLottieAnimationView oplusLottieAnimationView = t1.f;
                if (!oplusLottieAnimationView.isLaidOut() || oplusLottieAnimationView.isLayoutRequested()) {
                    oplusLottieAnimationView.addOnLayoutChangeListener(new Q0(i, oplusLottieAnimationView, t1));
                } else {
                    Object parent = oplusLottieAnimationView.getParent();
                    View view3 = parent instanceof View ? (View) parent : null;
                    int dimension = (int) t1.a.getResources().getDimension(R.dimen.media_card_top_right_icon_touch_expand_size);
                    Rect rect = new Rect();
                    rect.left = oplusLottieAnimationView.getLeft() - dimension;
                    rect.right = oplusLottieAnimationView.getRight() + dimension;
                    rect.top = oplusLottieAnimationView.getTop() - dimension;
                    rect.bottom = oplusLottieAnimationView.getBottom() + dimension;
                    if (view3 != null) {
                        view3.setTouchDelegate(new TouchDelegate(rect, oplusLottieAnimationView));
                    }
                }
            }
        }
        ViewGroup viewGroup = this.l;
        ViewGroup.LayoutParams layoutParams = viewGroup.getLayoutParams();
        layoutParams.height = -1;
        layoutParams.width = -1;
        viewGroup.setLayoutParams(layoutParams);
        this.S.addOnLayoutChangeListener(this.q0);
        o1 o1Var = new o1(viewGroup, this);
        viewGroup.addOnAttachStateChangeListener(o1Var);
        if (viewGroup.isAttachedToWindow()) {
            viewGroup.getViewTreeObserver().addOnWindowVisibilityChangeListener(o1Var);
            C(!viewGroup.isShown());
        }
        this.N = o1Var;
        this.W = new j1(this);
        Context context2 = this.p0;
        int dimensionPixelSize = context2.getResources().getDimensionPixelSize(R.dimen.media_card_album_art_size);
        Lg lg = c0294jj.b;
        boolean zBooleanValue = ((Boolean) ((kotlinx.coroutines.flow.p) lg).getValue()).booleanValue();
        RotatableImageView rotatableImageView = this.r;
        if (zBooleanValue) {
            rotatableImageView.setTouchClickHelper(new com.oplus.systemui.plugins.shared.template.component.media.view.y(rotatableImageView));
        }
        rotatableImageView.setStateListener(this.y0);
        Integer numValueOf = Integer.valueOf(dimensionPixelSize);
        if (!rotatableImageView.r) {
            com.oplus.systemui.plugins.common.util.o.d("Template", "RotatableImageView", "setViewArgument, height:" + dimensionPixelSize + ",width:" + numValueOf + ",minWidth:null,maxWidth:null", null, 8);
            rotatableImageView.q = dimensionPixelSize;
            rotatableImageView.p = dimensionPixelSize;
        }
        rotatableImageView.setSupportPreAnimation(true);
        F((com.oplus.systemui.plugins.shared.data.media.model.y) ((kotlinx.coroutines.flow.p) k0.k.b).getValue());
        C0294jj c0294jj2 = k0.m;
        com.oplus.systemui.plugins.shared.data.media.model.y yVar = (com.oplus.systemui.plugins.shared.data.media.model.y) ((kotlinx.coroutines.flow.p) c0294jj2.b).getValue();
        Drawable drawable = (yVar == null || (a = yVar.a) == null) ? null : a.a;
        CustomLottieView customLottieView = this.C;
        customLottieView.setImageDrawable(drawable);
        G((com.oplus.systemui.plugins.shared.data.media.model.y) ((kotlinx.coroutines.flow.p) c0294jj2.b).getValue());
        customLottieView.setContentDescription((CharSequence) ((kotlinx.coroutines.flow.p) k0.n.b).getValue());
        String str = (String) ((kotlinx.coroutines.flow.p) k0.D.b).getValue();
        if (str != null) {
            viewGroup.setContentDescription(str);
            rotatableImageView.setContentDescription(str);
            this.u.setContentDescription(str);
            this.s.setContentDescription(str);
            this.t.setContentDescription(str);
        }
        boolean zBooleanValue2 = ((Boolean) ((kotlinx.coroutines.flow.p) k0.u.b).getValue()).booleanValue();
        AppCompatTextView appCompatTextView = this.D;
        AppCompatTextView appCompatTextView2 = this.E;
        if (!zBooleanValue2 || ((Boolean) k0.c.g().getValue()).booleanValue()) {
            appCompatTextView.setText("--:--");
            appCompatTextView2.setText("--:--");
        } else {
            P(appCompatTextView2, (Long) ((kotlinx.coroutines.flow.p) k0.s.b).getValue());
            Long l = (Long) ((kotlinx.coroutines.flow.p) k0.t.b).getValue();
            P(appCompatTextView, l != null ? Long.valueOf(l.longValue() / 1000) : null);
        }
        OplusLottieAnimationView oplusLottieAnimationView2 = this.v;
        y(oplusLottieAnimationView2, true);
        OplusLottieAnimationView oplusLottieAnimationView3 = this.x;
        y(oplusLottieAnimationView3, true);
        OplusLottieAnimationView oplusLottieAnimationView4 = this.y;
        y(oplusLottieAnimationView4, true);
        y(this.z, true);
        OplusLottieAnimationView oplusLottieAnimationView5 = this.w;
        y(oplusLottieAnimationView5, true);
        this.K = Intrinsics.areEqual(((kotlinx.coroutines.flow.p) k0.w.b).getValue(), Boolean.TRUE);
        com.oplus.systemui.plugins.shared.data.media.model.o oVar = (com.oplus.systemui.plugins.shared.data.media.model.o) ((kotlinx.coroutines.flow.p) k0.C.b).getValue();
        j1 j1Var = this.W;
        if (j1Var == null) {
            Intrinsics.throwUninitializedPropertyAccessException("clickCallback");
            j1Var = null;
        }
        t(oplusLottieAnimationView2, oVar, null, j1Var);
        com.oplus.systemui.plugins.shared.data.media.model.o oVar2 = (com.oplus.systemui.plugins.shared.data.media.model.o) ((kotlinx.coroutines.flow.p) k0.x.b).getValue();
        j1 j1Var2 = this.W;
        if (j1Var2 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("clickCallback");
            j1Var2 = null;
        }
        t(oplusLottieAnimationView3, oVar2, null, j1Var2);
        u();
        com.oplus.systemui.plugins.shared.data.media.model.o oVar3 = (com.oplus.systemui.plugins.shared.data.media.model.o) ((kotlinx.coroutines.flow.p) k0.z.b).getValue();
        j1 j1Var3 = this.W;
        if (j1Var3 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("clickCallback");
            j1Var3 = null;
        }
        t(oplusLottieAnimationView4, oVar3, null, j1Var3);
        com.oplus.systemui.plugins.shared.data.media.model.o oVar4 = (com.oplus.systemui.plugins.shared.data.media.model.o) ((kotlinx.coroutines.flow.p) k0.A.b).getValue();
        j1 j1Var4 = this.W;
        if (j1Var4 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("clickCallback");
            j1Var4 = null;
        }
        t(oplusLottieAnimationView5, oVar4, null, j1Var4);
        DirectionAwareSeekBar directionAwareSeekBar = this.G;
        directionAwareSeekBar.setMax(1000);
        directionAwareSeekBar.setEnabled(((Boolean) ((kotlinx.coroutines.flow.p) k0.v.b).getValue()).booleanValue());
        N(directionAwareSeekBar, ((Number) ((kotlinx.coroutines.flow.p) k0.r.b).getValue()).intValue(), true);
        com.oplus.systemui.plugins.shared.data.media.model.o oVar5 = (com.oplus.systemui.plugins.shared.data.media.model.o) ((kotlinx.coroutines.flow.p) k0.B.b).getValue();
        directionAwareSeekBar.setContentDescription(oVar5 != null ? oVar5.g : null);
        directionAwareSeekBar.setOnSeekBarChangeListener(new m1(this));
        directionAwareSeekBar.setOnTouchListener(new com.oplus.systemui.plugins.seedling.card.ui.adapter.a(2, directionAwareSeekBar, this));
        p1 p1Var = new p1(this, directionAwareSeekBar);
        this.L = p1Var;
        directionAwareSeekBar.addOnAttachStateChangeListener(p1Var);
        directionAwareSeekBar.setMoveType(0);
        directionAwareSeekBar.setFollowSystemTheme(false);
        if (((Boolean) ((kotlinx.coroutines.flow.p) k0.T.b).getValue()).booleanValue()) {
            directionAwareSeekBar.setUseMaterialEffect(1);
            z = false;
        } else {
            z = false;
            directionAwareSeekBar.setUseMaterialEffect(0);
        }
        M();
        LayoutTransition layoutTransition = new LayoutTransition();
        layoutTransition.setAnimateParentHierarchy(z);
        layoutTransition.enableTransitionType(4);
        layoutTransition.setDuration(200L);
        layoutTransition.setInterpolator(4, new C0057b4(1));
        this.F.setLayoutTransition(layoutTransition);
        directionAwareSeekBar.setOnDragHorizontalOffsetChangeListener(new k1(this));
        ArrayList arrayList = this.P;
        int size = arrayList.size();
        int i3 = z ? 1 : 0;
        ?? r8 = z;
        while (i3 < size) {
            Object obj = arrayList.get(i3);
            i3 += i2;
            int i4 = r8 + 1;
            if (r8 < 0) {
                H6.V();
                throw null;
            }
            CustomLottieView customLottieView2 = (CustomLottieView) obj;
            List list = (List) ((kotlinx.coroutines.flow.p) k0.F.b).getValue();
            com.oplus.systemui.plugins.shared.data.media.model.o oVar6 = list != null ? (com.oplus.systemui.plugins.shared.data.media.model.o) L6.d0(list, r8) : null;
            j1 j1Var5 = this.W;
            if (j1Var5 == null) {
                Intrinsics.throwUninitializedPropertyAccessException("clickCallback");
                j1Var5 = null;
            }
            t(customLottieView2, oVar6, null, j1Var5);
            customLottieView2.setOnTouchListener(this.x0);
            r8 = i4;
            i2 = 1;
        }
        Intrinsics.checkNotNullExpressionValue(context2, "context");
        Triple tripleH = com.heytap.log.strategy.f.H(context2, ((Number) ((kotlinx.coroutines.flow.p) k0.V.b).getValue()).intValue(), ((Boolean) ((kotlinx.coroutines.flow.p) lg).getValue()).booleanValue());
        int iIntValue = ((Number) tripleH.a()).intValue();
        float fFloatValue = ((Number) tripleH.b()).floatValue();
        float fFloatValue2 = ((Number) tripleH.c()).floatValue();
        Triple triple = new Triple(Integer.valueOf(iIntValue), Float.valueOf(fFloatValue), Float.valueOf(fFloatValue2));
        MediaBackGroundView mediaBackGroundView = this.q;
        com.oplus.systemui.plugins.common.util.k.c(mediaBackGroundView, null, 0.0f, triple, 12);
        com.oplus.systemui.plugins.shared.template.component.light.f fVar = mediaBackGroundView.F;
        if (fVar != null) {
            fVar.m(Integer.valueOf(iIntValue), Float.valueOf(fFloatValue), Float.valueOf(fFloatValue2));
        }
        if (mediaBackGroundView.v != iIntValue || mediaBackGroundView.t != fFloatValue || mediaBackGroundView.u != fFloatValue2) {
            mediaBackGroundView.v = iIntValue;
            mediaBackGroundView.t = fFloatValue;
            mediaBackGroundView.u = fFloatValue2;
            mediaBackGroundView.l();
        }
        com.heytap.log.core.bean.c cVar = com.oplus.systemui.plugins.common.util.m.e;
        Intrinsics.checkNotNullExpressionValue(context2, "context");
        cVar.s(context2).a(this.z0);
        com.oplus.systemui.plugins.shared.data.model.g gVar = (com.oplus.systemui.plugins.shared.data.model.g) k0.b.getValue();
        com.oplus.systemui.plugins.common.util.o.d("Template", "MediaPlayerSection", "initView position=" + this.m0 + " pkg=" + ((kotlinx.coroutines.flow.p) k0.h.b).getValue() + " config=" + gVar, null, 8);
        T0 t2 = this.a0;
        if (t2 != null) {
            t2.b();
        }
        R8 r9 = R8.a;
        com.oplus.systemui.plugins.shared.template.common.a aVarA = com.oplus.systemui.plugins.shared.template.common.b.a(viewGroup, Nf.a.e, new MediaPlayerSection$updatePageContent$1(this, null));
        this.p = aVarA;
        return aVarA;
    }

    @Override // com.oplus.systemui.plugins.shared.template.section.entity.w
    public final com.oplus.systemui.plugins.shared.template.section.viewmodel.a c() {
        return this.k;
    }

    @Override // com.oplus.systemui.plugins.shared.template.section.entity.x, com.oplus.systemui.plugins.shared.template.section.entity.d, com.oplus.systemui.plugins.shared.template.section.entity.w
    public final void dispose() {
        C0086c5 c0086c5;
        com.oplus.systemui.plugins.common.util.o.t("Template", "MediaPlayerSection", "dispose() isNotificationCard=" + ((kotlinx.coroutines.flow.p) this.k.U.b).getValue() + " this=" + this);
        this.e0.removeCallbacks(this.h0);
        super.dispose();
        T0 t0 = this.a0;
        if (t0 != null) {
            RotatableImageView rotatableImageView = t0.e;
            rotatableImageView.setOnClickListener(null);
            rotatableImageView.f();
            rotatableImageView.l = null;
            rotatableImageView.s = true;
            OplusLottieAnimationView oplusLottieAnimationView = t0.f;
            oplusLottieAnimationView.setOnClickListener(null);
            oplusLottieAnimationView.setImageDrawable(null);
            com.oplus.systemui.plugins.shared.template.animator.media.card.b bVarA = t0.a();
            bVarA.getClass();
            S0 listener = t0.m;
            Intrinsics.checkNotNullParameter(listener, "listener");
            bVarA.s.remove(listener);
            EmptyList emptyList = EmptyList.b;
        }
        this.X.clear();
        com.oplus.systemui.plugins.shared.template.common.a aVar = this.p;
        if (aVar != null) {
            aVar.dispose();
        }
        MediaBackGroundView mediaBackGroundView = this.q;
        mediaBackGroundView.setBackground(null);
        com.oplus.systemui.plugins.shared.template.component.light.f fVar = mediaBackGroundView.F;
        if (fVar != null) {
            fVar.j();
        }
        for (OplusLottieAnimationView oplusLottieAnimationView2 : H6.S(this.u, this.v, this.w, this.x, this.y, this.z, this.R)) {
            oplusLottieAnimationView2.setAnimatorListener(null);
            oplusLottieAnimationView2.setOnClickListener(null);
            oplusLottieAnimationView2.setImageDrawable(null);
        }
        com.heytap.log.util.e eVar = this.Z;
        if (eVar != null) {
            View view = (View) eVar.b;
            if (view.getForeground() instanceof Y4) {
                view.setForeground(null);
            }
            view.removeOnLayoutChangeListener((com.oplus.systemui.plugins.seedling.capsule.a) eVar.c);
        }
        this.Z = null;
        this.C.setImageDrawable(null);
        RotatableImageView rotatableImageView2 = this.r;
        rotatableImageView2.setStateListener(null);
        rotatableImageView2.setOnClickListener(null);
        rotatableImageView2.setTouchClickHelper(null);
        rotatableImageView2.f();
        rotatableImageView2.l = null;
        rotatableImageView2.s = true;
        this.j0 = null;
        ArrayList arrayList = this.P;
        int size = arrayList.size();
        int i = 0;
        int i2 = 0;
        while (i2 < size) {
            Object obj = arrayList.get(i2);
            i2++;
            CustomLottieView customLottieView = (CustomLottieView) obj;
            customLottieView.setOnClickListener(null);
            customLottieView.setOnTouchListener(null);
            customLottieView.setImageDrawable(null);
        }
        arrayList.clear();
        this.c0.clear();
        DirectionAwareSeekBar directionAwareSeekBar = this.G;
        A6 a6 = directionAwareSeekBar.O;
        if (a6 != null && (c0086c5 = a6.a) != null && c0086c5.i) {
            a6.a();
        }
        directionAwareSeekBar.L();
        directionAwareSeekBar.setOnSeekBarChangeListener(null);
        directionAwareSeekBar.setOnDragHorizontalOffsetChangeListener(null);
        directionAwareSeekBar.setOnTouchListener(null);
        directionAwareSeekBar.removeOnAttachStateChangeListener(this.L);
        this.L = null;
        o1 listener2 = this.N;
        if (listener2 != null) {
            ViewGroup viewGroup = this.l;
            Intrinsics.checkNotNullParameter(viewGroup, "<this>");
            Intrinsics.checkNotNullParameter(listener2, "listener");
            viewGroup.removeOnAttachStateChangeListener(listener2);
            if (viewGroup.isAttachedToWindow() && listener2 != null) {
                viewGroup.getViewTreeObserver().removeOnWindowVisibilityChangeListener(listener2);
            }
        }
        this.N = null;
        this.S.removeOnLayoutChangeListener(this.q0);
        ArrayList arrayList2 = this.Y;
        int size2 = arrayList2.size();
        while (i < size2) {
            Object obj2 = arrayList2.get(i);
            i++;
            com.oplus.systemui.plugins.shared.template.component.media.view.u uVar = (com.oplus.systemui.plugins.shared.template.component.media.view.u) obj2;
            OplusLottieAnimationView oplusLottieAnimationView3 = uVar.b;
            View viewFindViewWithTag = oplusLottieAnimationView3.findViewWithTag("overlay");
            if (viewFindViewWithTag != null) {
                viewFindViewWithTag.setTag(null);
                oplusLottieAnimationView3.removeView(viewFindViewWithTag);
            }
            uVar.g = -1;
        }
        arrayList2.clear();
        this.u0 = 0L;
        com.heytap.log.core.bean.c cVar = com.oplus.systemui.plugins.common.util.m.e;
        Context context = this.p0;
        Intrinsics.checkNotNullExpressionValue(context, "context");
        com.oplus.systemui.plugins.common.util.m mVarS = cVar.s(context);
        n1 listener3 = this.z0;
        Intrinsics.checkNotNullParameter(listener3, "listener");
        mVarS.b.remove(listener3);
        com.oplus.systemui.plugins.shared.template.common.c cVar2 = this.k0;
        if (cVar2 != null) {
            cVar2.dispose();
        }
        this.k0 = null;
    }

    @Override // com.oplus.systemui.plugins.shared.template.section.entity.d, com.oplus.systemui.plugins.shared.template.section.entity.w
    public final Map g() {
        return this.o;
    }

    @Override // com.oplus.systemui.plugins.shared.template.section.entity.w
    public final ViewGroup h() {
        return this.l;
    }

    @Override // com.oplus.systemui.plugins.shared.template.section.entity.x
    public final boolean o() {
        return ((Boolean) ((kotlinx.coroutines.flow.p) this.k.U.b).getValue()).booleanValue();
    }

    public final void s(View view) {
        if (((Boolean) ((kotlinx.coroutines.flow.p) this.k.S.b).getValue()).booleanValue()) {
            view.setBackground(null);
        } else {
            view.setBackgroundResource(R.drawable.button_ripple_bg);
        }
    }

    public final void t(final View view, final com.oplus.systemui.plugins.shared.data.media.model.o oVar, final com.oplus.systemui.plugins.shared.data.media.model.o oVar2, final j1 j1Var) {
        view.setOnClickListener(null);
        if ((oVar != null ? oVar.c : null) == null) {
            view.setClickable(false);
            return;
        }
        view.setClickable(true);
        view.setContentDescription(oVar.g);
        s(view);
        view.setOnClickListener(new View.OnClickListener() { // from class: com.oplus.systemui.plugins.shared.template.section.media.g1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                C0086c5 c0086c5;
                s1 s1Var = this.b;
                DirectionAwareSeekBar directionAwareSeekBar = s1Var.G;
                A6 a6 = directionAwareSeekBar.O;
                if (a6 != null && (c0086c5 = a6.a) != null && c0086c5.i) {
                    a6.a();
                }
                directionAwareSeekBar.L();
                com.oplus.systemui.plugins.shared.data.media.model.o oVar3 = oVar;
                s1Var.E(oVar3, null);
                com.oplus.systemui.plugins.shared.data.media.model.o oVar4 = oVar3.i;
                j1 j1Var2 = j1Var;
                View view3 = view;
                if (oVar4 != null) {
                    if (j1Var2 != null) {
                        j1Var2.invoke(view3, oVar3, oVar4);
                    }
                } else if (j1Var2 != null) {
                    j1Var2.invoke(view3, oVar3, oVar2);
                }
            }
        });
    }

    public final void u() {
        K0 k0 = this.k;
        com.oplus.systemui.plugins.shared.data.media.model.o oVar = (com.oplus.systemui.plugins.shared.data.media.model.o) ((kotlinx.coroutines.flow.p) k0.y.b).getValue();
        com.oplus.systemui.plugins.shared.data.media.model.o oVar2 = oVar != null ? oVar.i : null;
        OplusLottieAnimationView oplusLottieAnimationView = this.z;
        oplusLottieAnimationView.setOnClickListener(null);
        if ((oVar2 != null ? oVar2.c : null) == null || oVar.c == null) {
            oplusLottieAnimationView.setClickable(false);
            w();
            return;
        }
        K(oVar, this.K);
        if (this.K) {
            oplusLottieAnimationView.setContentDescription(oVar2.g);
        } else {
            oplusLottieAnimationView.setContentDescription(oVar.g);
        }
        oplusLottieAnimationView.setClickable(true);
        oplusLottieAnimationView.setBackgroundResource(R.drawable.button_oval_shape);
        this.k0 = com.oplus.systemui.plugins.shared.template.common.l.a(this.z, new h1(this, 0), new h1(this, 1), new h1(this, 2), new h1(this, 3), new h1(this, 4), new h1(this, 5), ((com.oplus.systemui.plugins.shared.data.model.g) k0.b.getValue()).n ? 600L : 1000L);
        if (this.K) {
            oVar = oVar2;
        }
        H(oplusLottieAnimationView, oVar, false);
    }

    public final long v(int i) {
        Long l = (Long) ((kotlinx.coroutines.flow.p) this.k.s.b).getValue();
        return Math.round(((l != null ? l.longValue() : 0L) * ((long) i)) / 1000);
    }

    public final void w() {
        String str = this.l0;
        if (str != null) {
            com.oplus.systemui.plugins.shared.template.page.entity.t tVar = this.m;
            if (tVar != null) {
                tVar.p(kotlin.collections.a.I(new Pair(str, Boolean.FALSE)));
            }
            this.l0 = null;
        }
    }

    public final Rect x(ViewGroup rootView) {
        Intrinsics.checkNotNullParameter(rootView, "rootView");
        Rect rect = new Rect();
        int[] iArr = new int[2];
        this.r.getGlobalVisibleRect(rect);
        rootView.getLocationOnScreen(iArr);
        int i = rect.left;
        int i2 = iArr[0];
        int i3 = rect.top;
        int i4 = iArr[1];
        Rect rect2 = new Rect(i - i2, i3 - i4, rect.right - i2, rect.bottom - i4);
        com.oplus.systemui.plugins.common.util.o.d("Template", "MediaPlayerSection", "getImmersiveArea rect=" + rect2, null, 8);
        return rect2;
    }

    public final void y(OplusLottieAnimationView oplusLottieAnimationView, boolean z) {
        Context context = this.p0;
        Intrinsics.checkNotNullExpressionValue(context, "context");
        com.oplus.systemui.plugins.shared.template.component.media.view.u uVar = new com.oplus.systemui.plugins.shared.template.component.media.view.u(context, oplusLottieAnimationView);
        Intrinsics.checkNotNullParameter("music", UTraceSQLiteHelperKt.COL_TYPE);
        if (!Intrinsics.areEqual(uVar.f, "music")) {
            uVar.f = "music";
            View viewFindViewWithTag = oplusLottieAnimationView.findViewWithTag("overlay");
            if (viewFindViewWithTag != null) {
                viewFindViewWithTag.setTag(null);
                oplusLottieAnimationView.removeView(viewFindViewWithTag);
            }
            uVar.g = -1;
            if (uVar.d) {
                uVar.b(true);
            }
        }
        uVar.d(((Boolean) this.k.c.g().getValue()).booleanValue());
        this.Y.add(uVar);
        if (z) {
            Object parent = oplusLottieAnimationView.getParent();
            View view = parent instanceof View ? (View) parent : null;
            if (view != null) {
                if (!view.isLaidOut() || view.isLayoutRequested()) {
                    view.addOnLayoutChangeListener(new Q0(view, oplusLottieAnimationView));
                } else {
                    view.setTouchDelegate(new TouchDelegate(new Rect(0, 0, view.getWidth(), view.getHeight()), oplusLottieAnimationView));
                }
            }
        }
    }

    public final void z(String str) {
        ViewGroup viewGroup = this.F;
        ViewGroup.LayoutParams layoutParams = viewGroup.getLayoutParams();
        ViewGroup.MarginLayoutParams marginLayoutParams = layoutParams instanceof ViewGroup.MarginLayoutParams ? (ViewGroup.MarginLayoutParams) layoutParams : null;
        DirectionAwareSeekBar directionAwareSeekBar = this.G;
        ViewGroup.LayoutParams layoutParams2 = directionAwareSeekBar.getLayoutParams();
        ViewGroup.MarginLayoutParams marginLayoutParams2 = layoutParams2 instanceof ViewGroup.MarginLayoutParams ? (ViewGroup.MarginLayoutParams) layoutParams2 : null;
        Object value = ((kotlinx.coroutines.flow.p) this.k.U.b).getValue();
        int i = this.M;
        ViewGroup viewGroup2 = this.l;
        int width = viewGroup2.getWidth();
        int measuredWidth = viewGroup2.getMeasuredWidth();
        int width2 = viewGroup.getWidth();
        int measuredWidth2 = viewGroup.getMeasuredWidth();
        Integer numValueOf = marginLayoutParams != null ? Integer.valueOf(marginLayoutParams.getMarginStart()) : null;
        Integer numValueOf2 = marginLayoutParams != null ? Integer.valueOf(marginLayoutParams.getMarginEnd()) : null;
        int width3 = directionAwareSeekBar.getWidth();
        int measuredWidth3 = directionAwareSeekBar.getMeasuredWidth();
        Integer numValueOf3 = marginLayoutParams2 != null ? Integer.valueOf(marginLayoutParams2.getMarginStart()) : null;
        Integer numValueOf4 = marginLayoutParams2 != null ? Integer.valueOf(marginLayoutParams2.getMarginEnd()) : null;
        int width4 = this.D.getWidth();
        int width5 = this.E.getWidth();
        boolean z = viewGroup.getLayoutTransition() != null;
        StringBuilder sb = new StringBuilder("seekbar_layout[");
        sb.append(str);
        sb.append("] notification=");
        sb.append(value);
        sb.append(", orientation=");
        com.heytap.log.a.x(sb, i, ", root=", width, "/");
        com.heytap.log.a.x(sb, measuredWidth, ", container=", width2, "/");
        sb.append(measuredWidth2);
        sb.append(", containerMargins=");
        sb.append(numValueOf);
        sb.append("/");
        sb.append(numValueOf2);
        sb.append(", seekbar=");
        sb.append(width3);
        sb.append("/");
        sb.append(measuredWidth3);
        sb.append(", seekbarMargins=");
        sb.append(numValueOf3);
        sb.append("/");
        sb.append(numValueOf4);
        sb.append(", time=");
        sb.append(width4);
        sb.append("/");
        sb.append(width5);
        sb.append(", transition=");
        sb.append(z);
        com.oplus.systemui.plugins.common.util.o.d("Template", "MediaPlayerSection", sb.toString(), null, 8);
    }
}

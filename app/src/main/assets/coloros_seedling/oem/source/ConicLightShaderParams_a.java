package com.oplus.systemui.plugins.shared.template.component.view.coniclight;

import android.graphics.Paint;
import kotlin.Pair;

/* JADX INFO: loaded from: classes2.dex */
public final class a {
    public static final Object c = kotlin.collections.a.J(new Pair("u_height", Float.valueOf(0.0f)), new Pair("u_height2", Float.valueOf(0.0f)), new Pair("u_heightFalloff", Float.valueOf(0.0f)), new Pair("coneK", Float.valueOf(0.0f)), new Pair("second_coneK", Float.valueOf(0.0f)), new Pair("u_alpha1", Float.valueOf(0.0f)), new Pair("u_alpha2", Float.valueOf(0.0f)));
    public static final Object d = kotlin.collections.a.J(new Pair("u_height", Float.valueOf(0.4f)), new Pair("u_height2", Float.valueOf(0.6f)), new Pair("u_heightFalloff", Float.valueOf(0.8f)), new Pair("coneK", Float.valueOf(0.349f)), new Pair("second_coneK", Float.valueOf(0.175f)), new Pair("u_alpha1", Float.valueOf(0.639f)), new Pair("u_alpha2", Float.valueOf(0.999f)));
    public final b a;
    public final Paint b;

    public a() {
        b bVar = new b();
        this.a = bVar;
        Paint paint = new Paint(1);
        paint.setShader(bVar.a);
        this.b = paint;
    }
}

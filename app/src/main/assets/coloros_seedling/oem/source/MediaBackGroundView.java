package com.oplus.systemui.plugins.shared.template.component.media.view;

import android.content.Context;
import android.util.AttributeSet;
import com.oplus.systemui.plugins.shared.template.component.view.CustomLottieView;
import kotlin.jvm.internal.Intrinsics;

/* JADX INFO: loaded from: classes.dex */
public final class MediaBackGroundView extends CustomLottieView {
    public com.oplus.systemui.plugins.shared.template.component.light.f F;

    /* JADX WARN: 'super' call moved to the top of the method (can break code semantics) */
    public MediaBackGroundView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet, 0);
        Intrinsics.checkNotNullParameter(context, "context");
        Intrinsics.checkNotNullParameter(context, "context");
    }

    public final void setDiffusionCallback(com.oplus.systemui.plugins.shared.template.component.light.a callback) {
        Intrinsics.checkNotNullParameter(callback, "callback");
        com.oplus.systemui.plugins.shared.template.component.light.f fVar = this.F;
        if (fVar != null) {
            Intrinsics.checkNotNullParameter(callback, "callback");
            fVar.p = callback;
        }
    }

    public final void setName(String name) {
        Intrinsics.checkNotNullParameter(name, "name");
        com.oplus.systemui.plugins.shared.template.component.light.f fVar = this.F;
        if (fVar != null) {
            Intrinsics.checkNotNullParameter(name, "name");
            fVar.b = name;
        }
    }
}

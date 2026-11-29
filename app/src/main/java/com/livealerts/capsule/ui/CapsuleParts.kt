package com.livealerts.capsule.ui

import android.os.SystemClock
import androidx.annotation.RawRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import androidx.compose.ui.graphics.toArgb
import com.livealerts.capsule.R
import com.livealerts.capsule.model.LiveAlert
import com.livealerts.capsule.model.MediaInfo
import kotlinx.coroutines.delay

/** Original Seedling voiceprint/playback Lottie host, adapted only to the app-owned capsule View. */
@Composable
fun WhiteLottie(
    @RawRes res: Int,
    modifier: Modifier = Modifier,
    playing: Boolean = true,
    iterations: Int = LottieConstants.IterateForever
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(res))
    val progress by animateLottieCompositionAsState(composition, iterations = iterations, isPlaying = playing)
    val props = rememberLottieDynamicProperties(
        rememberLottieDynamicProperty(
            property = LottieProperty.COLOR_FILTER,
            value = PorterDuffColorFilter(Color.White.toArgb(), PorterDuff.Mode.SRC_ATOP),
            keyPath = arrayOf("**")
        )
    )
    LottieAnimation(composition = composition, progress = { progress }, modifier = modifier, dynamicProperties = props)
}

/** Capsule artwork/app-icon binding. Prefer original media artwork and fall back to the Seedling placeholder. */
@Composable
fun AppIconImage(alert: LiveAlert, size: Dp, radius: Dp = CapsuleSpec.NotifIconRadius, preferArt: Boolean = false) {
    val bmp = if (preferArt) alert.art ?: alert.appIcon else alert.appIcon
    val mod = Modifier
        .size(size)
        .clip(RoundedCornerShape(radius))
    if (bmp != null) {
        Image(
            bmp.asImageBitmap(),
            contentDescription = null,
            modifier = mod,
            contentScale = ContentScale.Crop
        )
    } else {
        Image(
            painter = painterResource(R.drawable.seedling_artwork_dark),
            contentDescription = null,
            modifier = Modifier.size(size).clip(RoundedCornerShape(radius)),
            contentScale = ContentScale.Crop
        )
    }
}

/** Ticks the public Android media-session position while playback is active. */
@Composable
fun rememberMediaPosition(media: MediaInfo): State<Long> =
    produceState(media.currentPositionMs(), media) {
        while (true) {
            value = media.currentPositionMs(SystemClock.elapsedRealtime())
            if (!media.isPlaying) break
            delay(250)
        }
    }

fun formatClock(totalSeconds: Long): String {
    val s = totalSeconds.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
}

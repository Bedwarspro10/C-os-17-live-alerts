package com.livealerts.capsule.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieComposition
import com.livealerts.capsule.R
import com.livealerts.capsule.model.AlertKind
import com.livealerts.capsule.model.LiveAlert
import com.livealerts.capsule.model.MediaAction

/**
 * The expanded music Live Alert card. Element roles follow the ColorOS Seedling plugin page
 * (MediaControl.upk -> pages/index.json): D1 artwork, B1 song, C1 artist, A1 app icon, D3 slider,
 * E1 previous, E2 play/pause toggle, E3 next, E4 custom/like, E5 output.
 * Colours from that page: song #ffffff, artist #8affffff, slider track #26ffffff / played #ffffff / text #8affffff.
 * Glyphs and transition Lotties are the plugin's own files (res/drawable/seedling_*, res/raw/seedling_*).
 * The geometry/glass is NOT in the plugin (host-native "level" layout) so it is reimplemented on GlassSurface.
 */
@Composable
fun SeedlingMusicCard(alert: LiveAlert, blurActive: Boolean, h: CardHandlers, modifier: Modifier = Modifier) {
    val media = alert.media ?: return
    val position by rememberMediaPosition(media)
    val frac = if (media.durationMs > 0) position / media.durationMs.toFloat() else 0f
    val dominant = rememberDominantColor(alert.art, accentFor(AlertKind.MEDIA))
    val glow = androidx.compose.ui.graphics.lerp(dominant, Color.White, 0.35f)
    val subtle = Color(0x8AFFFFFF)

    GlassSurface(
        modifier.fillMaxWidth(), tint = dominant, tint2 = Color(0xFFFF9A3C),
        blurActive = blurActive, washAlpha = 0.18f
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))) {
                    val art = alert.art
                    if (art != null) Image(art.asImageBitmap(), null, Modifier.size(56.dp), contentScale = ContentScale.Crop)
                    else Image(painterResource(R.drawable.seedling_artwork_dark), null, Modifier.size(56.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f).padding(top = 2.dp)) {
                    Label(alert.title, 19.sp, FontWeight.Bold, Color.White)
                    if (alert.subtitle.isNotBlank()) Label(alert.subtitle, 15.sp, FontWeight.Medium, subtle)
                }
                alert.appIcon?.let {
                    Spacer(Modifier.width(10.dp))
                    Image(it.asImageBitmap(), null, Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Label(formatClock(position / 1000), 13.sp, FontWeight.Normal, subtle, tnum = true)
                Spacer(Modifier.width(10.dp))
                GlowProgressBar(
                    progress = frac, accent = glow, interactive = media.seekEnabled,
                    modifier = Modifier.weight(1f),
                    onSeek = { h.onMedia(alert.id, MediaAction.SEEK, it) }
                )
                Spacer(Modifier.width(10.dp))
                Label(if (media.durationMs > 0) formatClock(media.durationMs / 1000) else "--:--", 13.sp, FontWeight.Normal, subtle, tnum = true)
            }
            // Five equal slots like E4 E1 E2 E3 E5; a slot with nothing real behind it stays empty.
            Row(Modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
                Slot { // E4: like (RATING_HEART) or the session's first custom action
                    val like = media.rating
                    val custom = media.customActions.firstOrNull()
                    when {
                        like != null -> GlassCircleButton(48.dp, Color.Transparent, "Like", { h.onMedia(alert.id, MediaAction.TOGGLE_LIKE, 0f) }) {
                            Icon(if (like.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null, tint = Color(0xE6FFFFFF), modifier = Modifier.size(26.dp))
                        }
                        custom?.icon != null -> GlassCircleButton(48.dp, Color.Transparent, custom.name, { h.onMediaCustom(alert.id, custom.id) }) {
                            Image(custom.icon.asImageBitmap(), null, Modifier.size(26.dp))
                        }
                    }
                }
                Slot { // E1
                    LottieOnTapButton(R.raw.seedling_previous_anim, if (media.canPrev) R.drawable.seedling_previous_dark else R.drawable.seedling_previous_dark_disable, "Previous", media.canPrev) {
                        h.onMedia(alert.id, MediaAction.PREVIOUS, 0f)
                    }
                }
                Slot { // E2 (toggle) with the plugin's play/pause transition Lotties
                    PlayPauseToggle(media.isPlaying) { h.onMedia(alert.id, MediaAction.PLAY_PAUSE, 0f) }
                }
                Slot { // E3
                    LottieOnTapButton(R.raw.seedling_next_anim, if (media.canNext) R.drawable.seedling_next_dark else R.drawable.seedling_next_dark_disable, "Next", media.canNext) {
                        h.onMedia(alert.id, MediaAction.NEXT, 0f)
                    }
                }
                Slot { // E5: only when the system output panel exists on this device
                    if (h.outputAvailable) GlassCircleButton(44.dp, Color.Transparent, "Audio output", { h.onOutput(alert) }) { AudioOutputGlyph() }
                }
            }
        }
    }
}

@Composable
private fun RowScope.Slot(content: @Composable () -> Unit) {
    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun Label(text: String, size: androidx.compose.ui.unit.TextUnit, weight: FontWeight, color: Color, tnum: Boolean = false) {
    Text(
        text, maxLines = 1, overflow = TextOverflow.Ellipsis,
        style = TextStyle(color = color, fontSize = size, fontWeight = weight, fontFeatureSettings = if (tnum) "tnum" else null)
    )
}

/** E1/E3: plugin vector at rest; its `*_anim.json` Lottie plays once on tap. */
@Composable
private fun LottieOnTapButton(rawRes: Int, iconRes: Int, label: String, enabled: Boolean, onClick: () -> Unit) {
    val comp by rememberLottieComposition(LottieCompositionSpec.RawRes(rawRes))
    val progress = remember { Animatable(0f) }
    var playing by remember { mutableStateOf(false) }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(tick) {
        if (tick > 0) {
            playing = true
            progress.snapTo(0f)
            progress.animateTo(1f, tween(720, easing = LinearEasing)) // 43 frames @60 fps
            playing = false
        }
    }
    GlassCircleButton(48.dp, Color.Transparent, label, { if (enabled) { tick++; onClick() } }) {
        if (playing && comp != null) LottieAnimation(comp, progress = { progress.value }, modifier = Modifier.size(54.dp))
        else Image(painterResource(iconRes), null, Modifier.size(36.dp))
    }
}

/**
 * E2: round translucent toggle. When the state flips, the plugin's transition Lottie plays once
 * (pairing taken from MediaLiveAlertController: pause glyph <-> playTransitionDark, play glyph <-> pauseTransitionDark).
 */
@Composable
private fun PlayPauseToggle(isPlaying: Boolean, onClick: () -> Unit) {
    val toPause by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.seedling_play_transition_dark))
    val toPlay by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.seedling_pause_transition_dark))
    val progress = remember { Animatable(1f) }
    var animating by remember { mutableStateOf(false) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(isPlaying) {
        if (first) { first = false; return@LaunchedEffect }
        animating = true
        progress.snapTo(0f)
        progress.animateTo(1f, tween(320, easing = LinearEasing)) // 19 frames @60 fps
        animating = false
    }
    GlassCircleButton(58.dp, Color.White.copy(alpha = 0.16f), if (isPlaying) "Pause" else "Play", onClick) {
        val comp = if (isPlaying) toPause else toPlay
        if (animating && comp != null) LottieAnimation(comp, progress = { progress.value }, modifier = Modifier.size(54.dp))
        else Image(painterResource(if (isPlaying) R.drawable.seedling_pause_dark else R.drawable.seedling_play_dark), null, Modifier.size(36.dp))
    }
}

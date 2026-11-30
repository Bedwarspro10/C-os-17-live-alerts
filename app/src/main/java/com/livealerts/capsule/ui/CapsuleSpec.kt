package com.livealerts.capsule.ui

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Dimensions lifted 1:1 from ColorOS 17 SystemUI (specs.txt). Entries marked ASSUMED are not in the
 * extracted specs (the stock capsule has no free-form expanded card) and are easy to tune here.
 */
object CapsuleSpec {
    // --- compact pill: scenario_capsule_* / capsule_layout_max_height ---
    val CompactHeight = 30.dp          // capsule_layout_max_height
    val CompactIcon = 16.dp            // scenario_capsule_icon_size
    val CompactIconMarginH = 4.dp      // scenario_capsule_icon_margin_horizontal
    val CompactPadH = 6.dp             // scenario_capsule_padding_horizontal
    val CompactPadV = 6.dp             // scenario_capsule_padding_vertical
    val CompactSpacer = 6.dp           // scenario_capsule_spacer_width
    val CompactTextPadH = 2.dp         // scenario_capsule_text_padding_horizontal
    val CompactMaxTextWidth = 150.dp   // scenario_capsule_land_max_width
    val EarWidth = 5.dp                // capsule_ear_width
    val EarMargin = 4.dp               // capsule_ear_margin
    val CompactSlot = 52.dp            // ASSUMED: per-side content slot beside the camera hole

    // --- capsule item (lock-screen/expanded) : capsule_item_* ---
    val ItemRadius = 24.dp             // capsule_item_radius
    val ItemHeight = 48.dp             // capsule_item_height
    val ItemFrameHeight = 96.dp        // capsule_item_frame_height
    val ItemWidthSingle = 176.dp       // capsule_single_item_width
    val ItemWidthMulti = 163.dp        // capsule_multi_item_width
    val ItemPadStart = 10.dp           // capsule_item_padding_start_default
    val ItemPadEnd = 15.dp             // capsule_item_padding_end
    val ItemPadV = 8.dp                // capsule_item_padding_vertical
    val IconSize = 28.dp               // capsule_icon_size
    val IconRadius = 6.dp              // capsule_icon_radius
    val IconTouch = 32.dp              // capsule_icon_touch_area
    val BadgeIcon = 14.dp              // capsule_badge_icon_size
    val TextIconMarginStart = 6.dp     // capsule_text_icon_spacing_margin_start
    val TextIconPadStart = 2.dp        // capsule_text_icon_spacing_padding_start
    val TextSize = 12.sp               // capsule_text_size
    val TextHeight = 16.dp             // capsule_tv_height
    val CardMarginBottom = 16.dp       // capsule_container_card_margin_bottom
    val NotifIconRadius = 4.dp         // keyguard_notification_capsule_icon_rounder_radius

    // --- expanded card ---
    val ExpandedMaxWidth = 360.dp      // ASSUMED
    val ExpandedRadius = 32.dp         // ASSUMED (between capsule_item_radius and the 112dp scenario pill)
    val CardPadding = 16.dp            // ASSUMED
    val GlowStroke = 2.dp              // ASSUMED contour glow ring width

    // --- stacked cards (measured from the ColorOS 17 reference screenshots) ---
    val CardWidthMax = 392.dp
    val CardRadius = 30.dp
    val CardGap = 8.dp
    val StackSideInset = 8.dp          // room inside the window for the soft shadow
    val StackTopInset = 4.dp
    const val MaxStackCards = 4

    // --- black glass material ---
    val GlassBase = Color(0xFF040406)
    const val GlassBaseAlphaBlur = 0.80f   // wallpaper/app content still shows through the window blur
    const val GlassBaseAlphaFallback = 0.94f // no cross-window blur: stay dark, rely on synthetic tint layers
    val StopwatchBlue = Color(0xFF2F6BFF)
    val RecordRed = Color(0xFFFF3B30)
    val AnswerGreen = Color(0xFF1FD13A)

    // --- blur: volume_dialog_background_surface_blur_radius ---
    val BlurRadius = 23.dp

    // --- spring physics: m3_sys_motion_standard_spring_* ---
    const val SpatialDamping = 0.9f
    const val SpatialStiffness = 700f        // default spatial
    const val SpatialFastStiffness = 1400f   // fast spatial
    const val SpatialSlowStiffness = 300f    // slow spatial
    const val EffectsDamping = 1.0f
    const val EffectsStiffness = 1600f       // default effects
    const val EffectsFastStiffness = 3800f   // fast effects
    const val EffectsSlowStiffness = 800f    // slow effects

    fun <T> spatial(): FiniteAnimationSpec<T> = spring(SpatialDamping, SpatialStiffness)
    fun <T> spatialFast(): FiniteAnimationSpec<T> = spring(SpatialDamping, SpatialFastStiffness)
    fun <T> effects(): FiniteAnimationSpec<T> = spring(EffectsDamping, EffectsStiffness)
    fun <T> effectsFast(): FiniteAnimationSpec<T> = spring(EffectsDamping, EffectsFastStiffness)
    fun sizeSpatial(): FiniteAnimationSpec<IntSize> = spring(SpatialDamping, SpatialStiffness)

    val Surface = Color(0xFF0B0B0D)
    val CallGreen = Color(0xFF00BD13) // capsule_stat_highlight_call.xml
}

data class CapsuleLayout(
    /** Camera hole width + 2 × capsule_ear_margin. */
    val cutoutWidth: Dp,
    /** User calibration: extra width added to each side slot. */
    val extraWidth: Dp,
    val screenWidth: Dp
)

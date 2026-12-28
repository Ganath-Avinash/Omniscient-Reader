package com.omniscientreader.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The one switch every animation obeys. It is on when either the phone's "remove animations"
 * setting is on or Easy Read's own "Reduced motion" switch is on. Effects must read
 * LocalMotionPolicy.current.reduced and fall back to a fade or no motion at all.
 */
@Immutable
class MotionPolicy(val reduced: Boolean)

val LocalMotionPolicy = staticCompositionLocalOf { MotionPolicy(reduced = false) }

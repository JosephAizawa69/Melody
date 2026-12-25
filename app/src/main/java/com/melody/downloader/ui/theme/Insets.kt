package com.melody.downloader.ui.theme

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection

/** Apply only horizontal display-cutout safe-area padding (prevents double top/bottom insets). */
@Composable
fun Modifier.horizontalCutoutPadding(): Modifier {
    val layoutDirection = LocalLayoutDirection.current
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    return this.padding(
        start = cutout.calculateStartPadding(layoutDirection),
        end = cutout.calculateEndPadding(layoutDirection)
    )
}

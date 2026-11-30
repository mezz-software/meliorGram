package me.weishu.kernelsu.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

internal val LocalDockDarkTheme = staticCompositionLocalOf { false }

@Composable
@ReadOnlyComposable
internal fun isInDarkTheme(): Boolean = LocalDockDarkTheme.current

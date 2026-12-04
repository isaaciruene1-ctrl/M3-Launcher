package com.example.util

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity

object InsetsUtils {
  @Composable
  fun statusBarTopDp() = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }

  @Composable
  fun navigationBarBottomDp() =
    with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }

  @Composable
  fun imeBottomDp() = with(LocalDensity.current) { WindowInsets.ime.getBottom(this).toDp() }

  @Composable
  fun safeDrawingInsets(): WindowInsets = WindowInsets.safeDrawing
}

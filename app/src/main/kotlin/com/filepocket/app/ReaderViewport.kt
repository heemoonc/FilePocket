package com.filepocket.app

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp

/** Measured inside the activity's safe area, never inferred from a dialog window. */
internal data class ReaderViewport(val width: Dp, val height: Dp)
internal val LocalReaderViewport = staticCompositionLocalOf<ReaderViewport> { error("ReaderViewport provider required") }

package com.filepocket.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Delay feedback, never the folder result. Reserve its space to prevent layout jumps. */
@Composable internal fun FolderLoadingIndicator(loading: Boolean) {
    val visible by produceState(false, loading) {
        value = false
        if (loading) { delay(180); value = true }
    }
    Box(Modifier.fillMaxWidth().height(2.dp)) {
        if (visible) LinearProgressIndicator(Modifier.fillMaxSize().semantics {
            contentDescription = appText("폴더 여는 중…")
        })
    }
}

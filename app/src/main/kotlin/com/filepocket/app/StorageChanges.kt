package com.filepocket.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Media state changes are delivered while the app is open, without requesting USB access. */
@Composable internal fun ObserveStorageChanges(onChanged: () -> Unit) {
    val context = LocalContext.current
    val changed by rememberUpdatedState(onChanged)
    val scope = rememberCoroutineScope()
    DisposableEffect(context) {
        var settling: Job? = null
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                settling?.cancel()
                settling = scope.launch {
                    // OEM mount metadata can lag the notification; coalesce a burst and recheck once.
                    delay(200)
                    changed()
                    delay(1000)
                    changed()
                }
            }
        }
        val filter = IntentFilter().apply {
            addDataScheme("file")
            addAction(Intent.ACTION_MEDIA_MOUNTED)
            addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_EJECT)
            addAction(Intent.ACTION_MEDIA_REMOVED)
            addAction(Intent.ACTION_MEDIA_BAD_REMOVAL)
            addAction(Intent.ACTION_MEDIA_CHECKING)
            addAction(Intent.ACTION_MEDIA_SHARED)
            addAction(Intent.ACTION_MEDIA_UNMOUNTABLE)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { settling?.cancel(); context.unregisterReceiver(receiver) }
    }
}

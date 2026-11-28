package com.filepocket.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.IOException

internal object ConflictNames {
    fun exists(name: String, names: Collection<String>) = names.any { it.equals(name, ignoreCase = true) }
    fun suggest(name: String, directory: Boolean, names: Collection<String>): String {
        val dot = if (directory) -1 else name.lastIndexOf('.').takeIf { it > 0 } ?: -1
        val extension = if (dot < 0) "" else name.substring(dot)
        val stem = if (dot < 0) name else name.substring(0, dot)
        val base = stem.replace(Regex("\\([1-9][0-9]*\\)$"), "")
        var number = 1
        while (true) {
            val candidate = "$base($number)$extension"
            if (!exists(candidate, names)) return candidate
            if (number == Int.MAX_VALUE) throw IOException(appText("사용 가능한 이름을 찾지 못했습니다."))
            number++
        }
    }
}

internal class NameConflictCancelled : IOException(appText("남은 전송을 취소했습니다. 이미 완료한 항목은 유지됩니다."))

/** Suspends the transfer without holding a stream/socket while the user chooses a name. */
internal class NameConflictState(private val ui: CoroutineDispatcher = Dispatchers.Main.immediate) {
    internal class Request(val original: String, val suggestion: String, val destination: String, val existingNames: List<String>) {
        val answer = CompletableDeferred<String?>()
    }
    var pending by mutableStateOf<Request?>(null, referentialEqualityPolicy()); private set
    fun answer(request: Request, name: String?) {
        if (pending !== request || request.answer.isCompleted) return
        if (name != null && !FileRules.validName(name)) return
        pending = null
        request.answer.complete(name)
    }
    suspend fun resolve(original: String, directory: Boolean, destination: String, names: () -> List<String>): String {
        var candidate = original
        while (true) {
            val existing = names()
            if (!ConflictNames.exists(candidate, existing)) return candidate
            val request = Request(original, ConflictNames.suggest(candidate, directory, existing), destination, existing)
            try {
                withContext(ui) { check(pending == null); pending = request }
                candidate = request.answer.await() ?: throw NameConflictCancelled()
            }
            finally { withContext(NonCancellable + ui) { if (pending === request) pending = null } }
            // Re-read the destination after confirmation. A new collision asks again; never overwrite.
        }
    }
}

@Composable internal fun NameConflictDialog(state: NameConflictState) {
    val request = state.pending ?: return
    var name by remember(request) { mutableStateOf(request.suggestion) }
    val validName = FileRules.validName(name)
    val duplicate = ConflictNames.exists(name, request.existingNames)
    val valid = validName && !duplicate
    AlertDialog(onDismissRequest = { state.answer(request, null) },
        title = { Text(appText("다른 이름으로 저장할까요?")) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(appText("‘{0}’이(가) 이미 있습니다. 기존 항목은 유지됩니다.", request.original))
            Text(appText("저장 위치: {0}", request.destination), style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(appText("새 이름")) },
                singleLine = true, isError = !valid, modifier = Modifier.fillMaxWidth(),
                supportingText = { if (!valid) Text(if (duplicate) appText("같은 이름이 이미 있습니다: {0}", name) else appText("올바른 파일 이름을 입력해 주세요.")) })
        } },
        confirmButton = { TextButton(enabled = valid, onClick = { state.answer(request, name) }) { Text(appText("저장")) } },
        dismissButton = { TextButton(onClick = { state.answer(request, null) }) { Text(appText("취소")) } })
}

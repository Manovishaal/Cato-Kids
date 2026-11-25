package com.catokids.app.game

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.catokids.app.core.AppContainer
import com.catokids.app.data.model.Lesson
import com.catokids.app.ui.components.CatoButton
import com.catokids.app.ui.components.LoadingBlock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

data class EngineResult(val score: Int, val correct: Int, val total: Int, val stars: Int, val seconds: Int)

/** Clamp process-boundary values and use the same retry scoring as the curriculum reports. */
fun engineResult(total: Int, misses: Int, firstTry: Int, seconds: Int): EngineResult {
    require(total > 0)
    val score = (total * 4 - misses.coerceIn(0, total * 2)) * 25 / total
    return EngineResult(score, firstTry.coerceIn(0, total), total, when { score >= 90 -> 3; score >= 70 -> 2; else -> 1 }, seconds.coerceIn(0, 86400))
}

@Composable
fun GodotLessonLauncher(lesson: Lesson, container: AppContainer, onFinished: (EngineResult) -> Unit, onExit: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var launched by rememberSaveable(lesson.id) { mutableStateOf(false) }
    val sessionId = rememberSaveable(lesson.id) { java.util.UUID.randomUUID().toString() }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val latestFinished by rememberUpdatedState(onFinished)
    val latestExit by rememberUpdatedState(onExit)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) latestExit()
        else {
            val data = result.data
            val value = engineResult(lesson.roundCount, data?.getIntExtra("misses", 0) ?: 0,
                data?.getIntExtra("first_try", 0) ?: 0, data?.getIntExtra("seconds", 0) ?: 0)
            saving = true
            scope.launch {
                container.auth.profile.value?.id?.let { id ->
                    container.progress.recordResult(id, lesson.id, value.stars, value.score, value.correct, value.total, value.seconds)
                }
                latestFinished(value)
            }
        }
    }
    LaunchedEffect(lesson.id, launched) {
        if (!launched) {
            launched = true
            container.speech.stop()
            val manager = context.getSystemService(android.app.ActivityManager::class.java)
            val engineProcess = "${context.packageName}:lkg_game"
            fun engineRunning() = manager.runningAppProcesses.orEmpty().any { it.processName == engineProcess }
            suspend fun waitForEngineExit(maxMs: Long) {
                var waited = 0L
                while (engineRunning() && waited < maxMs) { delay(50); waited += 50 }
            }
            // A cold start can find an engine process left over from an earlier session that
            // takes a moment to die, so wait generously and try once more before giving up.
            for (attempt in 1..2) {
                val outcome = runCatching {
                    // A previous Godot Activity finishes in its own process. Wait for that
                    // process to exit before opening another native engine instance.
                    waitForEngineExit(800)
                    // An interrupted host/test process can leave an orphaned renderer. Only
                    // our own isolated engine process may be replaced; never another app.
                    manager.runningAppProcesses.orEmpty()
                        .filter { it.processName == engineProcess && it.uid == android.os.Process.myUid() }
                        .forEach { android.os.Process.killProcess(it.pid) }
                    waitForEngineExit(3000)
                    check(!engineRunning()) { "Old game process $engineProcess is still running" }
                    launcher.launch(Intent(context, GodotGameActivity::class.java)
                        .putExtra("lesson_id", lesson.id).putExtra("session_id", sessionId).putExtra("sound_on", container.preferences.soundOn.first()))
                }
                if (outcome.isSuccess) break
                android.util.Log.w("CatoGame", "Game launch attempt $attempt failed", outcome.exceptionOrNull())
                if (attempt == 2) error = "The game could not start. Please try again." else delay(500)
            }
        }
    }
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (error == null) LoadingBlock(label = if (saving) "Saving your adventure…" else "Opening your adventure…")
        else { Text(error.orEmpty()); CatoButton(text = "Try again", onClick = { error = null; launched = false }); CatoButton(text = "Back", onClick = onExit) }
    }
}

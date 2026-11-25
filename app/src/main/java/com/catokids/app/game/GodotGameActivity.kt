package com.catokids.app.game

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.catokids.app.BuildConfig
import com.catokids.app.core.SpeechEngine
import com.catokids.app.data.curriculum.CatoCurriculum
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.godotengine.godot.Godot
import org.godotengine.godot.GodotActivity
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.UsedByGodot

/** A dedicated process keeps Godot's native lifecycle isolated from the learning app. */
class GodotGameActivity : GodotActivity() {
    private lateinit var speech: SpeechEngine
    private var returned = false

    override fun onCreate(savedInstanceState: Bundle?) {
        speech = SpeechEngine(this).apply { setEnabled(intent.getBooleanExtra("sound_on", true)) }
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun getCommandLine(): MutableList<String> = super.getCommandLine().toMutableList().apply {
        addAll(listOf("--main-pack", "res://lkg_game.pck", "--rendering-method", "gl_compatibility"))
    }

    override fun getHostPlugins(engine: Godot): Set<GodotPlugin> = setOf(CatoGamePlugin(engine, this))

    fun lessonJson(): String {
        val id = intent.getStringExtra("lesson_id")
        val lesson = CatoCurriculum.lesson(id.orEmpty()) ?: return "{}"
        return Json.encodeToString(lesson)
    }

    fun say(text: String) = runOnUiThread { speech.speak(text.take(700)) }

    fun returnToApp(misses: Int, firstTry: Int, seconds: Int, completed: Boolean) = runOnUiThread {
        if (returned) return@runOnUiThread
        returned = true
        speech.stop()
        if (completed) setResult(Activity.RESULT_OK, Intent()
            .putExtra("misses", misses).putExtra("first_try", firstTry).putExtra("seconds", seconds))
        else setResult(Activity.RESULT_CANCELED)
        finish()
    }

    override fun onGodotForceQuit(instance: Godot) { returnToApp(0, 0, 0, false) }

    override fun onPause() {
        speech.stop()
        super.onPause()
    }

    override fun onDestroy() {
        speech.shutdown()
        super.onDestroy()
        // Godot supports one engine instance per process. Tear down this isolated process
        // after Android has delivered the Activity result; a replay boots a fresh engine.
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ android.os.Process.killProcess(android.os.Process.myPid()) }, 400)
    }
}

class CatoGamePlugin(engine: Godot, private val host: GodotGameActivity) : GodotPlugin(engine) {
    override fun getPluginName() = "CatoGame"
    @UsedByGodot fun lesson_json(): String = host.lessonJson()
    @UsedByGodot fun speak(text: String) { host.say(text) }
    @UsedByGodot fun finish_lesson(misses: Int, firstTry: Int, seconds: Int) { host.returnToApp(misses, firstTry, seconds, true) }
    @UsedByGodot fun exit_game() { host.returnToApp(0, 0, 0, false) }
    @UsedByGodot fun sound_enabled(): Boolean = host.intent.getBooleanExtra("sound_on", true)
    @UsedByGodot fun session_id(): String = host.intent.getStringExtra("session_id").orEmpty().replace(Regex("[^A-Za-z0-9_-]"), "")
    @UsedByGodot fun is_debug(): Boolean = BuildConfig.DEBUG
}

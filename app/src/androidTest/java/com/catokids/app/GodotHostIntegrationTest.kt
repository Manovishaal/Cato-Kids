package com.catokids.app

import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.test.platform.app.InstrumentationRegistry
import com.catokids.app.data.model.Grade
import com.catokids.app.data.model.Role
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Full Android -> Godot -> ActivityResult -> offline progress, using actual touch events. */
class GodotHostIntegrationTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val automation get() = instrumentation.uiAutomation

    @Test fun clock_adventure_returns_progress_and_replay_can_exit() = runBlocking {
        assumeTrue("Run this QA profile only on an emulator", Build.HARDWARE.contains("ranchu") || Build.HARDWARE.contains("goldfish"))
        val container = (context.applicationContext as CatoKidsApplication).container
        val profile = container.auth.startDemo(Role.STUDENT, "Godot QA", Grade.LKG)
        val lessonId = "lkg_number_land_time"
        val previous = container.progress.snapshot(profile.id).firstOrNull { it.lessonId == lessonId }?.attempts ?: 0
        launch(lessonId)
        val bootDeadline = SystemClock.uptimeMillis() + 16000
        var ready = false
        while (!ready && SystemClock.uptimeMillis() < bootDeadline) {
            SystemClock.sleep(300)
            val frame = automation.takeScreenshot()
            ready = frame != null && frame.width > frame.height
            frame?.recycle()
        }
        SystemClock.sleep(2500)
        val screenshot = requireNotNull(automation.takeScreenshot())
        assertTrue("Engine should be landscape", screenshot.width > screenshot.height)
        val scale = screenshot.height / 720f
        val offsetX = (screenshot.width - 1280 * scale) / 2
        screenshot.recycle()
        fun x(value: Float) = offsetX + value * scale
        fun y(value: Float) = value * scale
        com.catokids.app.data.curriculum.CatoCurriculum.lesson(lessonId)!!.content.rounds.map { it.count }.forEach { hour ->
            val angle = hour * PI / 6 - PI / 2
            swipe(x(715f), y(350f), x(715 + cos(angle).toFloat() * 135), y(350 + sin(angle).toFloat() * 135))
            SystemClock.sleep(2200)
        }
        tap(x(640f), y(510f))
        var attempts = previous
        val deadline = SystemClock.uptimeMillis() + 10000
        while (attempts == previous && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(200)
            attempts = container.progress.snapshot(profile.id).firstOrNull { it.lessonId == lessonId }?.attempts ?: previous
        }
        assertEquals("A completed engine game must be saved exactly once", previous + 1, attempts)
        val saved = container.progress.snapshot(profile.id).first { it.lessonId == lessonId }
        assertEquals(100, saved.bestScore)
        assertEquals(3, saved.stars)
        assertTrue(saved.completed)
        SystemClock.sleep(1000)
        launch(lessonId)
        SystemClock.sleep(4500)
        automation.injectInputEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK), true)
        automation.injectInputEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK), true)
        SystemClock.sleep(1800)
        assertEquals("Leaving a replay must not award another attempt", attempts,
            container.progress.snapshot(profile.id).first { it.lessonId == lessonId }.attempts)
    }

    private fun launch(id: String) {
        context.startActivity(Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            .putExtra("open_lesson", id))
    }

    private fun tap(x: Float, y: Float) = swipe(x, y, x, y)

    private fun swipe(x1: Float, y1: Float, x2: Float, y2: Float) {
        // Android's input tool supplies the proper finger/tool properties expected by
        // the engine, unlike a bare MotionEvent with TOOL_TYPE_UNKNOWN.
        val command = "input touchscreen swipe ${x1.toInt()} ${y1.toInt()} ${x2.toInt()} ${y2.toInt()} 500"
        automation.executeShellCommand(command).use { descriptor ->
            java.io.FileInputStream(descriptor.fileDescriptor).use { it.readBytes() }
        }
    }
}

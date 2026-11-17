package com.catokids.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.catokids.app.ui.navigation.CatoApp
import com.catokids.app.ui.theme.CatoKidsTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as CatoKidsApplication).container

        // Debug builds only: `adb shell am start ... --es open_lesson <lesson id>` jumps
        // straight into a lesson, so new games can be tested without unlocking the path.
        val openLesson = if (BuildConfig.DEBUG) intent?.getStringExtra("open_lesson") else null
        // Local engine QA; release builds ignore this extra.
        if (BuildConfig.DEBUG) intent?.getStringExtra("godot_lesson")?.let { id ->
            if (com.catokids.app.data.curriculum.CatoCurriculum.lesson(id)?.grade == com.catokids.app.data.model.Grade.LKG) {
                startActivity(android.content.Intent(this, com.catokids.app.game.GodotGameActivity::class.java)
                    .putExtra("lesson_id", id).putExtra("session_id", java.util.UUID.randomUUID().toString())
                    .putExtra("sound_on", false))
            }
        }

        setContent {
            val profile by container.auth.profile.collectAsState()
            CatoKidsTheme(role = profile?.role) {
                CatoApp(container, debugOpenLesson = openLesson)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        (application as? CatoKidsApplication)?.container?.speech?.shutdown()
    }
}

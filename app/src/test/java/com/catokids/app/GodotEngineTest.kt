package com.catokids.app

import com.catokids.app.data.curriculum.CatoCurriculum
import com.catokids.app.data.model.Grade
import com.catokids.app.game.engineResult
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class GodotEngineTest {
    @Test fun `every traced glyph has a playable firefly trail`() {
        val masks = Json.parseToJsonElement(File("../game/lkg/trace_masks.json").readText()).jsonObject
        CatoCurriculum.forGrade(Grade.LKG).flatMap { it.content.rounds }
            .filter { it.lkg?.action == com.catokids.app.data.model.LkgAction.TRACE }
            .forEach { assertTrue("Missing firefly trail for ${it.glyph}", masks.containsKey(it.glyph)) }
    }
    @Test fun `engine result clamps process boundary values`() {
        assertEquals(100, engineResult(4, -10, 99, -1).score)
        assertEquals(4, engineResult(4, -10, 99, -1).correct)
        assertEquals(0, engineResult(4, -10, 99, -1).seconds)
        assertEquals(50, engineResult(4, 100, -4, Int.MAX_VALUE).score)
        assertEquals(1, engineResult(4, 100, -4, Int.MAX_VALUE).stars)
        assertEquals(86400, engineResult(4, 100, -4, Int.MAX_VALUE).seconds)
    }

    @Test fun `export real curriculum for the Godot scene tests`() {
        val lessons = CatoCurriculum.forGrade(Grade.LKG)
        assertEquals(88, lessons.size)
        assertTrue(lessons.all { it.content.rounds.all { r -> r.lkg != null } })
        val target = File("build/reports/godot-lessons.json")
        target.parentFile.mkdirs()
        target.writeText(Json.encodeToString(lessons))
    }
}

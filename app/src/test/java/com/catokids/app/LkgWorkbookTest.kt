package com.catokids.app

import com.catokids.app.data.curriculum.CatoCurriculum
import com.catokids.app.data.model.*
import com.catokids.app.ui.games.GameUiState
import com.catokids.app.ui.student.StudentUiState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class LkgWorkbookTest {
    private val lessons = CatoCurriculum.forGrade(Grade.LKG)
    private val sizes = mapOf("DAG4HA3c4Vo" to 102, "DAG4aNqAX5Q" to 41, "DAG4xcntoyA" to 90, "DAG44Kct39A" to 75)

    @Test fun `four source books have valid references in increasing page order`() {
        val books = lessons.groupBy { it.content.workbook?.designId }
        assertEquals(sizes.keys, books.keys)
        books.forEach { (id, chapters) ->
            val refs = chapters.map { it.content.workbook!! }
            refs.forEach { assertTrue(it.firstPage in 1..sizes.getValue(id!!)); assertTrue(it.lastPage in it.firstPage..sizes.getValue(id)) }
            assertEquals("Pages must follow the actual book", refs.map { it.firstPage }.sorted(), refs.map { it.firstPage })
            assertEquals("Lesson order must be unique", chapters.size, chapters.map { it.order }.distinct().size)
        }
    }

    @Test fun `reading comes before a separate written book with the complete stroke sequence`() {
        val letters = CatoCurriculum.forGradeAndSubject(Grade.LKG, SubjectId.LETTER_LAND)
        val written = letters.filter { it.content.workbook!!.designId == "DAG4aNqAX5Q" }
        assertEquals("strokes", written.first().id.substringAfter("letter_land_"))
        val glyphs = written.filter { it.id.substringAfter("letter_land_").startsWith("write_") && !it.id.endsWith("write_words") }
            .flatMap { it.content.rounds }.map { it.glyph }
        val expected = "LITJFVWXZCODAGQENMHUYBPKRS".flatMap { listOf(it.toString(), it.lowercaseChar().toString()) }
        assertEquals(expected, glyphs)
        assertTrue(letters.takeWhile { it.content.workbook!!.designId == "DAG4HA3c4Vo" }.size >= 20)
        assertFalse("Written book must open independently", StudentUiState().isLocked(written.first()))
    }

    @Test fun `all chapters have spoken instructions and varied playable round data`() {
        assertEquals("Activities must have individual identities", lessons.size, lessons.map { it.content.activity }.distinct().size)
        val actions = mutableSetOf<LkgAction>()
        lessons.forEach { lesson ->
            assertTrue(lesson.content.activity.isNotBlank())
            lesson.content.rounds.forEach { r ->
                val t = requireNotNull(r.lkg) { lesson.id }
                actions.add(t.action)
                assertFalse("${lesson.id}/${r.id} needs voice guidance", r.speak.isNullOrBlank())
                assertTrue("${lesson.id}/${r.id} needs interaction guidance", t.instruction.isNotBlank())
                when (t.action) {
                    LkgAction.PICK -> { assertEquals(1, r.options.count { it.correct }); assertTrue(r.options.size in 2..4) }
                    LkgAction.HUNT -> { assertTrue(r.options.any { it.correct }); assertTrue(r.options.any { !it.correct }) }
                    LkgAction.MEMORY -> { assertTrue(r.options.size in 2..4); assertEquals(r.options.size, r.options.map { it.label }.distinct().size) }
                    LkgAction.CONNECT -> { assertTrue(r.pairs.size in 2..4); assertEquals(r.pairs.size, r.pairs.map { it.left }.distinct().size); assertEquals(r.pairs.size, r.pairs.map { it.right }.distinct().size) }
                    LkgAction.SORT -> { assertTrue(r.buckets.size in 2..4); assertTrue(r.items.all { it.bucket in r.buckets }); assertEquals(r.items.size, r.items.map { it.label }.distinct().size) }
                    LkgAction.ORDER, LkgAction.SENTENCE, LkgAction.WORD, LkgAction.PATH -> assertTrue(t.sequence.size in 2..7 && t.sequence.all { it.isNotBlank() })
                    LkgAction.TRACE -> assertTrue(r.glyph.isNotBlank())
                    LkgAction.MAKE_SET -> assertTrue(t.amount in 0..20 && t.otherAmount in 0..20 && r.emoji.isNotBlank())
                    LkgAction.TENS -> assertTrue(t.amount in 10..50)
                    LkgAction.CLOCK -> assertTrue(t.amount in 1..12)
                    LkgAction.POSITION -> assertTrue(t.rule in listOf("in", "on", "under"))
                    LkgAction.COMPARE -> { assertTrue(t.amount != t.otherAmount); assertTrue(t.rule in listOf("size", "height", "length", "weight")) }
                    LkgAction.COLOUR -> assertTrue(t.rule in listOf("Red", "Blue", "Yellow", "Green", "Orange", "Purple", "Pink", "Brown", "Black"))
                }
            }
        }
        assertEquals(LkgAction.entries.toSet(), actions)
    }

    @Test fun `LKG covers later number and EVS chapters in textbook order`() {
        fun ids(s: SubjectId) = CatoCurriculum.forGradeAndSubject(Grade.LKG, s).map { it.id.substringAfter("_${s.wire}_") }
        fun before(s: SubjectId, vararg names: String) {
            val actual = ids(s); val positions = names.map { actual.indexOf(it) }
            assertTrue("Missing chapter in $s: $positions", positions.all { it >= 0 })
            assertEquals(positions.sorted(), positions)
        }
        before(SubjectId.NUMBER_LAND, "big_small", "full_empty", "tall_short", "long_short", "heavy_light", "colours", "shapes2", "numbers_1_5", "numbers_6_9", "zero", "ten", "teens", "numbers_21_50", "add_intro", "days", "months", "time")
        before(SubjectId.KNOW_MY_WORLD, "my_family", "my_body", "my_home", "my_school", "senses", "daily_routine", "fruits", "vegetables", "trees", "plant_types", "animals", "animal_gifts", "animal_sounds", "animal_homes", "young_ones", "insects", "reptiles", "national_symbols", "helpers", "transport", "town", "body_rhymes")
        val numeric = lessons.flatMap { it.content.rounds }.mapNotNull { it.lkg }
        assertTrue(numeric.any { it.action == LkgAction.MAKE_SET && it.amount == 0 && it.otherAmount > 0 })
        assertTrue(numeric.any { it.action == LkgAction.TENS && it.amount == 50 })
    }

    @Test fun `new lessons round trip and older lesson JSON still loads`() {
        lessons.forEach { assertEquals(it, Json.decodeFromString<Lesson>(Json.encodeToString(it))) }
        val old = Json.decodeFromString<GameRound>("""{"id":"old","glyph":"A"}""")
        assertNull(old.lkg)
    }

    @Test fun `LKG retries affect score without preventing completion`() {
        val lesson = lessons.first().let { it.copy(content = it.content.copy(rounds = it.content.rounds.take(1))) }
        assertEquals(100, GameUiState(lesson = lesson, correct = 1, firstTry = 1).score)
        assertEquals(75, GameUiState(lesson = lesson, correct = 1, misses = 1).score)
        assertEquals(50, GameUiState(lesson = lesson, correct = 1, misses = 30).score)
        assertEquals(1, GameUiState(lesson = lesson, correct = 1, misses = 30).stars)
    }
}

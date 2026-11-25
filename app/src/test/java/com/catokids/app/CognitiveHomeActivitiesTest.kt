package com.catokids.app

import com.catokids.app.data.local.ActivityLibrary
import com.catokids.app.data.local.CognitiveHomeActivities
import com.catokids.app.data.local.FineMotorHomeActivities
import com.catokids.app.data.local.GrossMotorHomeActivities
import com.catokids.app.data.local.SocialEmotionalHomeActivities
import com.catokids.app.data.model.DevelopmentalDomain
import com.catokids.app.data.model.Grade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CognitiveHomeActivitiesTest {

    private val home = CognitiveHomeActivities.all + FineMotorHomeActivities.all + GrossMotorHomeActivities.all +
        SocialEmotionalHomeActivities.all

    @Test
    fun `social and emotional has 100 at-home activities per class across its two skill areas`() {
        val sel = SocialEmotionalHomeActivities.all
        val areas = setOf(DevelopmentalDomain.SOCIAL_SKILLS, DevelopmentalDomain.EMOTIONAL_SKILLS)
        listOf(Grade.PREKG, Grade.LKG, Grade.UKG).forEach { grade ->
            val forGrade = sel.filter { it.grade == grade }
            assertEquals("$grade", 100, forGrade.size)
            areas.forEach { d -> assertTrue("$grade has no $d", forGrade.any { it.domain == d }) }
        }
        assertTrue(sel.all { it.atHome && it.domain in areas })
        assertEquals("ids are unique", sel.size, sel.map { it.id }.toSet().size)
    }

    @Test
    fun `there are 100 at-home activities per class for cognitive and motor skills`() {
        mapOf(
            DevelopmentalDomain.COGNITIVE_DEVELOPMENT to CognitiveHomeActivities.all,
            DevelopmentalDomain.FINE_MOTOR to FineMotorHomeActivities.all,
            DevelopmentalDomain.GROSS_MOTOR to GrossMotorHomeActivities.all,
        ).forEach { (domain, list) ->
            listOf(Grade.PREKG, Grade.LKG, Grade.UKG).forEach { grade ->
                assertEquals("$domain $grade", 100, list.count { it.grade == grade })
            }
            assertTrue("$domain", list.all { it.atHome && it.domain == domain })
        }
    }

    @Test
    fun `home activities are in the teacher library and complete`() {
        val libraryIds = ActivityLibrary.all.map { it.id }.toSet()
        home.forEach { a ->
            assertTrue("${a.id} not in library", a.id in libraryIds)
            assertTrue("${a.id} title", a.title.isNotBlank())
            assertTrue("${a.id} objective", a.objective.isNotBlank())
            assertTrue("${a.id} instructions", a.instructions.length > 30)
            assertTrue("${a.id} materials", a.materials.isNotEmpty())
        }
    }

    @Test
    fun `every home activity is a 40-minute plan with timed steps`() {
        home.forEach { a ->
            assertEquals("${a.id} length", 40, a.durationMinutes)
            assertEquals("${a.id} steps", 5, a.steps.size)
            assertEquals("${a.id} step minutes add up", a.durationMinutes, a.steps.sumOf { it.minutes })
            a.steps.forEach { assertTrue("${a.id} ${it.label} is empty", it.label.isNotBlank() && it.text.length > 15) }
            // The extension steps must be real extra play, not the core game repeated.
            val texts = a.steps.map { it.text }
            assertEquals("${a.id} repeats a step", texts.size, texts.distinct().size)
        }
    }

    @Test
    fun `titles do not repeat within a class`() {
        home.groupBy { it.domain to it.grade }.forEach { (grade, list) ->
            val dupes = list.groupBy { it.title.lowercase() }.filter { it.value.size > 1 }.keys
            assertTrue("$grade duplicate titles: $dupes", dupes.isEmpty())
        }
    }
}

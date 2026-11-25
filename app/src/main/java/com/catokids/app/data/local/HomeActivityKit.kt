package com.catokids.app.data.local

import com.catokids.app.data.model.ActivityType
import com.catokids.app.data.model.DevelopmentalDomain
import com.catokids.app.data.model.Grade
import com.catokids.app.data.model.LibraryActivity
import com.catokids.app.data.model.TimedStep

/**
 * One at-home homework activity before it is turned into a 40-minute [LibraryActivity]:
 * the title, what it builds, the core game, materials ("a|b"), a harder version, and a
 * twist the child leads.
 */
internal class HomeRow(
    val title: String,
    val objective: String,
    val play: String,
    val materials: String,
    val levelUp: String,
    val yourTurn: String,
    val type: ActivityType,
    /** Overrides the list's skill area, for lists that span two (social and emotional). */
    val domain: DevelopmentalDomain? = null,
)

internal fun home(
    title: String, objective: String, play: String, materials: String, levelUp: String, yourTurn: String,
    type: ActivityType = ActivityType.SCREEN_FREE, domain: DevelopmentalDomain? = null,
) = HomeRow(title, objective, play, materials, levelUp, yourTurn, type, domain)

/**
 * Turns [HomeRow]s into homework activities that are each a 40-minute session in five
 * timed steps: 5 min get ready · 10 min play · 10 min level up · 10 min the child leads ·
 * 5 min talk and tidy. "Level up" and "Your turn" are written per activity; the first and
 * last steps are built from its materials and objective.
 */
internal object HomeActivityKit {

    const val SESSION_MINUTES = 40

    private const val PREKG_SAFETY = " Stay close by throughout, and keep small items away from little mouths."

    /** Ids come from list order ("<prefix>-prekg-001"), so only ever append new rows. */
    fun build(domain: DevelopmentalDomain, idPrefix: String, grade: Grade, rows: List<HomeRow>): List<LibraryActivity> =
        rows.mapIndexed { i, row ->
            val materials = row.materials.split('|').map { it.trim() }.filter { it.isNotEmpty() }
            val plan = steps(grade, row, materials)
            LibraryActivity(
                id = "$idPrefix-${grade.name.lowercase()}-${(i + 1).toString().padStart(3, '0')}",
                title = row.title,
                domain = row.domain ?: domain,
                grade = grade,
                activityType = row.type,
                objective = row.objective,
                instructions = row.play,
                materials = materials,
                durationMinutes = plan.sumOf { it.minutes },
                pointsReward = 10,
                atHome = true,
                steps = plan,
            )
        }

    private fun steps(grade: Grade, row: HomeRow, materials: List<String>): List<TimedStep> {
        val gather = if (materials.isEmpty() || materials == listOf("None needed")) "Clear a little space to play."
            else "Gather together: ${materials.joinToString(", ") { m ->
                // "Basket of socks" reads mid-sentence as "basket of socks"; leave "A–E", "₹1" etc. alone.
                if (m.length > 1 && m[0].isUpperCase() && m[1].isLowerCase()) m.replaceFirstChar { it.lowercase() } else m
            }}."
        val skill = row.objective.removePrefix("Builds ").trimEnd('.')
        return listOf(
            TimedStep(5, "Get ready", "$gather Tell your child in one sentence what you will play today." +
                if (grade == Grade.PREKG) PREKG_SAFETY else ""),
            TimedStep(10, "Play", row.play),
            TimedStep(10, "Level up", "${row.levelUp} Play several rounds, making it a little harder each time."),
            TimedStep(10, "Your turn", row.yourTurn +
                if (row.yourTurn.contains("swap", ignoreCase = true)) " Let them be the expert." else " Swap roles a few times and let them be the expert."),
            TimedStep(5, "Talk and tidy", "Ask what was easy and what was tricky, and praise the effort, not just the answers. " +
                "Today's skill: $skill. Then tidy up together, sorting things back where they belong."),
        )
    }
}

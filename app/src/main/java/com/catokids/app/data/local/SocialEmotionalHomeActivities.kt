package com.catokids.app.data.local

import com.catokids.app.data.model.ActivityType
import com.catokids.app.data.model.DevelopmentalDomain.EMOTIONAL_SKILLS
import com.catokids.app.data.model.DevelopmentalDomain.SOCIAL_SKILLS
import com.catokids.app.data.model.Grade
import com.catokids.app.data.model.LibraryActivity

/**
 * Social and emotional homework: 100 at-home family activities per class, each a 40-minute
 * timed plan (see [HomeActivityKit]). Each row goes to the skill area it fits best:
 * feelings, calming down and confidence to Emotional Skills ([em]); turn-taking, sharing,
 * kindness and teamwork to Social Skills ([so]).
 *
 *  - [SocialEmotionalPreKg]: naming feelings, calming down, early turn-taking, helping.
 *  - [SocialEmotionalLkg]: sharing, empathy, self-regulation, manners and friendship.
 *  - [SocialEmotionalUkg]: solving conflicts, teamwork, confidence and responsibility.
 *
 * Ids are generated from list order ("sel-home-prekg-001"), so only ever append new rows.
 */
internal object SocialEmotionalHomeActivities {

    val all: List<LibraryActivity> by lazy {
        build(Grade.PREKG, SocialEmotionalPreKg.rows()) +
            build(Grade.LKG, SocialEmotionalLkg.rows()) +
            build(Grade.UKG, SocialEmotionalUkg.rows())
    }

    // The list-level domain is a fallback; every row sets its own through em() or so().
    private fun build(grade: Grade, rows: List<HomeRow>) = HomeActivityKit.build(EMOTIONAL_SKILLS, "sel-home", grade, rows)
}

/** An Emotional Skills row: feelings, calming down, self-control, confidence. */
internal fun em(title: String, objective: String, play: String, materials: String, levelUp: String, yourTurn: String,
                type: ActivityType = ActivityType.SCREEN_FREE) =
    home(title, objective, play, materials, levelUp, yourTurn, type, EMOTIONAL_SKILLS)

/** A Social Skills row: turn-taking, sharing, kindness, manners, teamwork. */
internal fun so(title: String, objective: String, play: String, materials: String, levelUp: String, yourTurn: String,
                type: ActivityType = ActivityType.SCREEN_FREE) =
    home(title, objective, play, materials, levelUp, yourTurn, type, SOCIAL_SKILLS)

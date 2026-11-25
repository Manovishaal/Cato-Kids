package com.catokids.app.data.local

import com.catokids.app.data.model.ActivityType
import com.catokids.app.data.model.DevelopmentalDomain.GROSS_MOTOR
import com.catokids.app.data.model.Grade
import com.catokids.app.data.model.LibraryActivity

/**
 * Gross Motor homework: 100 at-home activities per class, each a 40-minute timed plan
 * (see [HomeActivityKit]). Adapted from playground and group versions so a family can do
 * them at home, on a balcony or terrace, or at a park, with everyday things:
 *
 *  - [GrossMotorPreKg]: walking, running, jumping, animal moves, low balance, big-ball play.
 *  - [GrossMotorLkg]: hopping, galloping, longer balance, bounce-catch, family movement games.
 *  - [GrossMotorUkg]: skipping, agility, core strength, sports skills, endurance.
 *
 * Ids are generated from list order ("gross-home-prekg-001"), so only ever append new rows.
 */
internal object GrossMotorHomeActivities {

    val all: List<LibraryActivity> by lazy {
        build(Grade.PREKG, GrossMotorPreKg.rows()) +
            build(Grade.LKG, GrossMotorLkg.rows()) +
            build(Grade.UKG, GrossMotorUkg.rows())
    }

    private fun build(grade: Grade, rows: List<HomeRow>) = HomeActivityKit.build(GROSS_MOTOR, "gross-home", grade, rows)
}

/** Gross motor rows default to the "Get moving" type. */
internal fun gm(title: String, objective: String, play: String, materials: String, levelUp: String, yourTurn: String,
                type: ActivityType = ActivityType.PHYSICAL) = home(title, objective, play, materials, levelUp, yourTurn, type)

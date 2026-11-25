package com.catokids.app.data.local

import com.catokids.app.data.model.ActivityType
import com.catokids.app.data.model.DevelopmentalDomain.FINE_MOTOR
import com.catokids.app.data.model.Grade
import com.catokids.app.data.model.LibraryActivity

/**
 * Fine Motor homework: 100 at-home activities per class, each a 40-minute timed plan
 * (see [HomeActivityKit]). The rows live in one file per class:
 *
 *  - [FineMotorPreKg]: whole-hand grasp, first pincer grasp, two-handed play, hand strength.
 *  - [FineMotorLkg]: moving towards a tripod grip, snipping and straight cutting, threading, first strokes.
 *  - [FineMotorUkg]: tripod grip and pencil control, curved and shape cutting, sewing, knots, origami.
 *
 * Ids are generated from list order ("fine-home-prekg-001"), so only ever append new rows.
 */
internal object FineMotorHomeActivities {

    val all: List<LibraryActivity> by lazy {
        build(Grade.PREKG, FineMotorPreKg.rows()) +
            build(Grade.LKG, FineMotorLkg.rows()) +
            build(Grade.UKG, FineMotorUkg.rows())
    }

    private fun build(grade: Grade, rows: List<HomeRow>) = HomeActivityKit.build(FINE_MOTOR, "fine-home", grade, rows)
}

/** Fine motor rows default to the Craft type. */
internal fun fm(title: String, objective: String, play: String, materials: String, levelUp: String, yourTurn: String,
                type: ActivityType = ActivityType.CRAFT) = home(title, objective, play, materials, levelUp, yourTurn, type)

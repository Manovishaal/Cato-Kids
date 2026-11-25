package com.catokids.app.data.model

import kotlinx.serialization.Serializable

/** References are Canva page indices, including the opening personalisation page. */
@Serializable
data class WorkbookRef(val designId: String, val title: String, val firstPage: Int, val lastPage: Int)

@Serializable
enum class LkgAction {
    PICK, HUNT, MEMORY, CONNECT, SORT, ORDER, SENTENCE, WORD,
    TRACE, MAKE_SET, TENS, CLOCK, POSITION, COMPARE, COLOUR, PATH,
}

@Serializable
data class LkgTask(
    val action: LkgAction,
    /** Unshuffled target order. Display choices are shuffled in the game. */
    val sequence: List<String> = emptyList(),
    val instruction: String = "",
    /** For position, comparison, colour and path games; authored values, not parsed prose. */
    val rule: String = "",
    val amount: Int = 0,
    val otherAmount: Int = 0,
)

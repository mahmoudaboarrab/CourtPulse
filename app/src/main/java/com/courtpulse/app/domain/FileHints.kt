package com.courtpulse.app.domain

/**
 * Step-by-step hints that lead the user to the files (pure, unit-tested):
 * first the receipt images in Download, then the fact that the data file is NOT next to them,
 * then where it really is (Documents), then how to edit or delete it.
 */
enum class HintStep { SAVE_FIRST, IMAGES_LOCATION, DATA_NOT_WITH_IMAGES, CREATE_DATA, DATA_LOCATION, HOW_TO_EDIT }

/** Something the last check found; shown once until the user dismisses it. Order = priority. */
enum class FileEvent { DATA_CORRUPT, DATA_DELETED, READ_FAILED, DATA_IMPORTED, DATA_RENAMED, IMAGES_DELETED, IMAGES_EDITED, SAVE_INTERRUPTED }

data class HintInput(val imagesFound: Int, val dataFound: Boolean, val progress: Int)

/** Result of one check of the files (app start / resume / "check now"). */
data class CheckReport(
    /** null = no data file is tracked. */
    val dataStatus: FileStatus? = null,
    val dataCorrupt: Boolean = false,
    val dataReadFailed: Boolean = false,
    val imported: Boolean = false,
    val imagesDeleted: Int = 0,
    val imagesEdited: Int = 0,
    val pendingCleaned: Int = 0,
)

object FileHints {
    /** The steps that make sense now; the image steps need at least one receipt image. */
    fun steps(input: HintInput): List<HintStep> = when {
        input.imagesFound == 0 && !input.dataFound -> listOf(HintStep.SAVE_FIRST)
        input.imagesFound == 0 -> listOf(HintStep.DATA_LOCATION, HintStep.HOW_TO_EDIT)
        !input.dataFound -> listOf(HintStep.IMAGES_LOCATION, HintStep.CREATE_DATA)
        else -> listOf(HintStep.IMAGES_LOCATION, HintStep.DATA_NOT_WITH_IMAGES, HintStep.DATA_LOCATION, HintStep.HOW_TO_EDIT)
    }

    private fun index(input: HintInput): Int = input.progress.coerceIn(0, steps(input).lastIndex)

    fun current(input: HintInput): HintStep = steps(input)[index(input)]

    /** 1-based position for "hint 2 of 4". */
    fun position(input: HintInput): Int = index(input) + 1

    fun hasNext(input: HintInput): Boolean = index(input) < steps(input).lastIndex

    /** Progress after "next hint"; stays on the last step. */
    fun next(input: HintInput): Int = (index(input) + 1).coerceAtMost(steps(input).lastIndex)

    fun events(r: CheckReport): List<FileEvent> = buildList {
        if (r.dataCorrupt) add(FileEvent.DATA_CORRUPT)
        if (r.dataStatus == FileStatus.MISSING) add(FileEvent.DATA_DELETED)
        if (r.dataReadFailed) add(FileEvent.READ_FAILED)
        if (r.imported) add(FileEvent.DATA_IMPORTED)
        if (r.dataStatus == FileStatus.RENAMED) add(FileEvent.DATA_RENAMED)
        if (r.imagesDeleted > 0) add(FileEvent.IMAGES_DELETED)
        if (r.imagesEdited > 0) add(FileEvent.IMAGES_EDITED)
        if (r.pendingCleaned > 0) add(FileEvent.SAVE_INTERRUPTED)
    }
}

package com.courtpulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileHintsTest {
    @Test fun nothingSavedYet() {
        val input = HintInput(0, false, 0)
        assertEquals(listOf(HintStep.SAVE_FIRST), FileHints.steps(input))
        assertFalse(FileHints.hasNext(input))
    }

    @Test fun fullPathImagesFirstThenDataElsewhere() {
        assertEquals(
            listOf(HintStep.IMAGES_LOCATION, HintStep.DATA_NOT_WITH_IMAGES, HintStep.DATA_LOCATION, HintStep.HOW_TO_EDIT),
            FileHints.steps(HintInput(2, true, 0)),
        )
    }

    @Test fun progressWalksAndStopsAtLast() {
        var p = 0
        val seen = mutableListOf<HintStep>()
        repeat(6) {
            val input = HintInput(1, true, p)
            seen += FileHints.current(input)
            p = FileHints.next(input)
        }
        assertEquals(HintStep.IMAGES_LOCATION, seen.first())
        assertEquals(HintStep.HOW_TO_EDIT, seen.last())
        assertEquals(4, FileHints.position(HintInput(1, true, 99)))
    }

    @Test fun progressClampedWhenFilesDisappear() {
        // Was on step 4 of 4, then the images were deleted: only 2 steps left, no crash.
        val input = HintInput(0, true, 3)
        assertEquals(HintStep.HOW_TO_EDIT, FileHints.current(input))
        assertEquals(2, FileHints.position(input))
        assertEquals(HintStep.SAVE_FIRST, FileHints.current(HintInput(0, false, -5)))
    }

    @Test fun imagesWithoutDataSuggestsCreatingIt() {
        assertEquals(listOf(HintStep.IMAGES_LOCATION, HintStep.CREATE_DATA), FileHints.steps(HintInput(1, false, 0)))
        assertTrue(FileHints.hasNext(HintInput(1, false, 0)))
    }

    @Test fun eventsInPriorityOrder() {
        val events = FileHints.events(
            CheckReport(FileStatus.MISSING, dataCorrupt = true, imported = true, imagesDeleted = 2, pendingCleaned = 1),
        )
        assertEquals(
            listOf(FileEvent.DATA_CORRUPT, FileEvent.DATA_DELETED, FileEvent.DATA_IMPORTED, FileEvent.IMAGES_DELETED, FileEvent.SAVE_INTERRUPTED),
            events,
        )
        assertTrue(FileHints.events(CheckReport(FileStatus.OK)).isEmpty())
        assertEquals(listOf(FileEvent.DATA_RENAMED), FileHints.events(CheckReport(FileStatus.RENAMED)))
    }
}

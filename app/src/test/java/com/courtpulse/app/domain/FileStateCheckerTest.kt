package com.courtpulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FileStateCheckerTest {
    private val image = TrackedFile(SharedKind.RECEIPT_IMAGE, "content://x/1", "CourtPulse_123456.png", "Download/CourtPulse", 100, 1_000)
    private val data = TrackedFile(SharedKind.DATA_FILE, "content://x/2", "courtpulse_data.json", "Documents/CourtPulse", 50, 2_000, sha256 = "aaa")

    @Test fun deletedFileIsMissing() {
        assertEquals(FileStatus.MISSING, FileStateChecker.status(image, null))
    }

    @Test fun pendingRowIsPending() {
        assertEquals(FileStatus.PENDING, FileStateChecker.status(image, FileMeta(image.name, 0, 0, pending = true)))
    }

    @Test fun sameImageIsOk() {
        assertEquals(FileStatus.OK, FileStateChecker.status(image, FileMeta(image.name, 100, 1_000)))
    }

    @Test fun imageWithOtherSizeOrDateIsModified() {
        assertEquals(FileStatus.MODIFIED, FileStateChecker.status(image, FileMeta(image.name, 101, 1_000)))
        assertEquals(FileStatus.MODIFIED, FileStateChecker.status(image, FileMeta(image.name, 100, 1_001)))
    }

    @Test fun renamedImageIsRenamed() {
        assertEquals(FileStatus.RENAMED, FileStateChecker.status(image, FileMeta("receipt.png", 100, 1_000)))
    }

    @Test fun dataFileContentDecides() {
        // Re-saved by an editor without a change: new date, same hash -> still OK.
        assertEquals(FileStatus.OK, FileStateChecker.status(data, FileMeta(data.name, 50, 9_999), "aaa"))
        assertEquals(FileStatus.MODIFIED, FileStateChecker.status(data, FileMeta(data.name, 50, 2_000), "bbb"))
    }

    @Test fun dataFileRenamedWithSameContent() {
        assertEquals(FileStatus.RENAMED, FileStateChecker.status(data, FileMeta("copy.json", 50, 2_000), "aaa"))
    }

    @Test fun deletedBeatsEverything() {
        assertEquals(FileStatus.MISSING, FileStateChecker.status(data, null, "bbb"))
    }
}

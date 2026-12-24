package com.komugi.workout.data

import org.junit.Assert.*
import org.junit.Test

class RestoreTest {
    private val backup = BackupFile(exercises = listOf(BackupExercise(id = 1, name = "臥推")))

    @Test
    fun largeUnicodeSnapshotsSurviveChunking() {
        val json = "中文訓練🥇 ABC".repeat(180_000)
        val chunks = encodeRestore(json)
        assertTrue(chunks.size > 10)
        assertTrue(chunks.all { it.length <= 256 * 1024 })
        assertEquals(json, decodeRestore(chunks))
    }

    @Test
    fun importedRowsMustHaveTheirParents() {
        assertThrows(IllegalArgumentException::class.java) {
            backup.copy(sets = listOf(BackupSet(1, 5, 1))).requireImportable()
        }
        assertThrows(IllegalArgumentException::class.java) {
            backup.copy(entries = listOf(BackupEntry(1, 3, "臥推"))).requireImportable()
        }
        backup.copy(
            sessions = listOf(BackupSession(3, 20_000)),
            entries = listOf(BackupEntry(5, 3, "臥推")),
            sets = listOf(BackupSet(1, 5, 1))
        ).requireImportable()
    }

    @Test
    fun duplicateRowsCannotSilentlyReplaceOtherRecords() {
        assertThrows(IllegalArgumentException::class.java) {
            backup.copy(exercises = backup.exercises + BackupExercise(2, "臥推")).requireImportable()
        }
        assertThrows(IllegalArgumentException::class.java) {
            backup.copy(sessions = listOf(BackupSession(3, 12), BackupSession(3, 13))).requireImportable()
        }
    }
}

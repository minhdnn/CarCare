package com.example

import com.example.data.model.MaintenanceTodoNote
import com.example.data.model.MaintenanceTodoTrashPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MaintenanceTodoTrashPolicyTest {

    private val dayMs = 86_400_000L

    @Test
    fun purgeExpired_removesNotesInTrashOlderThan30Days_andPreservesActiveNotes() {
        val now = 1_800_000_000_000L
        val oldActive = MaintenanceTodoNote(
            id = "active_old",
            content = "Thay dầu động cơ",
            isDone = false,
            createdAt = now - 90L * dayMs,
            trashedAt = null
        )
        val recentTrash = MaintenanceTodoNote(
            id = "trash_recent",
            content = "Thay lọc gió",
            isDone = true,
            createdAt = now - 40L * dayMs,
            trashedAt = now - 10L * dayMs
        )
        val boundaryExpiredTrash = MaintenanceTodoNote(
            id = "trash_30d",
            content = "Kiểm tra phanh",
            isDone = true,
            createdAt = now - 40L * dayMs,
            trashedAt = now - 30L * dayMs
        )
        val olderExpiredTrash = MaintenanceTodoNote(
            id = "trash_45d",
            content = "Rửa xe",
            isDone = true,
            createdAt = now - 50L * dayMs,
            trashedAt = now - 45L * dayMs
        )

        val kept = MaintenanceTodoTrashPolicy.purgeExpired(
            notes = listOf(oldActive, recentTrash, boundaryExpiredTrash, olderExpiredTrash),
            nowMs = now
        )

        assertEquals(listOf("active_old", "trash_recent"), kept.map { it.id })
        assertFalse(MaintenanceTodoTrashPolicy.isInTrash(oldActive))
        assertTrue(MaintenanceTodoTrashPolicy.isInTrash(recentTrash))
        assertEquals(20, MaintenanceTodoTrashPolicy.remainingDays(recentTrash, nowMs = now))
    }
}

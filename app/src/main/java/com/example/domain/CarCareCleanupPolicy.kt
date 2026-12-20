package com.example.domain

import com.example.data.model.ExpenseCategories
import com.example.data.model.MaintenanceRecord
import java.util.Calendar

object CarCareCleanupPolicy {
    const val TRASH_RETENTION_DAYS: Int = 30
    const val DAY_MS: Long = 24L * 60L * 60L * 1000L
    const val TRASH_RETENTION_MS: Long = TRASH_RETENTION_DAYS * DAY_MS

    /**
     * Records older than 1 calendar month before [nowMs] are eligible for cleanup.
     * Records within the most recent 1 month (>= cutoff) are preserved automatically.
     */
    fun oneMonthCutoffMs(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            add(Calendar.MONTH, -1)
        }
        return cal.timeInMillis
    }

    fun isEligibleForZeroCostCleanup(
        record: MaintenanceRecord,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (record.deletedAt != null) return false
        if (!ExpenseCategories.isCarCareType(record.type)) return false
        if (record.cost > 0.0) return false
        return record.timestamp < oneMonthCutoffMs(nowMs)
    }

    fun findCleanupCandidates(
        records: List<MaintenanceRecord>,
        nowMs: Long = System.currentTimeMillis()
    ): List<MaintenanceRecord> {
        val cutoff = oneMonthCutoffMs(nowMs)
        return records
            .filter { rec ->
                rec.deletedAt == null &&
                    ExpenseCategories.isCarCareType(rec.type) &&
                    rec.cost <= 0.0 &&
                    rec.timestamp < cutoff
            }
            .sortedByDescending { it.timestamp }
    }

    fun isInTrash(record: MaintenanceRecord): Boolean = record.deletedAt != null

    fun isTrashExpired(
        record: MaintenanceRecord,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val deletedAt = record.deletedAt ?: return false
        return (nowMs - deletedAt) >= TRASH_RETENTION_MS
    }

    fun purgeCutoffMs(nowMs: Long = System.currentTimeMillis()): Long =
        nowMs - TRASH_RETENTION_MS

    fun remainingTrashDays(
        record: MaintenanceRecord,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val deletedAt = record.deletedAt ?: return TRASH_RETENTION_DAYS
        val elapsedMs = (nowMs - deletedAt).coerceAtLeast(0L)
        val remainingMs = (TRASH_RETENTION_MS - elapsedMs).coerceAtLeast(0L)
        return ((remainingMs + DAY_MS - 1L) / DAY_MS).toInt().coerceIn(0, TRASH_RETENTION_DAYS)
    }
}

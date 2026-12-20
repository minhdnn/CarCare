package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

data class MaintenanceTodoNote(
    val id: String,
    val vehicleId: Long = 0L,
    val content: String,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val trashedAt: Long? = null
)

object MaintenanceTodoTrashPolicy {
    const val RETENTION_DAYS: Int = 30
    const val RETENTION_MS: Long = 30L * 24L * 60L * 60L * 1000L

    fun isInTrash(note: MaintenanceTodoNote): Boolean =
        note.isDone || note.trashedAt != null

    fun purgeExpired(
        notes: List<MaintenanceTodoNote>,
        nowMs: Long = System.currentTimeMillis()
    ): List<MaintenanceTodoNote> {
        return notes.filterNot { note ->
            if (!isInTrash(note)) {
                false
            } else {
                val anchor = note.trashedAt ?: note.createdAt
                (nowMs - anchor) >= RETENTION_MS
            }
        }
    }

    fun remainingDays(
        note: MaintenanceTodoNote,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val anchor = note.trashedAt ?: note.createdAt
        val elapsedMs = (nowMs - anchor).coerceAtLeast(0L)
        val remainingMs = (RETENTION_MS - elapsedMs).coerceAtLeast(0L)
        val dayMs = 24L * 60L * 60L * 1000L
        return ((remainingMs + dayMs - 1L) / dayMs).toInt().coerceIn(0, RETENTION_DAYS)
    }
}

object MaintenanceTodoSerializer {
    fun serialize(list: List<MaintenanceTodoNote>): String {
        val arr = JSONArray()
        for (note in list) {
            val obj = JSONObject()
            obj.put("id", note.id)
            obj.put("vehicleId", note.vehicleId)
            obj.put("content", note.content)
            obj.put("isDone", note.isDone)
            obj.put("createdAt", note.createdAt)
            note.trashedAt?.let { obj.put("trashedAt", it) }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun deserialize(rawJson: String?): List<MaintenanceTodoNote> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(rawJson)
            val result = mutableListOf<MaintenanceTodoNote>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val content = obj.optString("content", "").trim()
                if (content.isNotEmpty()) {
                    val isDone = obj.optBoolean("isDone", false)
                    val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    val trashedAt = if (obj.has("trashedAt") && !obj.isNull("trashedAt")) {
                        obj.optLong("trashedAt")
                    } else if (isDone) {
                        createdAt
                    } else {
                        null
                    }
                    result.add(
                        MaintenanceTodoNote(
                            id = obj.optString("id", "note_$i"),
                            vehicleId = obj.optLong("vehicleId", 1L),
                            content = content,
                            isDone = isDone,
                            createdAt = createdAt,
                            trashedAt = trashedAt
                        )
                    )
                }
            }
            result
        } catch (e: Exception) {
            runCatching { android.util.Log.w("MaintenanceTodo", "Failed to parse todo notes JSON", e) }
            emptyList()
        }
    }
}

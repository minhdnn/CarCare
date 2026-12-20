package com.example.domain

import com.example.data.model.ExpenseCategories
import com.example.data.model.MaintenanceTaskTemplate

object CarCareOrderHelper {

    private val canonicalSpecOrderByKey: Map<String, Int> =
        ExpenseCategories.carCareSubItems.associate { it.key to it.sortOrder }

    fun sortedForDisplay(tasks: List<MaintenanceTaskTemplate>): List<MaintenanceTaskTemplate> {
        return tasks.sortedWith(compareBy<MaintenanceTaskTemplate> { it.sortOrder }.thenBy { it.id })
    }

    fun normalizeSequentialOrder(tasks: List<MaintenanceTaskTemplate>): List<MaintenanceTaskTemplate> {
        return tasks.mapIndexed { index, task ->
            task.copy(sortOrder = index + 1)
        }
    }

    fun moveTaskByDelta(
        tasks: List<MaintenanceTaskTemplate>,
        taskId: Long,
        delta: Int
    ): List<MaintenanceTaskTemplate> {
        if (delta == 0 || tasks.size < 2) return tasks
        val sorted = sortedForDisplay(tasks).toMutableList()
        val currentIndex = sorted.indexOfFirst { it.id == taskId }
        if (currentIndex == -1) return tasks
        val targetIndex = currentIndex + delta
        if (targetIndex !in sorted.indices) return tasks
        val item = sorted.removeAt(currentIndex)
        sorted.add(targetIndex, item)
        return normalizeSequentialOrder(sorted)
    }

    fun resetToDefaultOrder(tasks: List<MaintenanceTaskTemplate>): List<MaintenanceTaskTemplate> {
        val sorted = tasks.sortedWith(
            compareBy<MaintenanceTaskTemplate> { task ->
                canonicalSpecOrderByKey[CarCareSeeder.canonicalTaskKey(task.title)] ?: Int.MAX_VALUE
            }
                .thenBy { it.sortOrder }
                .thenBy { it.id }
        )
        return normalizeSequentialOrder(sorted)
    }
}

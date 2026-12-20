package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Verification source of a maintenance schedule rule or record.
 */
enum class RuleSourceType(val displayName: String) {
    HONDA_OFFICIAL("Sách HDSD chính thức Honda"),
    DEALER_RECOMMENDED("Khuyến nghị từ Đại lý"),
    ADDITIONAL_ADVISORY("Khuyến nghị bổ sung chuyên gia"),
    USER_CUSTOM("Người dùng tự thiết lập"),
    UNVERIFIED("Chưa xác minh nguồn tài liệu")
}

/**
 * Status of a maintenance task in terms of due date/odo.
 */
enum class DueStatus(val label: String) {
    OVERDUE("Đã quá hạn"),
    DUE_SOON("Sắp đến hạn"),
    DUE("Đã đến hạn"),
    NOT_DUE("Chưa đến hạn"),
    NEEDS_INSPECTION("Cần kiểm tra tình trạng"),
    UNVERIFIED_HISTORY("Cần xác minh lịch sử"),
    UNVERIFIED_INTERVAL("Chưa xác minh chu kỳ áp dụng")
}

/**
 * Intelligent maintenance schedule rule for Honda City RS and other vehicles.
 */
@Entity(
    tableName = "maintenance_schedule_rules",
    indices = [
        Index("vehicleId"),
        Index("itemKey")
    ]
)
data class MaintenanceScheduleRule(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val vehicleId: Long,
    val itemKey: String,                    // e.g. "engine_oil", "cvt_oil", "brake_fluid", "coolant", "spark_plugs", "tires", "battery", etc.
    val title: String,                      // e.g. "Thay dầu động cơ 0W-20"
    val category: String = "SERVICE",       // SERVICE, DIY, REPAIR, INSPECTION
    val intervalKm: Int = 0,                // e.g. 5000 km (0 if none)
    val intervalMonths: Int = 0,            // e.g. 6 months (0 if none)
    val isWhicheverComesFirst: Boolean = true, // Chu kỳ km hoặc thời gian tùy điều kiện nào đến trước
    val lastPerformedAt: Long? = null,      // Timestamp lần làm gần nhất
    val lastPerformedOdo: Int? = null,      // ODO lần làm gần nhất (chính xác)
    val lastPerformedOdoNote: String = "",  // Ghi chú nếu mốc odo chỉ là gần đúng (ví dụ: "Khoảng 50.000 - 55.000 km")
    val importance: String = "HIGH",        // HIGH, MEDIUM, LOW
    val specialConditionNotes: String = "", // Điều kiện vận hành khắc nghiệt nếu có
    val sourceType: RuleSourceType = RuleSourceType.UNVERIFIED,
    val referenceDocument: String = "",     // Tên tài liệu, phiên bản
    val referenceSection: String = "",      // Trang hoặc mục tham chiếu
    val referenceQuote: String = "",        // Trích dẫn nội dung
    val isHistoryVerified: Boolean = false, // Đã xác minh lịch sử thực tế hay chưa
    val isIntervalVerified: Boolean = false,// Đã xác minh chu kỳ áp dụng chính thức hay chưa
    val notes: String = "",                 // Ghi chú và lịch sử điều chỉnh quy tắc
    val sortOrder: Int = 0,
    val linkedRecordId: Long? = null
) {
    private fun startOfDayEpochDays(timestamp: Long): Long {
        val local = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
        val utc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                local.get(java.util.Calendar.YEAR),
                local.get(java.util.Calendar.MONTH),
                local.get(java.util.Calendar.DAY_OF_MONTH),
                0, 0, 0
            )
        }
        return utc.timeInMillis / 86_400_000L
    }

    /**
     * Calculates the due status based on current vehicle odometer and current time.
     */
    fun calculateStatus(currentOdo: Int, currentTime: Long = System.currentTimeMillis()): DueStatus {
        if (!isIntervalVerified) {
            return DueStatus.UNVERIFIED_INTERVAL
        }
        if (!isHistoryVerified && lastPerformedAt == null && lastPerformedOdo == null) {
            return DueStatus.UNVERIFIED_HISTORY
        }

        val kmActive = intervalKm > 0 && lastPerformedOdo != null
        val timeActive = intervalMonths > 0 && lastPerformedAt != null

        var isKmOverdue = false
        var isKmDue = false
        var isKmDueSoon = false

        var isTimeOverdue = false
        var isTimeDue = false
        var isTimeDueSoon = false

        // Check Km condition
        if (kmActive) {
            val nextDueOdo = lastPerformedOdo!! + intervalKm
            val kmRemaining = nextDueOdo - currentOdo
            when {
                kmRemaining < 0 -> {
                    isKmOverdue = true
                    isKmDue = true
                }
                kmRemaining == 0 -> {
                    isKmDue = true
                }
                kmRemaining <= 500 -> { // Sắp đến hạn trong vòng 500km
                    isKmDueSoon = true
                }
            }
        }

        // Check Time condition using exact calendar day comparison
        if (timeActive) {
            val nextDueDate = java.util.Calendar.getInstance().apply {
                timeInMillis = lastPerformedAt!!
                add(java.util.Calendar.MONTH, intervalMonths)
            }.timeInMillis
            val daysRemaining = startOfDayEpochDays(nextDueDate) - startOfDayEpochDays(currentTime)
            when {
                daysRemaining < 0L -> {
                    isTimeOverdue = true
                    isTimeDue = true
                }
                daysRemaining == 0L -> {
                    isTimeDue = true
                }
                daysRemaining <= 15L -> { // Sắp đến hạn trong vòng 15 ngày
                    isTimeDueSoon = true
                }
            }
        }

        if (!kmActive && !timeActive) {
            return DueStatus.NOT_DUE
        }

        return if (isWhicheverComesFirst || !(kmActive && timeActive)) {
            when {
                isKmOverdue || isTimeOverdue -> DueStatus.OVERDUE
                isKmDue || isTimeDue -> DueStatus.DUE
                isKmDueSoon || isTimeDueSoon -> DueStatus.DUE_SOON
                else -> DueStatus.NOT_DUE
            }
        } else {
            when {
                isKmDue && isTimeDue && (isKmOverdue || isTimeOverdue) -> DueStatus.OVERDUE
                isKmDue && isTimeDue -> DueStatus.DUE
                (isKmDue || isKmDueSoon) && (isTimeDue || isTimeDueSoon) -> DueStatus.DUE_SOON
                else -> DueStatus.NOT_DUE
            }
        }
    }

    /**
     * Gets next due ODO without any rounding.
     */
    fun getNextDueOdo(): Int? {
        if (intervalKm <= 0 || lastPerformedOdo == null) return null
        return lastPerformedOdo + intervalKm
    }

    fun calculateNextDueOdo(): Int? = getNextDueOdo()

    /**
     * Gets next due timestamp without any rounding.
     */
    fun getNextDueDate(): Long? {
        if (intervalMonths <= 0 || lastPerformedAt == null) return null
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = lastPerformedAt
            add(java.util.Calendar.MONTH, intervalMonths)
        }
        return cal.timeInMillis
    }

    fun calculateNextDueDate(): Long? = getNextDueDate()
}

package com.example.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.model.AppLanguage
import com.example.data.model.DateFormatPattern
import com.example.data.model.ExpenseTagEntity
import com.example.data.model.NumberFormatPattern
import com.example.data.model.ExpenseTagSystemKeys
import com.example.data.model.PrimaryExpenseCategory
import com.example.data.model.QuickActionShortcut
import com.example.data.model.VehicleUnitConfig
import com.example.domain.CarCareSeeder

data class AppStrings(
    val language: AppLanguage,
    // Navigation
    val navDashboard: String,
    val navCost: String,
    val navHistory: String,
    val navReminders: String,
    // Common actions
    val cancel: String,
    val close: String,
    val save: String,
    val delete: String,
    val restore: String,
    val edit: String,
    val add: String,
    val multiItems: String,
    val done: String,
    val confirm: String,
    val all: String,
    val undo: String,
    val later: String,
    // Settings & Garage Sheet
    val garageAndSettingsTitle: String,
    val closeGarageAndSettingsDesc: String,
    val defaultBadge: String,
    val selectVehicleBtn: String,
    val activeVehicleBadge: String,
    val editVehicleDesc: String,
    val deleteVehicleDesc: String,
    val deleteVehicleTitle: String,
    val themeTitle: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val languageTitle: String,
    val dateFormatTitle: String,
    val numberFormatTitle: String,
    val numberFormatAuto: String,
    val settingsSectionDisplay: String,
    val customizeMetricsTitle: String,
    val exportCsvBtn: String,
    val dataCleanupTitle: String,
    val carCareItemsTitle: String,
    val addMissingBtn: String,
    val deleteTaskTitle: String,
    // Cleanup & Trash Dialog
    val cleanupDialogTitle: String,
    val cleanupDialogSubtitle: String,
    val cleanupTabZeroCost: String,
    val cleanupTabTrash: String,
    val cleanupCutoffBannerPrefix: String,
    val cleanupRecentKeptNote: String,
    val cleanupSelectAll: String,
    val cleanupDeselectAll: String,
    val cleanupEmptyTitle: String,
    val cleanupEmptySubtitle: String,
    val cleanupMoveToTrashBtn: String,
    val cleanupTrashBanner: String,
    val cleanupTrashEmptyTitle: String,
    val cleanupTrashEmptySubtitle: String,
    val cleanupRestoreBtn: String,
    val cleanupDeleteForeverBtn: String,
    val cleanupRestoreAllBtn: String,
    val cleanupEmptyTrashBtn: String,
    val cleanupConfirmEmptyTitle: String,
    val cleanupConfirmEmptyMessage: String,
    val cleanupConfirmDeleteSingleTitle: String,
    val cleanupConfirmDeleteSingleMessage: String,
    // Add / Edit Vehicle Dialog
    val addVehicleTitle: String,
    val editVehicleTitle: String,
    val vehicleDialogSubtitleFallback: String,
    val saveVehicleBtn: String,
    val vehicleNameLabel: String,
    val vehicleNamePlaceholder: String,
    val vehiclePlateLabel: String,
    val vehiclePlatePlaceholder: String,
    val vehicleBrandLabel: String,
    val vehicleModelLabel: String,
    val vehicleYearLabel: String,
    val vehicleFuelTypeLabel: String,
    val vehicleColorLabel: String,
    val vehicleTechSpecsTitle: String,
    val vehicleTransmissionLabel: String,
    val vehicleEngineLabel: String,
    val vehicleNoteLabel: String,
    val vehicleSetDefaultLabel: String,
    val vehicleUnitsSectionTitle: String,
    val vehicleUnitsCurrencyLabel: String,
    val vehicleUnitsDistanceLabel: String,
    val vehicleUnitsVolumeLabel: String,
    val vehicleUnitsImmutableNote: String,
    val vehicleUnitsLockedBadge: String,
    // Dashboard & Quick Care
    val dashQuickActionsTitle: String,
    val dashAddExpenseBtn: String,
    val dashCarCareTitle: String,
    val dashRecentActivityTitle: String,
    val dashViewAllBtn: String,
    val dashNoRecordsTitle: String,
    val dashNoRecordsSubtitle: String,
    val dashAddNotePlaceholder: String,
    // History
    val historyTitle: String,
    val historySearchPlaceholder: String,
    val historyEmptyTitle: String,
    val historyEmptySubtitle: String,
    val historyGroupedCarCareTitle: String,
    val historyItemsUnit: String,
    val historyCollapse: String,
    val historyExpand: String,
    // Cost & Fuel Tabs
    val costTabOverview: String,
    val costTabFuel: String,
    val costThisMonth: String,
    val costThisYear: String,
    val costAllTime: String,
    val costByCategoryTitle: String,
    val costMonthlyTrendTitle: String,
    val costYearlyTrendTitle: String,
    val fuelAvgConsumptionLabel: String,
    val fuelAvgPriceLabel: String,
    val fuelAddFillBtn: String,
    val fuelHistoryTitle: String,
    val fuelNoHistoryTitle: String,
    val fuelNoHistorySubtitle: String,
    // EV Powertrain & Charging
    val vehiclePowertrainLabel: String,
    val vehicleBatteryCapacityLabel: String,
    val evScheduleAutoFilteredHint: String,
    val evCostTabFuel: String,
    val evAddChargeBtn: String,
    val evChargeDialogTitle: String,
    val evSaveChargeBtn: String,
    val evChargeStationLabel: String,
    val evEnergyAmountLabel: String,
    val evPricePerKwhLabel: String,
    val evHistoryTitle: String,
    val evNoHistoryTitle: String,
    val evNoHistorySubtitle: String,
    // Location Settings & Defaults
    val locationsDialogTitle: String,
    val locationsDialogSubtitle: String,
    val locationTabGas: String,
    val locationTabEv: String,
    val locationTabService: String,
    val locationTabCare: String,
    val locationAddPlaceholder: String,
    val locationAddBtn: String,
    val locationDefaultBadge: String,
    val locationSetDefaultBtn: String,
    val locationNoDefaultLabel: String,
    val locationNoDefaultDesc: String,
    val locationResetCategoryBtn: String,
    val locationCustomOption: String,
    val locationBlankOption: String,
    val locationEmptyCategory: String
) {
    fun isVietnamese(): Boolean = language == AppLanguage.VI

    fun categoryLabel(category: PrimaryExpenseCategory): String {
        if (isVietnamese()) return category.label
        return when (category) {
            PrimaryExpenseCategory.FUEL -> "Fuel"
            PrimaryExpenseCategory.SERVICE -> "Maintenance"
            PrimaryExpenseCategory.SELF_MAINTENANCE -> "Self Maintenance"
            PrimaryExpenseCategory.REPAIR -> "Repair"
            PrimaryExpenseCategory.INSURANCE -> "Insurance"
            PrimaryExpenseCategory.INSPECTION -> "Inspection"
            PrimaryExpenseCategory.CAR_CARE -> "Car Care"
            PrimaryExpenseCategory.ACCESSORIES -> "Accessories"
            PrimaryExpenseCategory.OTHER -> "Other Expense"
        }
    }

    fun categoryShortLabel(category: PrimaryExpenseCategory): String {
        if (isVietnamese()) return category.shortLabel
        return when (category) {
            PrimaryExpenseCategory.FUEL -> "Fuel"
            PrimaryExpenseCategory.SERVICE -> "Service"
            PrimaryExpenseCategory.SELF_MAINTENANCE -> "DIY Maint."
            PrimaryExpenseCategory.REPAIR -> "Repair"
            PrimaryExpenseCategory.INSURANCE -> "Insurance"
            PrimaryExpenseCategory.INSPECTION -> "Inspection"
            PrimaryExpenseCategory.CAR_CARE -> "Car Care"
            PrimaryExpenseCategory.ACCESSORIES -> "Accessories"
            PrimaryExpenseCategory.OTHER -> "Other"
        }
    }

    fun carCareSubItemTitle(rawTitle: String): String {
        if (isVietnamese()) return rawTitle
        return when (CarCareSeeder.canonicalTaskKey(rawTitle)) {
            "wash" -> "Car Wash"
            "vacuum" -> "Interior Vacuum"
            "leather_care" -> "Leather Care"
            "tire_pressure" -> "Tire Pressure & Fill"
            "tire_shine" -> "Tire Dressing"
            "plastic_care" -> "Trim & Plastic Care"
            "rubber_seals" -> "Rubber Seal Care"
            "ceramic_coating" -> "Ceramic Coating"
            "clean_air_filter" -> "Clean Air Filter"
            "wd40_spray" -> "WD40 Lubrication"
            "car_care_parts" -> "Care Supplies"
            "car_care_other" -> "Other Care"
            else -> rawTitle
        }
    }

    fun expenseTagName(tag: ExpenseTagEntity): String {
        if (isVietnamese()) return tag.name
        return when (tag.systemKey) {
            ExpenseTagSystemKeys.FUEL -> "Fuel"
            ExpenseTagSystemKeys.MAINTENANCE -> "Maintenance"
            ExpenseTagSystemKeys.CAR_CARE -> "Car Care"
            ExpenseTagSystemKeys.REPAIR -> "Repair"
            ExpenseTagSystemKeys.INSURANCE_INSPECTION -> "Insurance & Inspection"
            ExpenseTagSystemKeys.ETC_TOLL -> "Toll / ETC"
            ExpenseTagSystemKeys.PARKING -> "Parking"
            ExpenseTagSystemKeys.ACCESSORIES_UPGRADE -> "Accessories & Upgrades"
            ExpenseTagSystemKeys.DIY_MAINTENANCE -> "DIY Maintenance"
            ExpenseTagSystemKeys.OTHER_EXPENSE -> "Other"
            else -> tag.name
        }
    }

    fun quickActionTitle(shortcut: QuickActionShortcut): String {
        if (isVietnamese()) return shortcut.title
        return when (shortcut.id) {
            "builtin_fuel" -> "Refuel"
            "builtin_service" -> "Service"
            "builtin_self_maintenance" -> "DIY Maint."
            "builtin_repair" -> "Repair"
            "builtin_insurance" -> "Insurance"
            "builtin_inspection" -> "Inspection"
            "builtin_car_care", "builtin_diy" -> "Car Care"
            "builtin_accessories" -> "Accessories"
            "builtin_other" -> "Other"
            "preset_etc" -> "Toll / ETC"
            "preset_parking" -> "Parking"
            "preset_wash" -> "Car Wash"
            "preset_oil" -> "Oil Change"
            "preset_accessories" -> "Accessories"
            "preset_battery" -> "Battery"
            "preset_tires" -> "Tires"
            "preset_cabin_filter" -> "Cabin Filter"
            else -> translateQuickActionFallback(shortcut)
        }
    }

    private fun translateQuickActionFallback(shortcut: QuickActionShortcut): String {
        return when (shortcut.title.trim().lowercase()) {
            "nhiên liệu", "đổ xăng" -> "Refuel"
            "bảo dưỡng" -> "Service"
            "tự bảo dưỡng" -> "DIY Maint."
            "sửa chữa" -> "Repair"
            "bảo hiểm" -> "Insurance"
            "đăng kiểm" -> "Inspection"
            "chăm sóc xe", "tự làm diy" -> "Car Care"
            "mua phụ kiện", "phụ kiện" -> "Accessories"
            "chi phí khác", "khác" -> "Other"
            "cầu đường etc" -> "Toll / ETC"
            "gửi xe / bãi đỗ" -> "Parking"
            "rửa xe" -> "Car Wash"
            "thay dầu máy" -> "Oil Change"
            "thay lốp" -> "Tires"
            else -> if (shortcut.isBuiltIn) {
                categoryShortLabel(com.example.data.model.ExpenseCategories.fromCode(shortcut.actionType))
            } else {
                shortcut.title
            }
        }
    }

    fun formatDeletedDaysRemaining(days: Int): String = if (isVietnamese()) {
        if (days <= 0) "Sắp tự xóa hôm nay" else "Còn $days ngày"
    } else {
        when {
            days <= 0 -> "Purges today"
            days == 1 -> "1 day left"
            else -> "$days days left"
        }
    }

    fun daysCountLabel(days: Int): String = if (isVietnamese()) "$days ngày" else if (days == 1) "1 day" else "$days days"

    fun everyDaysLabel(days: Int): String = if (isVietnamese()) "Mỗi $days ngày" else "Every ${days}d"

    fun dynamicFuelTabLabel(isElectric: Boolean): String = if (isElectric) evCostTabFuel else costTabFuel

    fun dynamicAddEnergyBtn(isElectric: Boolean): String = if (isElectric) evAddChargeBtn else fuelAddFillBtn

    fun dynamicEnergyHistoryTitle(isElectric: Boolean): String = if (isElectric) evHistoryTitle else fuelHistoryTitle

    fun dynamicQuickActionTitle(shortcut: QuickActionShortcut, isElectric: Boolean): String {
        if (isElectric && shortcut.id == "builtin_fuel") {
            return evAddChargeBtn
        }
        return quickActionTitle(shortcut)
    }

    fun dynamicCategoryLabel(category: PrimaryExpenseCategory, isElectric: Boolean): String {
        if (isElectric && category == PrimaryExpenseCategory.FUEL) {
            return evCostTabFuel
        }
        return categoryLabel(category)
    }

    companion object {
        val VI = AppStrings(
            language = AppLanguage.VI,
            navDashboard = "Tổng quan",
            navCost = "Chi phí",
            navHistory = "Lịch sử",
            navReminders = "Nhắc nhở",
            cancel = "Hủy",
            close = "Đóng",
            save = "Lưu",
            delete = "Xóa",
            restore = "Khôi phục",
            edit = "Sửa",
            add = "Thêm",
            multiItems = "Nhiều mục",
            done = "Xong",
            confirm = "Xác nhận",
            all = "Tất cả",
            undo = "Hoàn tác",
            later = "Để sau",
            garageAndSettingsTitle = "Cài đặt",
            closeGarageAndSettingsDesc = "Đóng Cài đặt",
            defaultBadge = "Mặc định",
            selectVehicleBtn = "Chọn xe",
            activeVehicleBadge = "Đang xem",
            editVehicleDesc = "Sửa thông tin xe",
            deleteVehicleDesc = "Xóa xe",
            deleteVehicleTitle = "Xóa xe khỏi gara?",
            themeTitle = "Giao diện",
            themeSystem = "Hệ thống",
            themeLight = "Sáng",
            themeDark = "Tối",
            languageTitle = "Ngôn ngữ",
            dateFormatTitle = "Định dạng ngày",
            numberFormatTitle = "Dấu phân cách số",
            numberFormatAuto = "Tự động",
            settingsSectionDisplay = "Tùy chọn hiển thị",
            customizeMetricsTitle = "Tùy chỉnh chỉ tiêu chính",
            exportCsvBtn = "Xuất sổ bảo dưỡng (.CSV)",
            dataCleanupTitle = "Dọn dẹp dữ liệu",
            carCareItemsTitle = "Mục chăm sóc xe",
            addMissingBtn = "Bổ sung thiếu",
            deleteTaskTitle = "Xóa mục tự chăm sóc?",
            cleanupDialogTitle = "Dọn dẹp dữ liệu",
            cleanupDialogSubtitle = "Lọc mục Chăm sóc xe 0đ trước 1 tháng • Mục đã xóa tự hủy sau 30 ngày",
            cleanupTabZeroCost = "Cần dọn 0đ",
            cleanupTabTrash = "Mục đã xóa",
            cleanupCutoffBannerPrefix = "Hiển thị mục 0đ trước ngày",
            cleanupRecentKeptNote = "Các bản ghi trong vòng 1 tháng gần nhất được tự động giữ lại.",
            cleanupSelectAll = "Chọn tất cả",
            cleanupDeselectAll = "Bỏ chọn",
            cleanupEmptyTitle = "Không có bản ghi 0đ cần dọn",
            cleanupEmptySubtitle = "Các bản ghi Chăm sóc xe 0đ cũ hơn 1 tháng đã gọn gàng, hoặc dữ liệu gần đây được tự động giữ lại.",
            cleanupMoveToTrashBtn = "Chuyển vào Mục đã xóa",
            cleanupTrashBanner = "Bản ghi ở đây tự động xóa vĩnh viễn sau 30 ngày kể từ ngày xóa. Bạn có thể khôi phục bất kỳ lúc nào trước khi hết hạn.",
            cleanupTrashEmptyTitle = "Mục đã xóa đang trống",
            cleanupTrashEmptySubtitle = "Các bản ghi 0đ được dọn sẽ lưu tạm tại đây trong 30 ngày để bạn khôi phục nếu cần.",
            cleanupRestoreBtn = "Khôi phục",
            cleanupDeleteForeverBtn = "Xóa vĩnh viễn",
            cleanupRestoreAllBtn = "Khôi phục tất cả",
            cleanupEmptyTrashBtn = "Dọn sạch ngay",
            cleanupConfirmEmptyTitle = "Xóa vĩnh viễn toàn bộ Mục đã xóa?",
            cleanupConfirmEmptyMessage = "Hành động này không thể hoàn tác. Tất cả bản ghi đang chờ trong Mục đã xóa sẽ bị xóa hẳn khỏi thiết bị.",
            cleanupConfirmDeleteSingleTitle = "Xóa vĩnh viễn bản ghi?",
            cleanupConfirmDeleteSingleMessage = "Bản ghi này sẽ bị xóa vĩnh viễn và không thể khôi phục.",
            addVehicleTitle = "Thêm xe mới",
            editVehicleTitle = "Chỉnh sửa hồ sơ xe",
            vehicleDialogSubtitleFallback = "Thông tin xe & đồng hồ ODO",
            saveVehicleBtn = "Lưu hồ sơ xe",
            vehicleNameLabel = "Tên gợi nhớ của xe *",
            vehicleNamePlaceholder = "Ví dụ: Xe gia đình, Sedan đi làm",
            vehiclePlateLabel = "Biển số xe (tùy chọn)",
            vehiclePlatePlaceholder = "Ví dụ: 92A-316.87",
            vehicleBrandLabel = "Hãng xe",
            vehicleModelLabel = "Dòng / Phiên bản",
            vehicleYearLabel = "Năm SX",
            vehicleFuelTypeLabel = "Loại nhiên liệu",
            vehicleColorLabel = "Màu đại diện",
            vehicleTechSpecsTitle = "Thông số kỹ thuật & Ghi chú",
            vehicleTransmissionLabel = "Hộp số",
            vehicleEngineLabel = "Thông số động cơ",
            vehicleNoteLabel = "Ghi chú & thói quen sử dụng",
            vehicleSetDefaultLabel = "Đặt làm xe mặc định khi mở app",
            vehicleUnitsSectionTitle = "Đơn vị tính của xe",
            vehicleUnitsCurrencyLabel = "Tiền tệ",
            vehicleUnitsDistanceLabel = "Quãng đường",
            vehicleUnitsVolumeLabel = "Nhiên liệu",
            vehicleUnitsImmutableNote = "Chỉ thiết lập khi tạo xe mới và không thể thay đổi sau này.",
            vehicleUnitsLockedBadge = "Đã khóa cố định theo hồ sơ xe",
            dashQuickActionsTitle = "Chỉ tiêu chính",
            dashAddExpenseBtn = "+ Chi phí",
            dashCarCareTitle = "Chăm sóc xe",
            dashRecentActivityTitle = "Hoạt động gần đây",
            dashViewAllBtn = "Xem tất cả",
            dashNoRecordsTitle = "Chưa có hoạt động nào",
            dashNoRecordsSubtitle = "Bấm + Chi phí hoặc chọn nhanh mục Chăm sóc xe để bắt đầu ghi nhận.",
            dashAddNotePlaceholder = "Thêm việc cần làm cho xe...",
            historyTitle = "Lịch sử xe",
            historySearchPlaceholder = "Tìm tên mục, địa điểm, ghi chú...",
            historyEmptyTitle = "Chưa có bản ghi phù hợp",
            historyEmptySubtitle = "Thử thay đổi bộ lọc hoặc từ khóa tìm kiếm.",
            historyGroupedCarCareTitle = "Tự chăm sóc xe",
            historyItemsUnit = "mục",
            historyCollapse = "Thu gọn",
            historyExpand = "Xem chi tiết",
            costTabOverview = "Tổng chi phí",
            costTabFuel = "Nhiên liệu",
            costThisMonth = "Tháng này",
            costThisYear = "Năm nay",
            costAllTime = "Tất cả",
            costByCategoryTitle = "Phân bổ theo danh mục",
            costMonthlyTrendTitle = "Xu hướng theo tháng",
            costYearlyTrendTitle = "Tổng chi theo năm",
            fuelAvgConsumptionLabel = "Tiêu hao TB",
            fuelAvgPriceLabel = "Giá TB",
            fuelAddFillBtn = "Đổ xăng",
            fuelHistoryTitle = "Lịch sử đổ nhiên liệu",
            fuelNoHistoryTitle = "Chưa có lần đổ xăng nào",
            fuelNoHistorySubtitle = "Ghi nhận ít nhất 2 lần đổ đầy bình hoặc dùng mốc ODO để đo tiêu hao.",
            vehiclePowertrainLabel = "Loại động cơ / Năng lượng",
            vehicleBatteryCapacityLabel = "Dung lượng pin (kWh)",
            evScheduleAutoFilteredHint = "Tự động lọc bỏ các hạng mục xe xăng (dầu máy, bugi, kim phun...) khỏi lịch bảo dưỡng mặc định.",
            evCostTabFuel = "Sạc điện",
            evAddChargeBtn = "Sạc điện",
            evChargeDialogTitle = "Ghi nhận sạc điện",
            evSaveChargeBtn = "Lưu lần sạc",
            evChargeStationLabel = "Trạm sạc / Nguồn sạc",
            evEnergyAmountLabel = "Lượng điện nạp (kWh)",
            evPricePerKwhLabel = "Đơn giá / kWh",
            evHistoryTitle = "Lịch sử sạc điện",
            evNoHistoryTitle = "Chưa có lần sạc điện nào",
            evNoHistorySubtitle = "Ghi nhận ít nhất 2 lần sạc đầy hoặc dùng mốc ODO để đo tiêu hao điện.",
            locationsDialogTitle = "Quản lý địa điểm",
            locationsDialogSubtitle = "Tùy chỉnh danh sách gợi ý và địa điểm chọn sẵn khi ghi dữ liệu",
            locationTabGas = "Trạm xăng",
            locationTabEv = "Trạm sạc",
            locationTabService = "Bảo dưỡng",
            locationTabCare = "Chăm sóc",
            locationAddPlaceholder = "Nhập tên địa điểm mới...",
            locationAddBtn = "Thêm",
            locationDefaultBadge = "Mặc định",
            locationSetDefaultBtn = "Đặt mặc định",
            locationNoDefaultLabel = "Không đặt mặc định (Để trống)",
            locationNoDefaultDesc = "Ô địa điểm sẽ để trống khi mở biểu mẫu",
            locationResetCategoryBtn = "Khôi phục danh sách gốc",
            locationCustomOption = "Tùy chỉnh",
            locationBlankOption = "Để trống",
            locationEmptyCategory = "Chưa có địa điểm nào trong mục này."
        )

        val EN = AppStrings(
            language = AppLanguage.EN,
            navDashboard = "Overview",
            navCost = "Expenses",
            navHistory = "History",
            navReminders = "Reminders",
            cancel = "Cancel",
            close = "Close",
            save = "Save",
            delete = "Delete",
            restore = "Restore",
            edit = "Edit",
            add = "Add",
            multiItems = "Multi-select",
            done = "Done",
            confirm = "Confirm",
            all = "All",
            undo = "Undo",
            later = "Later",
            garageAndSettingsTitle = "Settings",
            closeGarageAndSettingsDesc = "Close Settings",
            defaultBadge = "Default",
            selectVehicleBtn = "Select",
            activeVehicleBadge = "Active",
            editVehicleDesc = "Edit vehicle",
            deleteVehicleDesc = "Delete vehicle",
            deleteVehicleTitle = "Remove vehicle from garage?",
            themeTitle = "Appearance",
            themeSystem = "System",
            themeLight = "Light",
            themeDark = "Dark",
            languageTitle = "Language",
            dateFormatTitle = "Date Format",
            numberFormatTitle = "Number Separators",
            numberFormatAuto = "Auto",
            settingsSectionDisplay = "Preferences",
            customizeMetricsTitle = "Customize Main Categories",
            exportCsvBtn = "Export Maintenance Log (.CSV)",
            dataCleanupTitle = "Data Cleanup",
            carCareItemsTitle = "Car Care Items",
            addMissingBtn = "Add missing",
            deleteTaskTitle = "Delete care item?",
            cleanupDialogTitle = "Data Cleanup",
            cleanupDialogSubtitle = "0-cost Car Care older than 1 month • Trash auto-purges in 30 days",
            cleanupTabZeroCost = "0-Cost Cleanup",
            cleanupTabTrash = "Deleted",
            cleanupCutoffBannerPrefix = "Showing 0-cost logs before",
            cleanupRecentKeptNote = "Logs within the past 1 month are kept automatically.",
            cleanupSelectAll = "Select all",
            cleanupDeselectAll = "Deselect all",
            cleanupEmptyTitle = "No 0-cost logs to clean up",
            cleanupEmptySubtitle = "All 0-cost Car Care logs older than 1 month are already clean, and recent logs are automatically kept.",
            cleanupMoveToTrashBtn = "Move to Deleted",
            cleanupTrashBanner = "Deleted records are automatically and permanently purged 30 days after deletion. Restore anytime before expiration.",
            cleanupTrashEmptyTitle = "Trash is empty",
            cleanupTrashEmptySubtitle = "Cleaned 0-cost logs are held here for 30 days before permanent deletion.",
            cleanupRestoreBtn = "Restore",
            cleanupDeleteForeverBtn = "Delete forever",
            cleanupRestoreAllBtn = "Restore all",
            cleanupEmptyTrashBtn = "Empty trash",
            cleanupConfirmEmptyTitle = "Permanently delete all items in Trash?",
            cleanupConfirmEmptyMessage = "This cannot be undone. All records currently in Deleted will be permanently removed.",
            cleanupConfirmDeleteSingleTitle = "Delete record forever?",
            cleanupConfirmDeleteSingleMessage = "This record will be permanently deleted and cannot be restored.",
            addVehicleTitle = "Add New Vehicle",
            editVehicleTitle = "Edit Vehicle Profile",
            vehicleDialogSubtitleFallback = "Vehicle info & odometer",
            saveVehicleBtn = "Save Vehicle",
            vehicleNameLabel = "Vehicle Name *",
            vehicleNamePlaceholder = "e.g. Family Car, Daily Commuter",
            vehiclePlateLabel = "License Plate (optional)",
            vehiclePlatePlaceholder = "e.g. 92A-316.87 or ABC-1234",
            vehicleBrandLabel = "Make",
            vehicleModelLabel = "Model / Trim",
            vehicleYearLabel = "Year",
            vehicleFuelTypeLabel = "Fuel Type",
            vehicleColorLabel = "Accent Color",
            vehicleTechSpecsTitle = "Technical Specs & Notes",
            vehicleTransmissionLabel = "Transmission",
            vehicleEngineLabel = "Engine Spec",
            vehicleNoteLabel = "Notes & usage habits",
            vehicleSetDefaultLabel = "Set as default vehicle on launch",
            vehicleUnitsSectionTitle = "Vehicle Units",
            vehicleUnitsCurrencyLabel = "Currency",
            vehicleUnitsDistanceLabel = "Distance",
            vehicleUnitsVolumeLabel = "Fuel Volume",
            vehicleUnitsImmutableNote = "Set only when creating a vehicle and cannot be changed later.",
            vehicleUnitsLockedBadge = "Locked to this vehicle profile",
            dashQuickActionsTitle = "Main Categories",
            dashAddExpenseBtn = "+ Expense",
            dashCarCareTitle = "Car Care",
            dashRecentActivityTitle = "Recent Activity",
            dashViewAllBtn = "View all",
            dashNoRecordsTitle = "No activity yet",
            dashNoRecordsSubtitle = "Tap + Expense or pick a Car Care tile to start logging.",
            dashAddNotePlaceholder = "Add a vehicle task or note...",
            historyTitle = "Vehicle History",
            historySearchPlaceholder = "Search title, location, notes...",
            historyEmptyTitle = "No matching records",
            historyEmptySubtitle = "Try adjusting filters or search keywords.",
            historyGroupedCarCareTitle = "Self Car Care",
            historyItemsUnit = "items",
            historyCollapse = "Collapse",
            historyExpand = "Show items",
            costTabOverview = "Total Cost",
            costTabFuel = "Fuel",
            costThisMonth = "This Month",
            costThisYear = "This Year",
            costAllTime = "All Time",
            costByCategoryTitle = "By Category",
            costMonthlyTrendTitle = "Monthly Trend",
            costYearlyTrendTitle = "Yearly Spend",
            fuelAvgConsumptionLabel = "Avg Economy",
            fuelAvgPriceLabel = "Avg Price",
            fuelAddFillBtn = "Log Fuel",
            fuelHistoryTitle = "Refuel History",
            fuelNoHistoryTitle = "No fuel logs yet",
            fuelNoHistorySubtitle = "Log at least 2 full tank fills or ODO checkpoints to measure fuel economy.",
            vehiclePowertrainLabel = "Powertrain / Energy Type",
            vehicleBatteryCapacityLabel = "Battery Capacity (kWh)",
            evScheduleAutoFilteredHint = "Automatically excludes combustion-only items (engine oil, spark plugs, injectors...) from the default maintenance schedule.",
            evCostTabFuel = "EV Charging",
            evAddChargeBtn = "Log Charge",
            evChargeDialogTitle = "Log EV Charging",
            evSaveChargeBtn = "Save Charge",
            evChargeStationLabel = "Charging Station",
            evEnergyAmountLabel = "Energy Added (kWh)",
            evPricePerKwhLabel = "Price / kWh",
            evHistoryTitle = "Charging History",
            evNoHistoryTitle = "No charging logs yet",
            evNoHistorySubtitle = "Log at least 2 full charges or ODO checkpoints to measure EV efficiency.",
            locationsDialogTitle = "Manage Locations",
            locationsDialogSubtitle = "Customize quick-pick locations and auto-selected defaults when logging",
            locationTabGas = "Gas Stations",
            locationTabEv = "EV Chargers",
            locationTabService = "Service",
            locationTabCare = "Car Care",
            locationAddPlaceholder = "Add a new location...",
            locationAddBtn = "Add",
            locationDefaultBadge = "Default",
            locationSetDefaultBtn = "Set default",
            locationNoDefaultLabel = "No default (Leave blank)",
            locationNoDefaultDesc = "Location field starts empty when opening log forms",
            locationResetCategoryBtn = "Reset category presets",
            locationCustomOption = "Custom",
            locationBlankOption = "None",
            locationEmptyCategory = "No locations in this category yet."
        )

        fun forLanguage(language: AppLanguage): AppStrings =
            if (language == AppLanguage.EN) EN else VI
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.VI }
val LocalDateFormatPattern = staticCompositionLocalOf { DateFormatPattern.DMY }
val LocalNumberFormatPattern = staticCompositionLocalOf { NumberFormatPattern.AUTO }
val LocalVehicleUnitConfig = staticCompositionLocalOf { VehicleUnitConfig.Default }
val LocalAppStrings = staticCompositionLocalOf { AppStrings.VI }

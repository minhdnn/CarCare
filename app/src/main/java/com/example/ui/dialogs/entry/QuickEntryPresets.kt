package com.example.ui.dialogs.entry

import com.example.data.model.CurrencyOption
import com.example.data.model.PrimaryExpenseCategory

val CommonRoutineItems = listOf(
    "Thay dầu / nhớt máy",
    "Thay lọc nhớt",
    "Thay lọc gió điều hòa",
    "Thay lọc gió động cơ",
    "Thay Ắc Quy",
    "Thay gạt mưa",
    "Đảo lốp & cân mâm",
    "Thay dầu hộp số CVT",
    "Thay nước làm mát",
    "Thay dầu phanh",
    "Thay bugi đánh lửa",
    "Vệ sinh buồng đốt"
)

val CommonRoutineItemsEn = listOf(
    "Engine Oil Change",
    "Oil Filter Replacement",
    "Cabin Air Filter",
    "Engine Air Filter",
    "12V Battery Replacement",
    "Wiper Blades",
    "Tire Rotation & Balance",
    "Transmission Fluid",
    "Coolant Flush",
    "Brake Fluid Flush",
    "Spark Plugs",
    "Fuel System / Carbon Clean"
)

val CommonSelfMaintenanceItems = listOf(
    "Thay gạt mưa",
    "Thay lọc gió điều hòa",
    "Thay lọc gió động cơ",
    "Thay pin chìa khóa",
    "Thay bóng đèn / Cầu chì",
    "Tự thay nhớt & lọc nhớt"
)

val CommonSelfMaintenanceItemsEn = listOf(
    "Replace Wiper Blades",
    "Replace Cabin Air Filter",
    "Replace Engine Air Filter",
    "Replace Key Fob Battery",
    "Replace Bulb / Fuse",
    "DIY Oil & Filter Change"
)

val CommonRepairItems = listOf(
    "Thay lốp",
    "Thay Ắc Quy",
    "Vá lốp / Cân bằng động",
    "Thay má phanh / Rô-tuyn",
    "Sửa chữa thân vỏ / Sơn dặm",
    "Thay bóng đèn / Hệ thống điện"
)

val CommonRepairItemsEn = listOf(
    "Tire Replacement",
    "Battery Replacement",
    "Tire Patch / Balance",
    "Brake Pads / Suspension",
    "Bodywork / Touch-up Paint",
    "Bulbs / Electrical Repair"
)

val CommonInsuranceItems = listOf(
    "Bảo hiểm bắt buộc TNDS",
    "Bảo hiểm thân vỏ vật chất 2 chiều",
    "Bảo hiểm tai nạn người ngồi trên xe",
    "Bảo hiểm ngập nước / thủy kích"
)

val CommonInsuranceItemsEn = listOf(
    "Liability Insurance",
    "Comprehensive Collision Coverage",
    "Passenger Accident Coverage",
    "Flood & Roadside Add-on"
)

val CommonInspectionItems = listOf(
    "Phí đăng kiểm định kỳ",
    "Phí bảo trì đường bộ 12 tháng",
    "Phí bảo trì đường bộ 24 tháng",
    "Phí cấp đổi tem / giấy tờ"
)

val CommonInspectionItemsEn = listOf(
    "Periodic Vehicle Inspection",
    "12-Month Road Tax / Registration",
    "24-Month Road Tax / Registration",
    "Plate / Sticker Renewal Fee"
)

val CommonAccessoriesItems = listOf(
    "Cam hành trình",
    "Cảm biến áp suất lốp",
    "Thảm lót sàn",
    "Dán phim cách nhiệt",
    "Android Box",
    "Bọc vô lăng / Gối tựa"
)

val CommonAccessoriesItemsEn = listOf(
    "Dash Cam",
    "TPMS Sensors",
    "Floor Mats",
    "Window Tint",
    "CarPlay / Android Box",
    "Steering Cover / Cushion"
)

val CommonOtherExpenseItems = listOf(
    "Phí cầu đường ETC",
    "Gửi xe / Bãi đỗ",
    "Phí đường bộ / Trạm",
    "Chi phí phát sinh khác"
)

val CommonOtherExpenseItemsEn = listOf(
    "Toll / ETC Pass",
    "Parking Fee",
    "Bridge / Highway Fee",
    "Other Misc Expense"
)

internal fun defaultQuickEntryCost(type: String, currency: CurrencyOption, careDefault: Double? = null): Double {
    if (type == PrimaryExpenseCategory.CAR_CARE.code) {
        return careDefault?.takeIf { it > 0.0 } ?: 0.0
    }
    return when (currency) {
        CurrencyOption.VND -> when (type) {
            PrimaryExpenseCategory.SELF_MAINTENANCE.code -> 300_000.0
            PrimaryExpenseCategory.INSURANCE.code -> 8_500_000.0
            PrimaryExpenseCategory.INSPECTION.code -> 2_160_000.0
            PrimaryExpenseCategory.REPAIR.code -> 500_000.0
            PrimaryExpenseCategory.ACCESSORIES.code -> 500_000.0
            PrimaryExpenseCategory.OTHER.code -> 100_000.0
            else -> 1_200_000.0
        }
        CurrencyOption.JPY -> when (type) {
            PrimaryExpenseCategory.SELF_MAINTENANCE.code -> 3_000.0
            PrimaryExpenseCategory.INSURANCE.code -> 60_000.0
            PrimaryExpenseCategory.INSPECTION.code -> 20_000.0
            PrimaryExpenseCategory.REPAIR.code -> 15_000.0
            PrimaryExpenseCategory.ACCESSORIES.code -> 8_000.0
            PrimaryExpenseCategory.OTHER.code -> 1_000.0
            else -> 12_000.0
        }
        else -> when (type) {
            PrimaryExpenseCategory.SELF_MAINTENANCE.code -> 30.0
            PrimaryExpenseCategory.INSURANCE.code -> 600.0
            PrimaryExpenseCategory.INSPECTION.code -> 120.0
            PrimaryExpenseCategory.REPAIR.code -> 150.0
            PrimaryExpenseCategory.ACCESSORIES.code -> 80.0
            PrimaryExpenseCategory.OTHER.code -> 15.0
            else -> 90.0
        }
    }
}

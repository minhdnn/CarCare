package com.example.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage

data class IconOption(
    val key: String,
    val label: String,
    val labelEn: String,
    val icon: ImageVector,
    val color: Color
)

object CarCareIcons {
    val options = listOf(
        IconOption("wash", "Rửa xe", "Car Wash", LucideIcons.Sparkles, Color(0xFF0066CC)),
        IconOption("plastic_care", "Dưỡng nhựa", "Trim Care", LucideIcons.Sparkles, Color(0xFF7C3AED)),
        IconOption("tire_shine", "Dưỡng lốp", "Tire Shine", LucideIcons.Disc, Color(0xFF059669)),
        IconOption("tire_pressure", "Bơm hơi", "Tire Pressure", LucideIcons.Gauge, Color(0xFFD97706)),
        IconOption("leather_care", "Dưỡng da", "Leather Care", LucideIcons.Sofa, Color(0xFFB45309)),
        IconOption("vacuum", "Thổi / Hút bụi", "Vacuum", LucideIcons.Wind, Color(0xFF4F46E5)),
        IconOption("windshield_fluid", "Nước rửa kính", "Washer Fluid", LucideIcons.Droplet, Color(0xFF0891B2)),
        IconOption("wiper", "Gạt mưa", "Wiper Blades", LucideIcons.CloudRain, Color(0xFF0284C7)),
        IconOption("air_filter", "Lọc gió", "Air Filter", LucideIcons.Fan, Color(0xFF0D9488)),
        IconOption("oil_change", "Thay dầu nhớt", "Oil Change", LucideIcons.Droplet, Color(0xFFEA580C)),
        IconOption("battery", "Ắc quy", "Battery", LucideIcons.BatteryCharging, Color(0xFF16A34A)),
        IconOption("spark_plug", "Bugi / Điện", "Spark / Elec", LucideIcons.Zap, Color(0xFFCA8A04)),
        IconOption("fuel", "Nhiên liệu", "Fuel", LucideIcons.Fuel, Color(0xFFD97706)),
        IconOption("insurance", "Bảo hiểm xe", "Insurance", LucideIcons.ShieldCheck, Color(0xFF2563EB)),
        IconOption("inspection", "Đăng kiểm", "Inspection", LucideIcons.ClipboardCheck, Color(0xFF7C3AED)),
        IconOption("service", "Bảo dưỡng", "Maintenance", LucideIcons.Wrench, Color(0xFF0066CC)),
        IconOption("self_maintenance", "Tự bảo dưỡng", "DIY Maint.", LucideIcons.Wrench, Color(0xFF0E7490)),
        IconOption("rubber_seals", "Dưỡng roan cao su", "Rubber Seals", LucideIcons.Shield, Color(0xFF0D9488)),
        IconOption("ceramic_coating", "Phủ Ceramic", "Ceramic Coat", LucideIcons.ShieldCheck, Color(0xFF0284C7)),
        IconOption("wd40_spray", "Xịt WD40", "WD40 Spray", LucideIcons.Wrench, Color(0xFFCA8A04)),
        IconOption("car_care_parts", "Phụ tùng chăm sóc", "Care Supplies", LucideIcons.ShoppingBag, Color(0xFF0891B2)),
        IconOption("car_care_other", "Chăm sóc khác", "Other Care", LucideIcons.Sparkles, Color(0xFF10B981)),
        IconOption("car_care", "Chăm sóc xe", "Car Care", LucideIcons.Sparkles, Color(0xFF059669)),
        IconOption("diy", "Tự làm DIY", "DIY", LucideIcons.Sparkles, Color(0xFF059669)),
        IconOption("accessories", "Mua phụ kiện", "Accessories", LucideIcons.ShoppingBag, Color(0xFF4F46E5)),
        IconOption("repair", "Sửa chữa", "Repair", LucideIcons.Hammer, Color(0xFFEA580C)),
        IconOption("stars", "Chăm sóc", "Care", LucideIcons.Sparkles, Color(0xFFE11D48)),
        IconOption("shield", "Bảo vệ", "Protection", LucideIcons.Shield, Color(0xFF3B82F6)),
        IconOption("toll", "Cầu đường ETC", "Toll / ETC", LucideIcons.Coins, Color(0xFF0284C7)),
        IconOption("parking", "Gửi xe / Bãi đỗ", "Parking", LucideIcons.MapPin, Color(0xFF0F766E)),
        IconOption("car", "Xe ô tô", "Vehicle", LucideIcons.Car, Color(0xFF0066CC)),
        IconOption("other", "Chi phí khác", "Other", LucideIcons.Tag, Color(0xFF64748B)),
        IconOption("general_wrench", "Khác", "General", LucideIcons.Wrench, Color(0xFF475569))
    )

    fun getIcon(key: String): ImageVector {
        return options.find { it.key == key }?.icon ?: LucideIcons.Car
    }

    fun getColor(key: String): Color {
        return options.find { it.key == key }?.color ?: Color(0xFF0066CC)
    }

    fun getLabel(key: String, language: AppLanguage = AppLanguage.VI): String {
        val option = options.find { it.key == key }
        return if (language == AppLanguage.EN) {
            option?.labelEn ?: "Maintenance"
        } else {
            option?.label ?: "Bảo dưỡng"
        }
    }
}

@Composable
fun CategoryIconBadge(
    iconKey: String,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    customIcon: ImageVector? = null,
    customColor: Color? = null
) {
    val icon = customIcon ?: CarCareIcons.getIcon(iconKey)
    val color = customColor ?: CarCareIcons.getColor(iconKey)
    val shape = RoundedCornerShape(size * 0.32f)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        color.copy(alpha = 0.24f),
                        color.copy(alpha = 0.10f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(size * 0.26f),
            color = color,
            border = androidx.compose.foundation.BorderStroke(
                0.75.dp,
                Color.White.copy(alpha = 0.18f)
            ),
            shadowElevation = 1.dp,
            modifier = Modifier.size(size * 0.78f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

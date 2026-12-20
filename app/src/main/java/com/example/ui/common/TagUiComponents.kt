package com.example.ui.common

import androidx.compose.ui.graphics.Color
import com.example.data.model.AppLanguage

data class TagColorSpec(
    val key: String,
    val label: String,
    val labelEn: String,
    val color: Color
) {
    fun labelFor(language: AppLanguage): String = if (language == AppLanguage.VI) label else labelEn
}

object TagColorPalette {
    val options: List<TagColorSpec> = listOf(
        TagColorSpec("amber", "Hổ phách", "Amber", Color(0xFFD97706)),
        TagColorSpec("blue", "Xanh dương", "Blue", Color(0xFF2563EB)),
        TagColorSpec("indigo", "Chàm", "Indigo", Color(0xFF4F46E5)),
        TagColorSpec("teal", "Ngọc lam", "Teal", Color(0xFF0D9488)),
        TagColorSpec("emerald", "Lục bảo", "Emerald", Color(0xFF059669)),
        TagColorSpec("rose", "Đỏ hồng", "Rose", Color(0xFFE11D48)),
        TagColorSpec("violet", "Tím", "Violet", Color(0xFF7C3AED)),
        TagColorSpec("cyan", "Xanh lơ", "Cyan", Color(0xFF0891B2)),
        TagColorSpec("orange", "Cam", "Orange", Color(0xFFEA580C)),
        TagColorSpec("slate", "Xám thép", "Slate", Color(0xFF475569)),
        TagColorSpec("zinc", "Trung tính", "Zinc", Color(0xFF71717A))
    )

    fun colorForKey(colorKey: String): Color {
        return options.find { it.key == colorKey }?.color ?: Color(0xFF475569)
    }
}

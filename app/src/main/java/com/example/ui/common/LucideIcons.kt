package com.example.ui.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Unified Lucide Icons set for CarCare (Jetpack Compose).
 * All icons strictly follow Lucide's 24x24 grid, 2px round stroke outline aesthetic.
 */
object LucideIcons {

    private fun lucide(name: String, vararg paths: String): ImageVector {
        val builder = ImageVector.Builder(
            name = "Lucide.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        for (p in paths) {
            builder.addPath(
                pathData = addPathNodes(p),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
        return builder.build()
    }

    // Navigation & Primary
    val Home = lucide(
        "Home",
        "m3 9 9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
        "M9 22V12h6v10"
    )

    val Fuel = lucide(
        "Fuel",
        "M3 22h12",
        "M4 9h10",
        "M14 22V4a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v18",
        "M14 13h2a2 2 0 0 1 2 2v2a2 2 0 0 0 2 2a2 2 0 0 0 2-2V9.8a2 2 0 0 0-.6-1.4L18 5"
    )

    val History = lucide(
        "History",
        "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8",
        "M3 3v5h5",
        "M12 7v5l4 2"
    )

    val Bell = lucide(
        "Bell",
        "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9",
        "M10.3 21a1.94 1.94 0 0 0 3.4 0"
    )

    val Car = lucide(
        "Car",
        "M19 17h2c.6 0 1-.4 1-1v-3c0-.9-.7-1.7-1.5-1.9C18.7 10.6 16 10 16 10s-1.3-1.4-2.2-2.3c-.5-.4-1.1-.7-1.8-.7H5c-.6 0-1.1.4-1.4.9l-1.4 2.9A3.7 3.7 0 0 0 2 12v4c0 .6.4 1 1 1h2",
        "M7 17m-2 0a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
        "M17 17m-2 0a2 2 0 1 0 4 0a2 2 0 1 0 -4 0"
    )

    // Maintenance & Care Categories
    val Wrench = lucide(
        "Wrench",
        "M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"
    )

    val Sparkles = lucide(
        "Sparkles",
        "m12 3-1.9 5.8a2 2 0 0 1-1.3 1.3L3 12l5.8 1.9a2 2 0 0 1 1.3 1.3L12 21l1.9-5.8a2 2 0 0 1 1.3-1.3L21 12l-5.8-1.9a2 2 0 0 1-1.3-1.3L12 3z",
        "M5 3v4",
        "M3 5h4",
        "M19 17v4",
        "M17 19h4"
    )

    val Disc = lucide(
        "Disc",
        "M12 12m-10 0a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
        "M12 12m-3 0a3 3 0 1 0 6 0a3 3 0 1 0 -6 0"
    )

    val Gauge = lucide(
        "Gauge",
        "m12 14 4-4",
        "M3.34 19a10 10 0 1 1 17.32 0"
    )

    val Sofa = lucide(
        "Sofa",
        "M20 9V6a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v3",
        "M2 11v5a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-5a2 2 0 0 0-4 0v2H6v-2a2 2 0 0 0-4 0Z",
        "M4 18v2",
        "M20 18v2"
    )

    val Wind = lucide(
        "Wind",
        "M17.7 7.7a2.5 2.5 0 1 1 1.8 4.3H2",
        "M9.6 4.6A2 2 0 1 1 11 8H2",
        "M12.6 19.4A2 2 0 1 0 14 16H2"
    )

    val Droplet = lucide(
        "Droplet",
        "M12 22a7 7 0 0 0 7-7c0-2-1-3.9-3-5.5s-3.5-4-4-6.5c-.5 2.5-2 4.9-4 6.5C6 11.1 5 13 5 15a7 7 0 0 0 7 7z"
    )

    val CloudRain = lucide(
        "CloudRain",
        "M4 14.9A7 7 0 1 1 15.7 8h1.8a4.5 4.5 0 0 1 2.5 8.2",
        "M16 14v6",
        "M8 14v6",
        "M12 16v6"
    )

    val Fan = lucide(
        "Fan",
        "M10.8 16.4a6.1 6.1 0 0 1-8.6-7l5.4 1.4a6.1 6.1 0 0 1 7-8.6l-1.4 5.4a6.1 6.1 0 0 1 8.6 7l-5.4-1.4a6.1 6.1 0 0 1-7 8.6l1.4-5.4Z",
        "M12 12m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0"
    )

    val BatteryCharging = lucide(
        "BatteryCharging",
        "M15 7h1a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2h-2",
        "M6 7H4a2 2 0 0 0-2 2v6a2 2 0 0 0 2 2h2",
        "m11 7-3 5h4l-3 5",
        "M22 11v2"
    )

    val Zap = lucide(
        "Zap",
        "M4 14a1 1 0 0 1-.78-1.63l9.9-10.2a.5.5 0 0 1 .86.46l-1.92 6.02A1 1 0 0 0 13 10h7a1 1 0 0 1 .78 1.63l-9.9 10.2a.5.5 0 0 1-.86-.46l1.92-6.02A1 1 0 0 0 11 14z"
    )

    val ShieldCheck = lucide(
        "ShieldCheck",
        "M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.8 17 5 19 5a1 1 0 0 1 1 1z",
        "m9 12 2 2 4-4"
    )

    val ClipboardCheck = lucide(
        "ClipboardCheck",
        "M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2",
        "M15 2H9a1 1 0 0 0-1 1v2a1 1 0 0 0 1 1h6a1 1 0 0 0 1-1V3a1 1 0 0 0-1-1Z",
        "m9 14 2 2 4-4"
    )

    val Shield = lucide(
        "Shield",
        "M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.8 17 5 19 5a1 1 0 0 1 1 1z"
    )

    val Coins = lucide(
        "Coins",
        "M12 12m-8 0a8 8 0 1 0 16 0a8 8 0 1 0 -16 0",
        "M12 6v12",
        "M15 9.5a3 3 0 0 0-3-2.5h-1a2.5 2.5 0 0 0 0 5h2a2.5 2.5 0 0 1 0 5h-1a3 3 0 0 1-3-2.5"
    )

    val Hammer = lucide(
        "Hammer",
        "m15 12-8.5 8.5a2.12 2.12 0 1 1-3-3L12 9",
        "M17.64 15 22 10.64",
        "m20.9 3.3-1.6-1.6a2 2 0 0 0-2.8 0l-3.1 3.1a2 2 0 0 0 0 2.8l4.7 4.7a2 2 0 0 0 2.8 0l3.1-3.1a2 2 0 0 0 0-2.8l-3.1-3.1Z"
    )

    // Actions & Analytics & UI Controls
    val Plus = lucide("Plus", "M5 12h14", "M12 5v14")

    val Pencil = lucide(
        "Pencil",
        "M21.17 6.81a1 1 0 0 0-3.98-3.98L3.84 16.17a2 2 0 0 0-.5.83l-1.32 4.35a.5.5 0 0 0 .62.62l4.35-1.32a2 2 0 0 0 .83-.5z",
        "m15 5 4 4"
    )

    val Check = lucide("Check", "M20 6 9 17l-5-5")

    val CheckCircle2 = lucide(
        "CheckCircle2",
        "M12 12m-10 0a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
        "m9 12 2 2 4-4"
    )

    val AlertCircle = lucide(
        "AlertCircle",
        "M12 12m-10 0a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
        "M12 8v4",
        "M12 16h.01"
    )

    val X = lucide("X", "M18 6 6 18", "m6 6 12 12")

    val Trash2 = lucide(
        "Trash2",
        "M3 6h18",
        "M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6",
        "M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2",
        "M10 11v6",
        "M14 11v6"
    )

    val ChevronLeft = lucide("ChevronLeft", "m15 18-6-6 6-6")

    val ChevronRight = lucide("ChevronRight", "m9 18 6-6-6-6")

    val Download = lucide(
        "Download",
        "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4",
        "m7 10 5 5 5-5",
        "M12 15V3"
    )

    val Upload = lucide(
        "Upload",
        "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4",
        "m17 8-5-5-5 5",
        "M12 3v12"
    )

    val Search = lucide(
        "Search",
        "M11 11m-8 0a8 8 0 1 0 16 0a8 8 0 1 0 -16 0",
        "m21 21-4.35-4.35"
    )

    val AlertTriangle = lucide(
        "AlertTriangle",
        "m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3Z",
        "M12 9v4",
        "M12 17h.01"
    )

    val FileText = lucide(
        "FileText",
        "M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z",
        "M14 2v4a2 2 0 0 0 2 2h4",
        "M10 9H8",
        "M16 13H8",
        "M16 17H8"
    )

    val Calendar = lucide(
        "Calendar",
        "M8 2v4",
        "M16 2v4",
        "M3 10h18",
        "M21 8V6a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V8z"
    )

    val Info = lucide(
        "Info",
        "M12 12m-10 0a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
        "M12 16v-4",
        "M12 8h.01"
    )

    val BarChart3 = lucide(
        "BarChart3",
        "M3 3v18h18",
        "M18 17V9",
        "M13 17V5",
        "M8 17v-3"
    )

    val PieChart = lucide(
        "PieChart",
        "M21.21 15.89A10 10 0 1 1 8 2.83",
        "M22 12A10 10 0 0 0 12 2v10z"
    )

    val TrendingUp = lucide(
        "TrendingUp",
        "m22 7-8.5 8.5-5-5L2 17",
        "M16 7h6v6"
    )

    val Clock = lucide(
        "Clock",
        "M12 12m-10 0a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
        "M12 6v6l4 2"
    )

    val MapPin = lucide(
        "MapPin",
        "M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z",
        "M12 10m-3 0a3 3 0 1 0 6 0a3 3 0 1 0 -6 0"
    )

    val Database = lucide(
        "Database",
        "M12 5m-9 0a9 3 0 1 0 18 0a9 3 0 1 0 -18 0",
        "M3 5v14a9 3 0 0 0 18 0V5",
        "M3 12a9 3 0 0 0 18 0"
    )

    val Sun = lucide(
        "Sun",
        "M12 12m-4 0a4 4 0 1 0 8 0a4 4 0 1 0 -8 0",
        "M12 2v2",
        "M12 20v2",
        "m4.93 4.93 1.41 1.41",
        "m17.66 17.66 1.41 1.41",
        "M2 12h2",
        "M20 12h2",
        "m6.34 17.66-1.41 1.41",
        "m19.07 4.93-1.41 1.41"
    )

    val Moon = lucide(
        "Moon",
        "M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"
    )

    val SlidersHorizontal = lucide(
        "SlidersHorizontal",
        "M21 4h-7",
        "M10 4H3",
        "M21 12h-9",
        "M8 12H3",
        "M21 20h-5",
        "M12 20H3",
        "M14 2v4",
        "M8 10v4",
        "M16 18v4"
    )

    val Tag = lucide(
        "Tag",
        "M12.586 2.586A2 2 0 0 0 11.172 2H4a2 2 0 0 0-2 2v7.172a2 2 0 0 0 .586 1.414l8.704 8.704a2.426 2.426 0 0 0 3.42 0l6.58-6.58a2.426 2.426 0 0 0 0-3.42z",
        "M7.5 7.5m-.5 0a.5 .5 0 1 0 1 0a.5 .5 0 1 0 -1 0"
    )

    val ChevronDown = lucide("ChevronDown", "m6 9 6 6 6-6")

    val ChevronUp = lucide("ChevronUp", "m18 15-6-6-6 6")

    val Settings = lucide(
        "Settings",
        "M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z",
        "M12 12m-3 0a3 3 0 1 0 6 0a3 3 0 1 0 -6 0"
    )

    val Coffee = lucide(
        "Coffee",
        "M10 2v2",
        "M14 2v2",
        "M16 8a1 1 0 0 1 1 1v8a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4V9a1 1 0 0 1 1-1h14a4 4 0 1 1 0 8h-1",
        "M6 2v2"
    )

    val Utensils = lucide(
        "Utensils",
        "M3 2v7c0 1.1.9 2 2 2h4a2 2 0 0 0 2-2V2",
        "M7 2v20",
        "M21 15V2a5 5 0 0 0-5 5v6c0 1.1.9 2 2 2h3Zm0 0v7"
    )

    val Beer = lucide(
        "Beer",
        "M17 11h1a3 3 0 0 1 0 6h-1",
        "M9 12v6",
        "M13 12v6",
        "M14 7.5c-1 0-1.44.5-3 .5s-2-.5-3-.5-1.72.5-2.5.5a2.5 2.5 0 0 1 0-5c.78 0 1.57.5 2.5.5S9.44 2 11 2s2 1.5 3 1.5 1.72-.5 2.5-.5a2.5 2.5 0 0 1 0 5c-.78 0-1.5-.5-2.5-.5Z",
        "M5 8v12a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2V8"
    )

    val ShoppingBag = lucide(
        "ShoppingBag",
        "M6 2 3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4Z",
        "M3 6h18",
        "M16 10a4 4 0 0 1-8 0"
    )

    val MoreVertical = lucide(
        "MoreVertical",
        "M12 12m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0",
        "M12 5m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0",
        "M12 19m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0"
    )

    val EyeOff = lucide(
        "EyeOff",
        "M10.733 5.076a10.744 10.744 0 0 1 11.205 6.575 1 1 0 0 1 0 .696 10.747 10.747 0 0 1-1.444 2.49",
        "M14.084 14.158a3 3 0 0 1-4.242-4.242",
        "M17.479 17.499a10.75 10.75 0 0 1-15.417-5.151 1 1 0 0 1 0-.696 10.75 10.75 0 0 1 4.446-5.143",
        "m2 2 20 20"
    )

    val HelpCircle = lucide(
        "HelpCircle",
        "M12 12m-10 0a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
        "M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3",
        "M12 17h.01"
    )

    val Globe = lucide(
        "Globe",
        "M12 12m-10 0a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
        "M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20",
        "M2 12h20"
    )

    val RotateCcw = lucide(
        "RotateCcw",
        "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8",
        "M3 3v5h5"
    )

    val Lock = lucide(
        "Lock",
        "M5 11m0 2a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2z",
        "M7 11V7a5 5 0 0 1 10 0v4"
    )
}

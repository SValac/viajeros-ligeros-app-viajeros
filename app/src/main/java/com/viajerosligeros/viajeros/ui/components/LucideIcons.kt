package com.viajerosligeros.viajeros.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Icons drawn from Lucide (https://lucide.dev, ISC license), the same set the CRM and the coordinator app use.
 * The Compose port of Lucide weighs ~5 MB, so only the icons the app needs live here.
 * To add one, copy its SVG paths from lucide.dev (convert `<circle>` to an arc path).
 */
object LucideIcons {
    private fun icon(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach { d ->
                addPath(
                    PathParser().parsePathString(d).toNodes(),
                    stroke = SolidColor(Color.Black), strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    val Moon: ImageVector by lazy { icon("Moon", "M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z") }

    val Sun: ImageVector by lazy {
        icon(
            "Sun", "M16 12a4 4 0 1 1-8 0a4 4 0 1 1 8 0", "M12 2v2", "M12 20v2", "m4.93 4.93 1.41 1.41", "m17.66 17.66 1.41 1.41",
            "M2 12h2", "M20 12h2", "m6.34 17.66-1.41 1.41", "m19.07 4.93-1.41 1.41",
        )
    }

    val Calendar: ImageVector by lazy {
        icon("Calendar", "M8 2v4", "M16 2v4", "M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M3 10h18")
    }

    val MapPin: ImageVector by lazy {
        icon(
            "MapPin",
            "M20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0",
            "M9 10a3 3 0 1 0 6 0a3 3 0 1 0-6 0",
        )
    }

    val Image: ImageVector by lazy {
        icon(
            "Image",
            "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z",
            "M7 9a2 2 0 1 0 4 0a2 2 0 1 0-4 0",
            "m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21",
        )
    }

    /** `square-check-big`, for "Qué incluye". */
    val SquareCheck: ImageVector by lazy {
        icon("SquareCheck", "M21 10.5V19a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h12.5", "m9 11 3 3L22 4")
    }

    val Check: ImageVector by lazy { icon("Check", "M20 6 9 17l-5-5") }

    val X: ImageVector by lazy { icon("X", "M18 6 6 18", "m6 6 12 12") }

    val CircleAlert: ImageVector by lazy {
        icon("CircleAlert", "M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0", "M12 8v4", "M12 16h.01")
    }

    val ChevronLeft: ImageVector by lazy { icon("ChevronLeft", "m15 18-6-6 6-6") }
    val ChevronRight: ImageVector by lazy { icon("ChevronRight", "m9 18 6-6-6-6") }

    val WifiOff: ImageVector by lazy {
        icon(
            "WifiOff", "M12 20h.01", "M8.5 16.429a5 5 0 0 1 7 0", "M5 12.859a10 10 0 0 1 5.17-2.69", "M19 12.859a10 10 0 0 0-2.007-1.523",
            "M2 8.82a15 15 0 0 1 4.177-2.643", "M22 8.82a15 15 0 0 0-11.288-3.764", "m2 2 20 20",
        )
    }

    val ImageOff: ImageVector by lazy {
        icon(
            "ImageOff", "M21 9v7.5", "m2 2 20 20", "M16.5 21H5a2 2 0 0 1-2-2V7.5", "M3 3h.01", "M9 3h10a2 2 0 0 1 2 2",
            "m21 15-3.086-3.086a2 2 0 0 0-1.414-.586", "m6 21 6.5-6.5",
        )
    }

    val Mountain: ImageVector by lazy { icon("Mountain", "m8 3 4 8 5-5 5 15H2L8 3z") }

    val Clock: ImageVector by lazy { icon("Clock", "M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0", "M12 6v6l4 2") }

    val Megaphone: ImageVector by lazy { icon("Megaphone", "m3 11 18-5v12L3 14v-3z", "M11.6 16.8a3 3 0 1 1-5.8-1.6") }

    val TriangleAlert: ImageVector by lazy {
        icon("TriangleAlert", "m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3", "M12 9v4", "M12 17h.01")
    }

    val Bell: ImageVector by lazy { icon("Bell", "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9", "M10.3 21a1.94 1.94 0 0 0 3.4 0") }
}

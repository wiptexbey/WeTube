package dev.PLACEHOLDER.app.navigation

import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

internal object WiIcons {
    val Private = outline("Private", "M3 9 H21 M6 9 L8 3 H16 L18 9 M4 16 A3 3 0 1 0 10 16 A3 3 0 1 0 4 16 M14 16 A3 3 0 1 0 20 16 A3 3 0 1 0 14 16 M10 16 H14")
    val Menu = outline("Menu", "M4 6 H20 M4 12 H20 M4 18 H20")
    val Home = outline("Home", "M3 10 L12 3 L21 10 V21 H14 V14 H10 V21 H3 Z")
    val HomeSelected = symbol("Home selected", "M2 10 L12 2 L22 10 V22 H14 V14 H10 V22 H2 Z", true)
    val Music = outline("Music", "M9 18 V5 L20 3 V16 M9 8 L20 6 M9 18 A3 2.5 0 1 1 6 15.5 A3 2.5 0 0 1 9 18 M20 16 A3 2.5 0 1 1 17 13.5 A3 2.5 0 0 1 20 16")
    val MusicSelected = symbol("Music selected", "M8 4 L21 1.5 V16 C21 20 14 20.5 14 16.5 C14 14 17 12.5 19 13.5 V7 L10 9 V18 C10 22 3 22.5 3 18.5 C3 16 6 14.5 8 15.5 Z", true)
    private const val ShortsPath = "M15.5 2.8 C17.5 1.7 20 3.2 20 5.5 C20 6.7 19.4 7.7 18.3 8.3 L16.2 9.5 L18.4 10.8 C21.3 12.5 21.2 16 18.3 17.6 L8.5 22 C6.5 23.1 4 21.6 4 19.3 C4 18.1 4.6 17.1 5.7 16.5 L7.8 15.3 L5.6 14 C2.7 12.3 2.8 8.8 5.7 7.2 Z M10 9 L16 12 L10 15 Z"
    val Shorts = outline("Shorts", ShortsPath)
    val ShortsSelected = symbol("Shorts selected", ShortsPath, true)
    val Subscriptions = outline("Following", "M8 11 A4 4 0 1 0 8 3 A4 4 0 0 0 8 11 Z M1 21 V19 C1 12 15 12 15 19 V21 Z M16 4 A3 3 0 0 1 16 10 M17 17 L19 19 L23 14")
    val SubscriptionsSelected = symbol("Following selected", "M8 11 A4.5 4.5 0 1 0 8 2 A4.5 4.5 0 0 0 8 11 Z M1 22 V19 C1 11 15 11 15 19 V22 Z M16 3 C21 3 21 11 16 11 V9 C18.5 9 18.5 5 16 5 Z M16 17 L17.5 15.5 L19 17 L22 13 L23.5 14.5 L19 20 Z", true)
    val Profile = outline("Profile", "M12 22 A10 10 0 1 0 12 2 A10 10 0 0 0 12 22 Z M12 12 A3.2 3.2 0 1 0 12 5.6 A3.2 3.2 0 0 0 12 12 Z M5 19 C5.5 12.5 18.5 12.5 19 19")
    val ProfileSelected = symbol("Profile selected", "M12 23 A11 11 0 1 0 12 1 A11 11 0 0 0 12 23 Z M12 12 A3.2 3.2 0 1 0 12 5.6 A3.2 3.2 0 0 0 12 12 Z M5 20 C5 12.5 19 12.5 19 20 Z", true)
    val Search = outline("Search", "M16.5 16.5 L21 21 M11 18 A7 7 0 1 0 11 4 A7 7 0 0 0 11 18")
    val Bell = outline(
        "Notifications",
        "M5 17 H19 L17 14 V9 A5 5 0 0 0 7 9 V14 Z M10 20 Q12 22 14 20",
    )
    val Back = outline("Back", "M14.5 5.5 L8 12 L14.5 18.5")
    val Send = outline("Send", "M3 3 L21 12 L3 21 L6 12 Z M6 12 H21")
    val Close = outline("Close", "M6 6 L18 18 M18 6 L6 18")
    val Play = symbol(
        "Play",
        "M8 5.5 Q7 5 7 6.2 V17.8 Q7 19 8 18.5 L19 12.8 " +
            "Q20.5 12 19 11.2 Z",
        filled = true,
    )
    val Pause = symbol(
        "Pause",
        "M8 5 H9 Q10 5 10 6 V18 Q10 19 9 19 H8 Q7 19 7 18 V6 Q7 5 8 5 " +
            "Z M15 5 H16 Q17 5 17 6 V18 Q17 19 16 19 H15 Q14 19 14 18 V6 Q14 5 15 5 Z",
        filled = true,
    )
    val Previous = outline("Previous", "M7 6 V18 M18 6 L9 12 L18 18 Z")
    val Next = outline("Next", "M17 6 V18 M6 6 L15 12 L6 18 Z")
    val More = symbol(
        "More",
        "M6 10.4 A1.6 1.6 0 1 0 6 13.6 A1.6 1.6 0 0 0 6 10.4 " +
            "M12 10.4 A1.6 1.6 0 1 0 12 13.6 A1.6 1.6 0 0 0 12 10.4 " +
            "M18 10.4 A1.6 1.6 0 1 0 18 13.6 A1.6 1.6 0 0 0 18 10.4",
        filled = true,
    )
    val Expand = outline("Expand", "M4 9 V4 H9 M15 4 H20 V9 M20 15 V20 H15 M9 20 H4 V15")
    val Contract = outline("Contract", "M4 9 H9 V4 M15 4 V9 H20 M20 15 H15 V20 M9 20 V15 H4")
    val Download = outline("Download", "M12 2.5 V16 M7 11 L12 16 L17 11 M4 19.5 H20")
    val Bookmark = outline("Bookmark", "M7 4 H17 Q18 4 18 5 V20 L12 16 L6 20 V5 Q6 4 7 4 Z")
    val Saved = symbol("Saved", "M7 4 H17 Q18 4 18 5 V20 L12 16 L6 20 V5 Q6 4 7 4 Z", filled = true)
    val Comment = outline(
        "Comment",
        "M5 4 H19 Q21 4 21 6 V16 Q21 18 19 18 H9 L4 22 V18 Q2 18 2 16 V6 Q2 4 5 4 Z",
    )
    val Like = outline(
        "Like",
        "M3 10 H7 V21 H3 Z M7 11 L12 3 Q14 2 15 4 V6 L13.5 10 H20 Q22 10 21.5 12 L19.5 19 Q19 21 17 21 H7",
    )
    val Liked = symbol("Liked", "M3 10 H7 V21 H3 Z M7 11 L12 3 Q14 2 15 4 V6 L13.5 10 H20 Q22 10 21.5 12 L19.5 19 Q19 21 17 21 H7 Z", filled = true)
    val Share = outline("Share", "M14 3 L22 10.5 L14 18 V13 C8 13 4 15 2 20 C2 10 7 7.5 14 7.5 Z")
    val Refresh = outline("Refresh", "M20 4 V10 H14 M20 10 A8 8 0 1 0 19 17")
    val Undo = outline("Undo", "M8 5 L3 10 L8 15 M3 10 H14 C22 10 22 20 14 20")

    val Chevron = outline("Chevron", "M9 5 L16 12 L9 19")
    val Edit = outline("Edit", "M4 16 L15 5 Q17 3 19 5 Q21 7 19 9 L8 20 L3 21 Z M13 7 L17 11")
    val Trash = outline("Trash", "M4 6 H20 M9 6 V3 H15 V6 M6 6 L7 21 H17 L18 6 M10 10 V17 M14 10 V17")
    val Settings = outline("Settings", "M9 3 H15 L16 6 L19 7 L21 10 L19 13 L19 17 L16 18 L14 21 H10 L8 18 L5 17 V13 L3 10 L5 7 L8 6 Z M8.5 12 A3.5 3.5 0 1 0 15.5 12 A3.5 3.5 0 1 0 8.5 12")
    val Accounts = outline("Accounts", "M4 20 C4 13 17 13 17 20 M7 7 A4 4 0 1 0 15 7 A4 4 0 1 0 7 7 M18 7 H23 M20.5 4.5 V9.5")
    val Shuffle = outline("Shuffle", "M3 6 H6 C11 6 13 18 18 18 H21 M18 15 L21 18 L18 21 M3 18 H6 C8 18 9 16 10 14 M14 9 C15 7 16 6 18 6 H21 M18 3 L21 6 L18 9")
    val Export = outline("Export", "M12 16 V3 M7.5 7.5 L12 3 L16.5 7.5 M4 13 V20 Q4 21 5 21 H19 Q20 21 20 20 V13")
    val Import = outline("Import", "M12 3 V16 M7.5 11.5 L12 16 L16.5 11.5 M4 13 V20 Q4 21 5 21 H19 Q20 21 20 20 V13")
    val Logout = outline("Logout", "M10 4 H5 Q4 4 4 5 V19 Q4 20 5 20 H10 M9 12 H22 M17 7 L22 12 L17 17")
    val Palette = outline("Palette", "M12 3 C6 3 3 7 3 12 C3 18 7 21 12 21 H14 C16 21 17 19 15 17 C13 15 15 13 18 13 C23 13 23 3 12 3 Z M7 9 H7.1 M11 6.5 H11.1 M16 7 H16.1 M6.5 14 H6.6")
    private fun outline(name: String, path: String) = symbol(name, path, filled = false)

    private fun symbol(name: String, path: String, filled: Boolean): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
            .addPath(
                pathData = PathParser().parsePathString(path).toNodes(),
                pathFillType = PathFillType.EvenOdd,
                fill = if (filled) SolidColor(Color.Black) else null,
                stroke = if (filled) null else SolidColor(Color.Black),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
            .build()
}

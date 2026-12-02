package pk.wantuch.spacebook.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * SpaceBook's one icon set (2026-11-21): the line icons of the website's header (public/sb-icons.js), path for path, so the app and the
 * website look alike. 24x24 grid, 1.9 stroke, round ends, no fill; Icon() tints them with the colour it is given (LocalContentColor if none).
 * Use these for every menu, top bar, bottom bar and button icon instead of emoji or Material icons of another style.
 * Generated from public/sb-icons.js: a new icon goes into both files with the same path.
 */
object SbIcons {
    /** web: home */
    val Home: ImageVector by lazy { icon("home", stroke = "M3 10.5 12 3l9 7.5 M5 9v11h5v-6h4v6h5V9") }
    /** web: subjects */
    val Learn: ImageVector by lazy { icon("learn", stroke = "M2 9l10 -5 10 5 -10 5Z M6 11v5c0 1.5 3 3 6 3s6 -1.5 6 -3v-5 M22 9v6") }
    val League: ImageVector by lazy { icon("league", stroke = "M8 21h8 M12 17v4 M7 4h10v5a5 5 0 0 1 -10 0Z M7 6H4v2a3 3 0 0 0 3 3 M17 6h3v2a3 3 0 0 1 -3 3") }
    val Subjects: ImageVector by lazy { icon("subjects", stroke = "M12 6.5C10 5 7 4.5 3 5v13c4-.5 7 0 9 1.5 2-1.5 5-2 9-1.5V5c-4-.5-7 0-9 1.5Z M12 6.5v13") }
    /** web: tests-preps */
    val TestsPreps: ImageVector by lazy { icon("tests-preps", stroke = "M7 4h10a2 2 0 0 1 2 2v13a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2v-13a2 2 0 0 1 2 -2Z M9 4V3h6v1 M9 12l2 2 4-4 M9 17h6") }
    /** web: papers */
    val Papers: ImageVector by lazy { icon("papers", stroke = "M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8Z M14 3v5h5 M9 13h6M9 17h4") }
    /** web: create-test */
    val CreateTest: ImageVector by lazy { icon("create-test", stroke = "M12 20h9 M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z") }
    /** web: assistant */
    val Assistant: ImageVector by lazy { icon("assistant", stroke = "M21 12a8 8 0 0 1-11.6 7.1L4 20.5l1.4-4.9A8 8 0 1 1 21 12Z M8.5 12h.01M12 12h.01M15.5 12h.01") }
    /** web: study-plan */
    val StudyPlan: ImageVector by lazy { icon("study-plan", stroke = "M5.5 5h13a2 2 0 0 1 2 2v11.5a2 2 0 0 1 -2 2h-13a2 2 0 0 1 -2 -2v-11.5a2 2 0 0 1 2 -2Z M8 3v4M16 3v4M3.5 10h17 M8 14h3v3H8z") }
    /** web: games */
    val Games: ImageVector by lazy { icon("games", stroke = "M7 8h10a4 4 0 0 1 4 4v1.5a3.5 3.5 0 0 1-6.3 2.1L14 15h-4l-.7.6A3.5 3.5 0 0 1 3 13.5V12a4 4 0 0 1 4-4Z M8 11v3M6.5 12.5h3 M15.5 12h.01M17.5 13.5h.01") }
    /** web: grammar-stats */
    val GrammarStats: ImageVector by lazy { icon("grammar-stats", stroke = "M10 4.5a2 2 0 1 1 4 0V6h4a1 1 0 0 1 1 1v4h-1.5a2 2 0 1 0 0 4H19v4a1 1 0 0 1-1 1h-4v-1.5a2 2 0 1 0-4 0V20H6a1 1 0 0 1-1-1v-4h1.5a2 2 0 1 0 0-4H5V7a1 1 0 0 1 1-1h4Z") }
    /** web: saved */
    val Saved: ImageVector by lazy { icon("saved", stroke = "M7 3.5h10a1 1 0 0 1 1 1V21l-6-4-6 4V4.5a1 1 0 0 1 1-1Z") }
    /** web: feedback */
    val Feedback: ImageVector by lazy { icon("feedback", stroke = "M20 4H4a1 1 0 0 0-1 1v11a1 1 0 0 0 1 1h4l4 3.5 4-3.5h4a1 1 0 0 0 1-1V5a1 1 0 0 0-1-1Z M7.5 9h9M7.5 12.5h6") }
    /** web: report */
    val Report: ImageVector by lazy { icon("report", stroke = "M5 21V4 M5 4h12l-2.5 4.5L17 13H5") }
    /** web: search */
    val Search: ImageVector by lazy { icon("search", stroke = "M4 11a7 7 0 1 0 14 0a7 7 0 1 0 -14 0Z M20 20l-4-4") }
    /** web: download */
    val Download: ImageVector by lazy { icon("download", stroke = "M12 4v11 M7 10l5 5 5-5 M5 20h14") }
    /** web: menu */
    val Menu: ImageVector by lazy { icon("menu", stroke = "M4 6h16M4 12h16M4 18h16") }
    /** web: user */
    val User: ImageVector by lazy { icon("user", stroke = "M8 8a4 4 0 1 0 8 0a4 4 0 1 0 -8 0Z M4 21a8 8 0 0 1 16 0") }
    /** web: privacy */
    val Privacy: ImageVector by lazy { icon("privacy", stroke = "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2v-6a2 2 0 0 1 2 -2Z M8 11V8a4 4 0 0 1 8 0v3") }
    /** web: terms */
    val Terms: ImageVector by lazy { icon("terms", stroke = "M7 3h10a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2Z M9 8h6M9 12h6M9 16h4") }
    /** web: about */
    val About: ImageVector by lazy { icon("about", stroke = "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0 -18Z M12 11v5 M12 8h.01") }
    /** web: contact */
    val Contact: ImageVector by lazy { icon("contact", stroke = "M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-10a2 2 0 0 1 2 -2Z M3 7l9 6 9-6") }
    /** web: news */
    val Jobs: ImageVector by lazy { icon("jobs", stroke = "M5 7h14a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2Z M9 7V5a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2 M3 13h18") }
    val News: ImageVector by lazy { icon("news", stroke = "M4 5h13v14H6a2 2 0 0 1-2-2Z M17 9h3v8a2 2 0 0 1-2 2 M7.5 9h6M7.5 12.5h6M7.5 16h4") }
    /** web: stats */
    val Stats: ImageVector by lazy { icon("stats", stroke = "M4 20h16 M7 16v-5M12 16V7M17 16v-8") }
    /** web: project */
    val Project: ImageVector by lazy { icon("project", stroke = "M12 3l9 5-9 5-9-5Z M3 13l9 5 9-5") }
    /** web: back */
    val Back: ImageVector by lazy { icon("back", mirror = true, stroke = "M19 12H5 M11 18l-6-6 6-6") }
    /** web: forward */
    val Forward: ImageVector by lazy { icon("forward", mirror = true, stroke = "M9 18l6-6-6-6") }
    /** web: plus */
    val Plus: ImageVector by lazy { icon("plus", stroke = "M12 5v14M5 12h14") }
    /** web: close */
    val Close: ImageVector by lazy { icon("close", stroke = "M18 6 6 18M6 6l12 12") }
    /** web: settings */
    val Settings: ImageVector by lazy { icon("settings", stroke = "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1Z") }
    /** web: login */
    val Login: ImageVector by lazy { icon("login", stroke = "M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4 M10 17l5-5-5-5 M15 12H3") }
    /** web: logout */
    val Logout: ImageVector by lazy { icon("logout", stroke = "M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4 M16 17l5-5-5-5 M21 12H9") }
    /** web: delete */
    val Delete: ImageVector by lazy { icon("delete", stroke = "M4 7h16 M10 11v6M14 11v6 M6 7l1 13a1 1 0 0 0 1 1h8a1 1 0 0 0 1-1l1-13 M9 7V4h6v3") }
    /** web: more */
    val More: ImageVector by lazy { icon("more", stroke = "", fill = "M3.3 5a1.7 1.7 0 1 0 3.4 0a1.7 1.7 0 1 0 -3.4 0Z M10.3 5a1.7 1.7 0 1 0 3.4 0a1.7 1.7 0 1 0 -3.4 0Z M17.3 5a1.7 1.7 0 1 0 3.4 0a1.7 1.7 0 1 0 -3.4 0Z M3.3 12a1.7 1.7 0 1 0 3.4 0a1.7 1.7 0 1 0 -3.4 0Z M10.3 12a1.7 1.7 0 1 0 3.4 0a1.7 1.7 0 1 0 -3.4 0Z M17.3 12a1.7 1.7 0 1 0 3.4 0a1.7 1.7 0 1 0 -3.4 0Z M3.3 19a1.7 1.7 0 1 0 3.4 0a1.7 1.7 0 1 0 -3.4 0Z M10.3 19a1.7 1.7 0 1 0 3.4 0a1.7 1.7 0 1 0 -3.4 0Z M17.3 19a1.7 1.7 0 1 0 3.4 0a1.7 1.7 0 1 0 -3.4 0Z") }
    /** Library is the Subjects book, as on the website */
    val Library: ImageVector get() = Subjects

    /** [mirror]: drawn the other way round in a right-to-left layout (Urdu), like Material's AutoMirrored arrows */
    private fun icon(name: String, stroke: String, fill: String? = null, mirror: Boolean = false): ImageVector =
        ImageVector.Builder(name = "sb.$name", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f, autoMirror = mirror)
            .addPath(
                pathData = addPathNodes(stroke),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
            .apply { if (fill != null) addPath(pathData = addPathNodes(fill), fill = SolidColor(Color.Black)) }
            .build()
}

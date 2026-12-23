package dev.saged.barq.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Barq's own icon family: one 24dp grid, 1.8 stroke, round caps and joins.
 * Icons are tinted at the call site, so the stroke colour here is only a placeholder.
 */
object BIcons {
    private fun icon(name: String, vararg paths: String): ImageVector = build(name, false, false, paths)

    /** Points along the reading direction: flips by itself in right-to-left layouts. */
    private fun directional(name: String, vararg paths: String): ImageVector = build(name, true, false, paths)

    /** Solid variant of an outline icon, with the same outer size. */
    private fun solid(name: String, vararg paths: String): ImageVector = build(name, false, true, paths)

    /** A filled disc with a sign cut out of it: no stroke, or it would close the cut. */
    private fun punched(name: String, path: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            addPath(PathParser().parsePathString(path).toNodes(), pathFillType = PathFillType.EvenOdd, fill = SolidColor(Color.Black))
        }.build()

    private fun build(name: String, mirror: Boolean, solid: Boolean, paths: Array<out String>): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = mirror).apply {
            paths.forEach { d ->
                addPath(
                    pathData = PathParser().parsePathString(d).toNodes(),
                    fill = if (solid) SolidColor(Color.Black) else null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.8f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    val Messages by lazy {
        icon("Messages", "M7,4H17A4,4 0 0 1 21,8V13A4,4 0 0 1 17,17H11.5L7.5,20.2V17H7A4,4 0 0 1 3,13V8A4,4 0 0 1 7,4Z")
    }
    val Star by lazy {
        icon("Star", "M12,3.8L14.5,8.9L20.1,9.7L16.05,13.65L17,19.2L12,16.55L7,19.2L7.95,13.65L3.9,9.7L9.5,8.9Z")
    }
    val Archive by lazy {
        icon(
            "Archive",
            "M4,6.5A1.5,1.5 0 0 1 5.5,5H18.5A1.5,1.5 0 0 1 20,6.5V7.5A1.5,1.5 0 0 1 18.5,9H5.5A1.5,1.5 0 0 1 4,7.5Z",
            "M5.5,9V17.5A1.5,1.5 0 0 0 7,19H17A1.5,1.5 0 0 0 18.5,17.5V9",
            "M10,13H14",
        )
    }
    val Settings by lazy {
        icon(
            "Settings",
            "M4,8H13", "M17,8H20", "M4,16H7", "M11,16H20",
            "M15,6A2,2 0 1 0 15,10A2,2 0 1 0 15,6Z",
            "M9,14A2,2 0 1 0 9,18A2,2 0 1 0 9,14Z",
        )
    }
    val Edit by lazy {
        icon("Edit", "M4,20H8L19,9A2.1,2.1 0 0 0 16,6L5,17Z", "M14.5,7.5L17.5,10.5")
    }
    val Language by lazy {
        icon(
            "Language",
            "M12,4A8,8 0 1 0 12,20A8,8 0 1 0 12,4Z",
            "M12,4C9.5,6.5 9.5,17.5 12,20", "M12,4C14.5,6.5 14.5,17.5 12,20",
            "M4.5,12H19.5", "M5.6,8H18.4", "M5.6,16H18.4",
        )
    }
    val NavBar by lazy {
        icon(
            "NavBar",
            "M5,5H19", "M5,9H14",
            "M7,14H17A3,3 0 0 1 17,20H7A3,3 0 0 1 7,14Z",
            "M9.5,17H9.6", "M12,17H12.1", "M14.5,17H14.6",
        )
    }
    val Check by lazy { icon("Check", "M5,12.5L10,17.5L19,7") }
    val Search by lazy { icon("Search", "M17,10.5A6.5,6.5 0 1 1 4,10.5A6.5,6.5 0 1 1 17,10.5M15.3,15.3L20,20") }
    val Sparkle by lazy {
        icon(
            "Sparkle",
            "M11,6C11.6,10.2 13.8,12.4 18,13C13.8,13.6 11.6,15.8 11,20C10.4,15.8 8.2,13.6 4,13C8.2,12.4 10.4,10.2 11,6Z",
            "M18.5,3V7", "M16.5,5H20.5",
        )
    }
    val Rewind by lazy { icon("Rewind", "M20,12A8,8 0 1 1 17.7,6.3", "M20,4V8.5H15.5") }
    val Trash by lazy {
        icon("Trash", "M4.5,7H19.5", "M9,7V5H15V7", "M6.5,7L7.5,19.5H16.5L17.5,7", "M10,11V16", "M14,11V16")
    }
    val Flask by lazy { icon("Flask", "M9.5,4H14.5", "M10.5,4V10L5.5,19H18.5L13.5,10V4", "M8,15H16") }
    val Close by lazy { icon("Close", "M6,6L18,18", "M18,6L6,18") }
    val Plus by lazy { icon("Plus", "M12,5V19", "M5,12H19") }
    val More by lazy {
        icon(
            "More",
            "M12,5.1A0.3,0.3 0 1 0 12,5.7A0.3,0.3 0 1 0 12,5.1Z",
            "M12,11.7A0.3,0.3 0 1 0 12,12.3A0.3,0.3 0 1 0 12,11.7Z",
            "M12,18.3A0.3,0.3 0 1 0 12,18.9A0.3,0.3 0 1 0 12,18.3Z",
        )
    }
    val Back by lazy { directional("Back", "M19.5,12H4.5", "M10.5,6L4.5,12L10.5,18") }
    val Forward by lazy { directional("Forward", "M4.5,12H19.5", "M13.5,6L19.5,12L13.5,18") }
    val Send by lazy { directional("Send", "M4.5,5L20.5,12L4.5,19L7,12Z", "M7,12H13") }
    val External by lazy {
        directional(
            "External",
            "M13.5,4.5H19.5V10.5",
            "M19.5,4.5L11.5,12.5",
            "M17.5,14V17.5A2,2 0 0 1 15.5,19.5H6.5A2,2 0 0 1 4.5,17.5V8.5A2,2 0 0 1 6.5,6.5H10",
        )
    }
    val ChevronUp by lazy { icon("ChevronUp", "M6,15L12,9L18,15") }
    val ChevronDown by lazy { icon("ChevronDown", "M6,9L12,15L18,9") }
    val SwipeLeft by lazy {
        icon(
            "SwipeLeft",
            "M4,7H20",
            "M7.5,3.5L4,7L7.5,10.5",
            "M9,20.5V14.5A1.5,1.5 0 0 1 12,14.5V16L16,17A2,2 0 0 1 17.5,19V20.5",
        )
    }
    val SwipeRight by lazy {
        icon(
            "SwipeRight",
            "M4,7H20",
            "M16.5,3.5L20,7L16.5,10.5",
            "M9,20.5V14.5A1.5,1.5 0 0 1 12,14.5V16L16,17A2,2 0 0 1 17.5,19V20.5",
        )
    }
    val Clock by lazy { icon("Clock", "M12,3.8A8.2,8.2 0 1 0 12,20.2A8.2,8.2 0 1 0 12,3.8Z", "M12,7.5V12L15,14") }
    val Timer by lazy { icon("Timer", "M12,6A7.3,7.3 0 1 0 12,20.6A7.3,7.3 0 1 0 12,6Z", "M12,13.3V9.5", "M9.5,3H14.5", "M18,6.5L19.5,8") }
    val Alarm by lazy { icon("Alarm", "M12,6A7,7 0 1 0 12,20A7,7 0 1 0 12,6Z", "M9,13L11.2,15.2L15,11.2", "M3.5,7L6.5,4", "M20.5,7L17.5,4") }
    val Calendar by lazy {
        icon(
            "Calendar",
            "M6,5.5H18A2,2 0 0 1 20,7.5V18A2,2 0 0 1 18,20H6A2,2 0 0 1 4,18V7.5A2,2 0 0 1 6,5.5Z",
            "M4,10H20",
            "M8.5,3.5V7",
            "M15.5,3.5V7",
            "M8.5,14H8.6",
            "M12,14H12.1",
            "M15.5,14H15.6",
        )
    }
    val Copy by lazy {
        icon(
            "Copy",
            "M10,8.5H18A1.8,1.8 0 0 1 19.8,10.3V18.2A1.8,1.8 0 0 1 18,20H10A1.8,1.8 0 0 1 8.2,18.2V10.3A1.8,1.8 0 0 1 10,8.5Z",
            "M4.8,15.2A1.8,1.8 0 0 1 4.2,13.9V6A1.8,1.8 0 0 1 6,4.2H13.9A1.8,1.8 0 0 1 15.3,4.9",
        )
    }
    val Paste by lazy {
        icon(
            "Paste",
            "M8.5,5.5H7A2,2 0 0 0 5,7.5V18.5A2,2 0 0 0 7,20.5H17A2,2 0 0 0 19,18.5V7.5A2,2 0 0 0 17,5.5H15.5",
            "M10,3.5H14A1.5,1.5 0 0 1 15.5,5V7H8.5V5A1.5,1.5 0 0 1 10,3.5Z",
            "M9,12H15",
            "M9,16H13",
        )
    }
    val Refresh by lazy {
        icon(
            "Refresh",
            "M19.5,11A7.7,7.7 0 0 0 5.6,7.8L4.5,9",
            "M4.5,4.8V9H8.7",
            "M4.5,13A7.7,7.7 0 0 0 18.4,16.2L19.5,15",
            "M19.5,19.2V15H15.3",
        )
    }
    val Restore by lazy { icon("Restore", "M4.8,9A8,8 0 1 1 4,12.5", "M4.5,4.5V9H9", "M12,8.5V12.5L14.8,14.2") }
    val TrashSweep by lazy {
        icon(
            "TrashSweep",
            "M4,7H14",
            "M7,7V5H11V7",
            "M5,7L5.8,19H12.2L13,7",
            "M16.5,9.5H20.5",
            "M16,13.5H19.5",
            "M15.5,17.5H18",
        )
    }
    val TrashX by lazy { icon("TrashX", "M4.5,7H19.5", "M9,7V5H15V7", "M6.5,7L7.5,19.5H16.5L17.5,7", "M10,11.5L14,15.5", "M14,11.5L10,15.5") }
    val TrashRestore by lazy {
        icon(
            "TrashRestore",
            "M4.5,7H19.5",
            "M9,7V5H15V7",
            "M6.5,7L7.5,19.5H16.5L17.5,7",
            "M12,16.5V11",
            "M9.7,13L12,10.8L14.3,13",
        )
    }
    val CheckDouble by lazy { icon("CheckDouble", "M3,12.5L7.5,17L15.5,8", "M11.5,16L12.5,17L20.8,8") }
    val CheckCircle by lazy { icon("CheckCircle", "M12,3.8A8.2,8.2 0 1 0 12,20.2A8.2,8.2 0 1 0 12,3.8Z", "M8.3,12.3L11,15L15.8,9.6") }
    val CheckCircleFilled by lazy {
        punched("CheckCircleFilled", "M12,2.9A9.1,9.1 0 1 0 12,21.1A9.1,9.1 0 1 0 12,2.9ZM7.1,12.6L8.5,11.2L11,13.7L15.5,8.8L17,10.1L11.1,16.6Z")
    }
    val Circle by lazy { icon("Circle", "M12,3.8A8.2,8.2 0 1 0 12,20.2A8.2,8.2 0 1 0 12,3.8Z") }
    val Alert by lazy { icon("Alert", "M12,3.8A8.2,8.2 0 1 0 12,20.2A8.2,8.2 0 1 0 12,3.8Z", "M12,7.8V12.8", "M12,16V16.1") }
    val AlertFilled by lazy {
        punched(
            "AlertFilled",
            "M12,2.9A9.1,9.1 0 1 0 12,21.1A9.1,9.1 0 1 0 12,2.9ZM10.9,7H13.1L12.9,13.4H11.1ZM12,14.7A1.15,1.15 0 1 0 12,17A1.15,1.15 0 1 0 12,14.7Z",
        )
    }
    val Info by lazy { icon("Info", "M12,3.8A8.2,8.2 0 1 0 12,20.2A8.2,8.2 0 1 0 12,3.8Z", "M12,11.3V16.2", "M12,8V8.1") }
    val Block by lazy { icon("Block", "M12,3.8A8.2,8.2 0 1 0 12,20.2A8.2,8.2 0 1 0 12,3.8Z", "M6.2,6.2L17.8,17.8") }
    val Shield by lazy { icon("Shield", "M12,3.5L19,6V11.5C19,16 16,19.2 12,20.5C8,19.2 5,16 5,11.5V6Z") }
    val ShieldCheck by lazy { icon("ShieldCheck", "M12,3.5L19,6V11.5C19,16 16,19.2 12,20.5C8,19.2 5,16 5,11.5V6Z", "M8.8,12L11.2,14.4L15.4,9.8") }
    val Lock by lazy {
        icon(
            "Lock",
            "M7,10.5H17A1.8,1.8 0 0 1 18.8,12.3V18.7A1.8,1.8 0 0 1 17,20.5H7A1.8,1.8 0 0 1 5.2,18.7V12.3A1.8,1.8 0 0 1 7,10.5Z",
            "M8,10.5V7.8A4,4 0 0 1 16,7.8V10.5",
            "M12,14.5V16.5",
        )
    }
    val Key by lazy { icon("Key", "M8,11.5A4.2,4.2 0 1 0 8,19.9A4.2,4.2 0 1 0 8,11.5Z", "M11,12.7L19.5,4.2", "M16,7.7L18.8,10.5") }
    val Fingerprint by lazy {
        icon(
            "Fingerprint",
            "M6,8A7.8,7.8 0 0 1 18.5,8.6",
            "M4.8,14V12.2A7.2,7.2 0 0 1 12,5M19.2,12.2C19.2,14.5 19,16.2 18.6,17.8",
            "M8.3,18.5C8.6,16.5 8.6,14.5 8.6,12.2A3.4,3.4 0 0 1 15.4,12.2C15.4,15 15.2,17.5 14.6,19.8",
            "M12,12.2C12,15.3 11.8,18 11.2,20.6",
        )
    }
    val EyeOff by lazy {
        icon(
            "EyeOff",
            "M4,4.5L20,19.5",
            "M9.5,6.3A9.6,9.6 0 0 1 21,12A14,14 0 0 1 18.4,15.2",
            "M6.4,8A13.5,13.5 0 0 0 3,12A9.7,9.7 0 0 0 14.8,17.3",
            "M10,10.3A2.7,2.7 0 0 0 13.8,14",
        )
    }
    val StarFilled by lazy { solid("StarFilled", "M12,3.8L14.5,8.9L20.1,9.7L16.05,13.65L17,19.2L12,16.55L7,19.2L7.95,13.65L3.9,9.7L9.5,8.9Z") }
    val Pin by lazy { icon("Pin", "M9,4H15L14.3,10L17.5,13.5V15H6.5V13.5L9.7,10Z", "M12,15V20.5") }
    val PinFilled by lazy { solid("PinFilled", "M9,4H15L14.3,10L17.5,13.5V15H6.5V13.5L9.7,10Z", "M12,15V20.5") }
    val Bell by lazy { icon("Bell", "M6,16.5V11A6,6 0 0 1 18,11V16.5L19.5,18H4.5Z", "M10,20.5H14") }
    val BellOff by lazy { icon("BellOff", "M8,6.5A6,6 0 0 1 18,11V14", "M6,10.5V16.5L4.5,18H16.5", "M10,20.5H14", "M4,4L20,20") }
    val BellRing by lazy {
        icon(
            "BellRing",
            "M6,16.5V11A6,6 0 0 1 18,11V16.5L19.5,18H4.5Z",
            "M10,20.5H14",
            "M3.2,9.5A8.6,8.6 0 0 1 5.8,4.5",
            "M20.8,9.5A8.6,8.6 0 0 0 18.2,4.5",
        )
    }
    val Sms by lazy {
        icon(
            "Sms",
            "M7,4H17A4,4 0 0 1 21,8V13A4,4 0 0 1 17,17H11.5L7.5,20.2V17H7A4,4 0 0 1 3,13V8A4,4 0 0 1 7,4Z",
            "M8,10.5H8.1",
            "M12,10.5H12.1",
            "M16,10.5H16.1",
        )
    }
    val Chats by lazy {
        icon(
            "Chats",
            "M6,4H14A2.5,2.5 0 0 1 16.5,6.5V10A2.5,2.5 0 0 1 14,12.5H8.5L5.5,15V12.4A2.5,2.5 0 0 1 3.5,10V6.5A2.5,2.5 0 0 1 6,4Z",
            "M19.3,9A2.5,2.5 0 0 1 20.5,11.2V14.5A2.5,2.5 0 0 1 18.5,17V20L15.3,17H11.5A2.5,2.5 0 0 1 9.6,16",
        )
    }
    val ChatUnread by lazy {
        icon(
            "ChatUnread",
            "M13.5,4H7A4,4 0 0 0 3,8V13A4,4 0 0 0 7,17H7.5V20.2L11.5,17H17A4,4 0 0 0 21,13V10.5",
            "M19,3.4A2.1,2.1 0 1 0 19,7.6A2.1,2.1 0 1 0 19,3.4Z",
        )
    }
    val MailUnread by lazy {
        icon(
            "MailUnread",
            "M13.5,5.5H5.5A2,2 0 0 0 3.5,7.5V16.5A2,2 0 0 0 5.5,18.5H18.5A2,2 0 0 0 20.5,16.5V10.5",
            "M4,7.5L12,13L16,10.3",
            "M19,3.4A2.1,2.1 0 1 0 19,7.6A2.1,2.1 0 1 0 19,3.4Z",
        )
    }
    val MailRead by lazy {
        icon(
            "MailRead",
            "M3.5,10L12,4.5L20.5,10V17.5A2,2 0 0 1 18.5,19.5H5.5A2,2 0 0 1 3.5,17.5Z",
            "M3.8,10.5L12,15.5L20.2,10.5",
        )
    }
    val Robot by lazy {
        icon(
            "Robot",
            "M7.5,8.5H16.5A2.5,2.5 0 0 1 19,11V16.5A2.5,2.5 0 0 1 16.5,19H7.5A2.5,2.5 0 0 1 5,16.5V11A2.5,2.5 0 0 1 7.5,8.5Z",
            "M12,8.5V5.5",
            "M12,4V4.1",
            "M9.3,12.8V13.4",
            "M14.7,12.8V13.4",
            "M10,16H14",
            "M2.8,12.5V15",
            "M21.2,12.5V15",
        )
    }
    val Phone by lazy {
        icon(
            "Phone",
            "M8.4,4.2L10.2,8.3L8.2,10C9.3,12.5 11.5,14.7 14,15.8L15.7,13.8L19.8,15.6V18.2A1.9,1.9 0 0 1 17.8,20.1C10.4,19.6 4.4,13.6 3.9,6.2A1.9,1.9 0 0 1 5.8,4.2Z",
        )
    }
    val PhoneFilled by lazy {
        solid(
            "PhoneFilled",
            "M8.4,4.2L10.2,8.3L8.2,10C9.3,12.5 11.5,14.7 14,15.8L15.7,13.8L19.8,15.6V18.2A1.9,1.9 0 0 1 17.8,20.1C10.4,19.6 4.4,13.6 3.9,6.2A1.9,1.9 0 0 1 5.8,4.2Z",
        )
    }
    val Person by lazy { icon("Person", "M12,4A3.9,3.9 0 1 0 12,11.8A3.9,3.9 0 1 0 12,4Z", "M4.8,20A7.2,5.6 0 0 1 19.2,20") }
    val PersonAdd by lazy {
        icon(
            "PersonAdd",
            "M10,4.5A3.6,3.6 0 1 0 10,11.7A3.6,3.6 0 1 0 10,4.5Z",
            "M3.5,19.5A6.5,5.2 0 0 1 16.5,19.5",
            "M18.5,8V13",
            "M16,10.5H21",
        )
    }
    val People by lazy {
        icon(
            "People",
            "M9,5A3.3,3.3 0 1 0 9,11.6A3.3,3.3 0 1 0 9,5Z",
            "M3,19A6,5 0 0 1 15,19",
            "M15.5,5.3A3.2,3.2 0 0 1 15.8,11.4",
            "M17.3,14.4A5.2,5 0 0 1 21,19",
        )
    }
    val Contacts by lazy {
        icon(
            "Contacts",
            "M7.5,4H17A2,2 0 0 1 19,6V18A2,2 0 0 1 17,20H7.5A2,2 0 0 1 5.5,18V6A2,2 0 0 1 7.5,4Z",
            "M3.5,8.5H7",
            "M3.5,12H7",
            "M3.5,15.5H7",
            "M12.7,8A2,2 0 1 0 12.7,12A2,2 0 1 0 12.7,8Z",
            "M9.4,16A3.4,2.6 0 0 1 16,16",
        )
    }
    val IdCard by lazy {
        icon(
            "IdCard",
            "M5.5,6H18.5A2,2 0 0 1 20.5,8V16.5A2,2 0 0 1 18.5,18.5H5.5A2,2 0 0 1 3.5,16.5V8A2,2 0 0 1 5.5,6Z",
            "M8.7,9.3A1.7,1.7 0 1 0 8.7,12.7A1.7,1.7 0 1 0 8.7,9.3Z",
            "M6.2,15.8A2.7,2.1 0 0 1 11.2,15.8",
            "M14,10.5H17.5",
            "M14,14H16.5",
        )
    }
    val Category by lazy {
        icon(
            "Category",
            "M12,3.8L16,10H8Z",
            "M7.3,13.3A3.2,3.2 0 1 0 7.3,19.7A3.2,3.2 0 1 0 7.3,13.3Z",
            "M14.3,13.6H19.7V19.4H14.3Z",
        )
    }
    val Tag by lazy {
        icon(
            "Tag",
            "M4,5.5A1.5,1.5 0 0 1 5.5,4H12L20.2,12.2A1.6,1.6 0 0 1 20.2,14.4L14.4,20.2A1.6,1.6 0 0 1 12.2,20.2L4,12Z",
            "M8.3,8.3H8.4",
        )
    }
    val Bank by lazy { icon("Bank", "M12,3.8L20,8.5H4Z", "M6.5,11.5V16", "M10.2,11.5V16", "M13.8,11.5V16", "M17.5,11.5V16", "M4,19.5H20") }
    val Bolt by lazy { icon("Bolt", "M13,3.5L5.5,13.5H11L10.5,20.5L18.5,10.2H12.8Z") }
    val Wifi by lazy {
        icon(
            "Wifi",
            "M3.5,9.5A12.5,12.5 0 0 1 20.5,9.5",
            "M6.5,13A8,8 0 0 1 17.5,13",
            "M9.5,16.3A3.8,3.8 0 0 1 14.5,16.3",
            "M12,19.5V19.6",
        )
    }
    val Gauge by lazy { icon("Gauge", "M5.6,18.5A8.6,8.6 0 1 1 18.4,18.5", "M12,13L15.8,8.8", "M12,13V13.1") }
    val Sim by lazy {
        icon(
            "Sim",
            "M7.5,3.5H13.5L18,8V18.5A2,2 0 0 1 16,20.5H7.5A2,2 0 0 1 5.5,18.5V5.5A2,2 0 0 1 7.5,3.5Z",
            "M8.8,12H14.7V17H8.8Z",
            "M11.7,12V17",
        )
    }
    val Tune by lazy {
        icon(
            "Tune",
            "M5,4.5V10.5",
            "M5,15V19.5",
            "M12,4.5V7",
            "M12,11.5V19.5",
            "M19,4.5V12.5",
            "M19,17V19.5",
            "M3,12.8H7",
            "M10,9.2H14",
            "M17,14.8H21",
        )
    }
    val Filter by lazy { icon("Filter", "M4,5H20L14,12.5V19L10,17V12.5Z") }
    val SelectAll by lazy {
        icon(
            "SelectAll",
            "M4,8V6A2,2 0 0 1 6,4H8",
            "M16,4H18A2,2 0 0 1 20,6V8",
            "M20,16V18A2,2 0 0 1 18,20H16",
            "M8,20H6A2,2 0 0 1 4,18V16",
            "M8.3,12.2L11,14.9L15.8,9.5",
        )
    }
    val Share by lazy {
        icon(
            "Share",
            "M17.5,3.8A2.4,2.4 0 1 0 17.5,8.6A2.4,2.4 0 1 0 17.5,3.8Z",
            "M6.5,9.6A2.4,2.4 0 1 0 6.5,14.4A2.4,2.4 0 1 0 6.5,9.6Z",
            "M17.5,15.4A2.4,2.4 0 1 0 17.5,20.2A2.4,2.4 0 1 0 17.5,15.4Z",
            "M8.7,10.9L15.3,7.3",
            "M8.7,13.1L15.3,16.7",
        )
    }
    val Upload by lazy {
        icon(
            "Upload",
            "M12,15.5V4.5",
            "M7.5,8.8L12,4.5L16.5,8.8",
            "M4.5,15.5V18A1.8,1.8 0 0 0 6.3,19.8H17.7A1.8,1.8 0 0 0 19.5,18V15.5",
        )
    }
    val Download by lazy {
        icon(
            "Download",
            "M12,4.5V15.5",
            "M7.5,11.2L12,15.5L16.5,11.2",
            "M4.5,15.5V18A1.8,1.8 0 0 0 6.3,19.8H17.7A1.8,1.8 0 0 0 19.5,18V15.5",
        )
    }
    val FileUp by lazy {
        icon(
            "FileUp",
            "M7,3.5H13.5L18.5,8.5V18.5A2,2 0 0 1 16.5,20.5H7A2,2 0 0 1 5,18.5V5.5A2,2 0 0 1 7,3.5Z",
            "M13.3,3.8V8.7H18.2",
            "M11.8,17.5V12",
            "M9.4,14.2L11.8,11.8L14.2,14.2",
        )
    }
    val CloudUp by lazy {
        icon(
            "CloudUp",
            "M7.5,18A4,4 0 0 1 7,10A5.2,5.2 0 0 1 17,9.6A4.2,4.2 0 0 1 17,18",
            "M12,19.5V12.5",
            "M9.3,15L12,12.3L14.7,15",
        )
    }
    val PhoneDown by lazy {
        icon(
            "PhoneDown",
            "M8.5,3.5H15.5A2,2 0 0 1 17.5,5.5V18.5A2,2 0 0 1 15.5,20.5H8.5A2,2 0 0 1 6.5,18.5V5.5A2,2 0 0 1 8.5,3.5Z",
            "M12,7V14",
            "M9.3,11.5L12,14.2L14.7,11.5",
            "M10.8,17.5H13.2",
        )
    }
    val PhoneApp by lazy {
        icon(
            "PhoneApp",
            "M8.5,3.5H15.5A2,2 0 0 1 17.5,5.5V18.5A2,2 0 0 1 15.5,20.5H8.5A2,2 0 0 1 6.5,18.5V5.5A2,2 0 0 1 8.5,3.5Z",
            "M9.7,8.5H14.3V13H9.7Z",
            "M10.8,17.5H13.2",
        )
    }
    val Folder by lazy { icon("Folder", "M4,7A2,2 0 0 1 6,5H9.5L11.5,7.5H18A2,2 0 0 1 20,9.5V17A2,2 0 0 1 18,19H6A2,2 0 0 1 4,17Z", "M4,11H20") }
    val Package by lazy { icon("Package", "M12,3.5L19.5,7.5V16.5L12,20.5L4.5,16.5V7.5Z", "M4.8,7.7L12,11.6L19.2,7.7", "M12,11.6V20.2") }
    val Picture by lazy {
        icon(
            "Picture",
            "M6,4.5H18A2,2 0 0 1 20,6.5V17.5A2,2 0 0 1 18,19.5H6A2,2 0 0 1 4,17.5V6.5A2,2 0 0 1 6,4.5Z",
            "M9,8A1.5,1.5 0 1 0 9,11A1.5,1.5 0 1 0 9,8Z",
            "M4.3,17.5L9.5,13.8L12.5,16L16,12L19.8,16",
        )
    }
    val Clip by lazy { icon("Clip", "M18.5,11.5L12,18A4,4 0 0 1 6.3,12.3L13.5,5.1A2.7,2.7 0 0 1 17.3,8.9L10.2,16A1.3,1.3 0 0 1 8.3,14.1L14.5,7.9") }
    val Smile by lazy {
        icon(
            "Smile",
            "M12,3.8A8.2,8.2 0 1 0 12,20.2A8.2,8.2 0 1 0 12,3.8Z",
            "M8.3,14A4.4,4.4 0 0 0 15.7,14",
            "M9,9.3V9.9",
            "M15,9.3V9.9",
        )
    }
    val Hash by lazy { icon("Hash", "M9.5,4.5L7.5,19.5", "M16.5,4.5L14.5,19.5", "M5,9.3H20", "M4,14.7H19") }
    val TextSize by lazy { icon("TextSize", "M3.5,18.5L9,5.5L14.5,18.5", "M5.6,13.8H12.4", "M14.8,18.5L17.6,11.5L20.5,18.5", "M15.8,16.2H19.4") }
    val Palette by lazy {
        icon(
            "Palette",
            "M12,3.8A8.2,8.2 0 1 0 12,20.2C13.6,20.2 14,19 13.3,17.8C12.6,16.4 13.4,15 15,15H17.2A3,3 0 0 0 20.2,12C20.2,7.5 16.5,3.8 12,3.8Z",
            "M7.7,12V12.1",
            "M9.7,8.3V8.4",
            "M14.3,8.3V8.4",
        )
    }
    val Moon by lazy { icon("Moon", "M19.8,14.2A8.2,8.2 0 0 1 9.8,4.2A8.2,8.2 0 1 0 19.8,14.2Z") }
    val MoonSleep by lazy { icon("MoonSleep", "M18.5,15.2A7.8,7.8 0 0 1 8.8,5.5A7.8,7.8 0 1 0 18.5,15.2Z", "M14.5,4H19.5L14.5,9.5H19.5") }
    val Sun by lazy {
        icon(
            "Sun",
            "M12,8A4,4 0 1 0 12,16A4,4 0 1 0 12,8Z",
            "M12,3V4.5",
            "M12,19.5V21",
            "M3,12H4.5",
            "M19.5,12H21",
            "M5.6,5.6L6.7,6.7",
            "M17.3,17.3L18.4,18.4",
            "M5.6,18.4L6.7,17.3",
            "M17.3,6.7L18.4,5.6",
        )
    }
    val Burst by lazy {
        icon(
            "Burst",
            "M12,3L14.2,5.3L17.4,4.8L17.9,8L20.8,9.4L19.3,12.2L20.8,15L17.9,16.4L17.4,19.6L14.2,19.1L12,21.4L9.8,19.1L6.6,19.6L6.1,16.4L3.2,15L4.7,12.2L3.2,9.4L6.1,8L6.6,4.8L9.8,5.3Z",
            "M12,8.3V12.8",
            "M12,15.8V15.9",
        )
    }
    val Code by lazy { icon("Code", "M8,7.5L3.5,12L8,16.5", "M16,7.5L20.5,12L16,16.5", "M13.5,5.5L10.5,18.5") }
    val Bug by lazy {
        icon(
            "Bug",
            "M12,8A4.5,4.5 0 0 1 16.5,12.5V15A4.5,4.5 0 0 1 7.5,15V12.5A4.5,4.5 0 0 1 12,8Z",
            "M9.3,8.7A2.8,2.8 0 0 1 14.7,8.7",
            "M12,12V19.5",
            "M7.5,13.8H4",
            "M16.5,13.8H20",
            "M8,10.8L5,8.5",
            "M16,10.8L19,8.5",
            "M8.2,17L5.5,19.5",
            "M15.8,17L18.5,19.5",
        )
    }
    val Chart by lazy { icon("Chart", "M4.5,19.5H19.5", "M7,16V11.5", "M12,16V5", "M17,16V8.5") }
    val Compress by lazy { icon("Compress", "M12,3.5V9", "M9.2,6.5L12,9.2L14.8,6.5", "M12,20.5V15", "M9.2,17.5L12,14.8L14.8,17.5", "M4.5,12H19.5") }
    val Broom by lazy {
        icon(
            "Broom",
            "M18.5,3.5L13,10.5",
            "M9.5,9.5L15,14",
            "M9.5,9.5C7.5,12.5 5.5,14 3.8,14.6C5.5,17.8 8.5,20 12,20.5C13.8,18.8 14.8,16.5 15,14",
            "M8.3,18.7L10.2,16",
        )
    }
    val Unarchive by lazy {
        icon(
            "Unarchive",
            "M4,6.5A1.5,1.5 0 0 1 5.5,5H18.5A1.5,1.5 0 0 1 20,6.5V7.5A1.5,1.5 0 0 1 18.5,9H5.5A1.5,1.5 0 0 1 4,7.5Z",
            "M5.5,9V17.5A1.5,1.5 0 0 0 7,19H17A1.5,1.5 0 0 0 18.5,17.5V9",
            "M12,16.3V11.5", "M9.8,13.5L12,11.3L14.2,13.5",
        )
    }
}

package dev.saged.barq.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import dev.saged.barq.R
import dev.saged.barq.data.db.Category
import dev.saged.barq.data.db.ConversationEntity
import dev.saged.barq.data.settings.AppSettings
import dev.saged.barq.data.settings.ThemeMode
import dev.saged.barq.ui.components.ConversationRow
import dev.saged.barq.ui.components.PillNav
import dev.saged.barq.ui.components.PillNavItem
import dev.saged.barq.ui.components.SystemBarsFrame
import dev.saged.barq.ui.components.contentSheet
import dev.saged.barq.ui.icons.BIcons
import dev.saged.barq.ui.inbox.SearchField
import dev.saged.barq.ui.theme.BarqTheme
import dev.saged.barq.ui.theme.barColor
import dev.saged.barq.ui.theme.navBandColor
import dev.saged.barq.ui.theme.statusBandColor
import dev.saged.barq.ui.thread.Composer
import dev.saged.barq.ui.thread.SmsCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration
import kotlin.math.abs

/**
 * The app under real system insets (status bar, three-button navigation bar, keyboard, landscape
 * side bar and cut-out): nothing is drawn under the bars, nothing is padded twice. The images get
 * a drawn clock, battery and buttons so they read like the phone.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-ldrtl-w400dp-h860dp-xhdpi", application = Application::class)
class SystemBarsTest {
    private class Bars(val top: Int, val bottom: Int, val ime: Int = 0, val right: Int = 0, val cutoutLeft: Int = 0)

    private val bounds = HashMap<String, RectF>()
    private var statusArgb = 0
    private var navArgb = 0

    private fun Modifier.mark(name: String) = onGloballyPositioned { c ->
        c.boundsInWindow().let { bounds[name] = RectF(it.left, it.top, it.right, it.bottom) }
    }

    private fun shoot(name: String, bars: Bars, dark: Boolean = false, content: @Composable () -> Unit): Bitmap {
        bounds.clear()
        val controller = Robolectric.buildActivity(ComponentActivity::class.java)
        val activity = controller.get()
        Settings.Global.putFloat(activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        controller.setup()
        WindowCompat.setDecorFitsSystemWindows(activity.window, false)
        activity.setContent {
            BarqTheme(AppSettings(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT)) {
                val status = statusBandColor()
                val nav = navBandColor()
                statusArgb = status.toArgb(); navArgb = nav.toArgb()
                SystemBarsFrame(status, nav, Modifier.background(barColor())) { content() }
            }
        }
        repeat(5) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50)) }
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, bars.top, 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, bars.right, bars.bottom))
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(bars.cutoutLeft, 0, 0, 0))
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, bars.ime))
            .setVisible(WindowInsetsCompat.Type.ime(), bars.ime > 0)
            .build()
        ViewCompat.dispatchApplyWindowInsets(activity.window.decorView, insets)
        repeat(20) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100)); Thread.sleep(10) }
        val view = activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        controller.pause().stop().destroy()
        val file = File(File("build/snapshots").apply { mkdirs() }, "$name.png")
        phone(bmp.copy(Bitmap.Config.ARGB_8888, true), bars).let { b -> file.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        return bmp
    }

    /** Draws what the phone itself puts on the bands, in the colour Android would pick for them. */
    private fun phone(b: Bitmap, bars: Bars): Bitmap {
        val c = Canvas(b)
        fun ink(argb: Int) = if (Color(argb).luminance() > 0.5f) 0xFF1B1B1F.toInt() else 0xFFF4F4F6.toInt()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink(statusArgb); textSize = bars.top * 0.42f; typeface = Typeface.DEFAULT_BOLD }
        val y = bars.top * 0.66f
        c.drawText("11:47", 36f, y, p)
        val w = b.width.toFloat()
        c.drawRoundRect(RectF(w - 92f, bars.top * 0.32f, w - 40f, bars.top * 0.7f), 6f, 6f, p.apply { style = Paint.Style.STROKE; strokeWidth = 3f })
        c.drawRect(RectF(w - 88f, bars.top * 0.32f + 4f, w - 58f, bars.top * 0.7f - 4f), p.apply { style = Paint.Style.FILL })
        c.drawRect(RectF(w - 38f, bars.top * 0.44f, w - 34f, bars.top * 0.58f), p)
        for (i in 0..3) c.drawRect(RectF(w - 150f + i * 12f, y - 6f - i * 7f, w - 142f + i * 12f, y), p)
        if (bars.bottom > 0 && bars.ime == 0) {
            val n = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink(navArgb); style = Paint.Style.STROKE; strokeWidth = 4f }
            val cy = b.height - bars.bottom / 2f
            c.drawCircle(w / 2, cy, 15f, n)
            c.drawRoundRect(RectF(w * 0.22f - 14, cy - 14, w * 0.22f + 14, cy + 14), 4f, 4f, n)
            c.drawLine(w * 0.78f + 10, cy - 14, w * 0.78f - 10, cy, n); c.drawLine(w * 0.78f - 10, cy, w * 0.78f + 10, cy + 14, n)
        }
        if (bars.ime > 0) {
            val k = Paint().apply { color = 0xFFD5D8DE.toInt() }
            c.drawRect(0f, (b.height - bars.ime).toFloat(), w, b.height.toFloat(), k)
            val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF5E6168.toInt(); textSize = 34f; textAlign = Paint.Align.CENTER }
            c.drawText("لوحة المفاتيح", w / 2, b.height - bars.ime / 2f, t)
        }
        return b
    }

    private val people = listOf(
        "محمود أبو شمالة" to "وصلت الطلبية، تعال خذها قبل المغرب", "منصة التسجيل" to "رمز الدخول 482913 لا تشاركه مع أحد",
        "عبد الرحمن العبادلة" to "وين صرت؟ إلك ساعة بتقول جاي", "بنك فلسطين" to "إيداع 450 شيكل، الرصيد 2310",
        "رؤى" to "تمام، بكرة الصبح", "0567555021" to "اتصل فيّ لما تفضى", "شركة الاتصالات" to "جدّد حزمتك واحصل على 5 جيجا",
        "أم محمد" to "جبتلك الأغراض", "سامي" to "بعتلك الملف على الإيميل", "ليلى" to "شكراً كثير", "مكتب البريد" to "طردك جاهز للاستلام",
        "آخر محادثة" to "هذا آخر صف في القائمة ويجب أن يظهر كاملاً",
    )

    @Composable
    private fun Inbox() = Scaffold(
        containerColor = barColor(),
        topBar = { androidx.compose.foundation.layout.Box(Modifier.mark("top")) { SearchField("", false, {}, {}) { IconButton({}) { Icon(BIcons.More, null) } } } },
        bottomBar = {
            PillNav(
                listOf(
                    PillNavItem(BIcons.Messages, stringResource(R.string.inbox_title), true) {},
                    PillNavItem(BIcons.Star, stringResource(R.string.starred_title), false) {},
                    PillNavItem(BIcons.Archive, stringResource(R.string.archive), false) {},
                    PillNavItem(BIcons.Settings, stringResource(R.string.settings), false) {},
                ),
                Modifier.mark("nav"),
            )
        },
    ) { padding ->
        // مقلوبة: آخر محادثة ملتصقة بأسفل القائمة دائماً، أي القائمة ممرّرة إلى نهايتها
        LazyColumn(Modifier.contentSheet(padding).mark("sheet"), reverseLayout = true) {
            itemsIndexed(people.reversed()) { r, (name, text) ->
                val i = people.lastIndex - r
                ConversationRow(
                    ConversationEntity(threadId = i + 1L, addresses = "0599$i", displayName = name, snippet = text, date = 1_766_000_000_000 - i * 3_600_000L, category = Category.PERSONAL),
                    AppSettings(), selected = false, onClick = {}, onLongClick = {},
                    modifier = if (i == people.lastIndex) Modifier.mark("last") else Modifier,
                )
            }
        }
    }

    @Composable
    private fun Chat() = Scaffold(
        containerColor = barColor(),
        bottomBar = {
            androidx.compose.foundation.layout.Box(Modifier.mark("composer")) {
                Composer("بوصلك بعد شوي", SmsCount(1, 146), true, emptyList(), emptyList(), -1, {}, {}, onPickSim = {}, onSchedule = {}, onSend = {})
            }
        },
    ) { padding ->
        imeSeen = androidx.compose.foundation.layout.WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current)
        androidx.compose.foundation.layout.Box(Modifier.contentSheet(padding).fillMaxSize())
    }
    private var imeSeen = -1

    private fun near(a: Float, b: Float) = abs(a - b) <= 1.5f

    @Test fun inboxSitsBetweenTheBands() {
        val bars = Bars(top = 72, bottom = 96)
        val b = shoot("bars-inbox", bars) { Inbox() }
        val h = b.height.toFloat()
        // الرأس يبدأ تحت حزام الحالة مباشرة، والشريط السفلي ينتهي فوق حزام الأزرار مباشرة: لا هامش مضاعف
        assertTrue("top ${bounds["top"]}", near(bounds.getValue("top").top, bars.top.toFloat()))
        assertTrue("nav ${bounds["nav"]}", near(bounds.getValue("nav").bottom, h - bars.bottom))
        // آخر صف كامل فوق الشريط السفلي
        val last = bounds.getValue("last")
        assertTrue("last $last nav ${bounds["nav"]}", last.bottom <= bounds.getValue("nav").top + 0.5f && last.height() > 100f)
        // الحزامان بلونهما الصلب، والعلوي أغمق من الرأس
        assertEquals(statusArgb, b.getPixel(b.width / 2, bars.top / 2))
        assertEquals(navArgb, b.getPixel(b.width / 2, b.height - bars.bottom / 2))
        assertTrue(Color(statusArgb).luminance() < Color(b.getPixel(b.width / 2, bars.top + 4)).luminance())
    }

    @Test fun darkToo() {
        val bars = Bars(top = 72, bottom = 96)
        val b = shoot("bars-inbox-dark", bars, dark = true) { Inbox() }
        assertEquals(statusArgb, b.getPixel(b.width / 2, bars.top / 2))
        assertTrue(Color(statusArgb).luminance() < Color(b.getPixel(b.width / 2, bars.top + 4)).luminance())
        assertTrue(bounds.getValue("last").bottom <= bounds.getValue("nav").top + 0.5f)
    }

    @Test fun theKeyboardRaisesTheComposerOnce() {
        val plain = Bars(top = 72, bottom = 96)
        val b0 = shoot("bars-chat", plain) { Chat() }
        val c0 = bounds.getValue("composer")
        // بلا لوحة مفاتيح: يجلس على حزام الأزرار مباشرة
        assertTrue("composer $c0", near(c0.bottom, b0.height.toFloat() - plain.bottom))
        val tall = c0.height()
        val kb = Bars(top = 72, bottom = 96, ime = 620)
        val b1 = shoot("bars-keyboard", kb) { Chat() }
        // مع اللوحة: أعلاه فوق اللوحة بمقدار ارتفاعه نفسه، لا أكثر (حزام الأزرار لا يُضاف إلى ارتفاع اللوحة)
        assertTrue("ime $imeSeen composer ${bounds["composer"]}", near(bounds.getValue("composer").top, b1.height - kb.ime - tall))
    }

    @Test @Config(qualifiers = "ar-ldrtl-w860dp-h400dp-xhdpi")
    fun landscapeKeepsClearOfTheSideBarAndCutout() {
        val bars = Bars(top = 48, bottom = 0, right = 96, cutoutLeft = 64)
        val b = shoot("bars-landscape", bars) { Inbox() }
        val sheet = bounds.getValue("sheet")
        assertTrue("sheet $sheet", sheet.left >= 64f && sheet.right <= b.width - 96f)
        assertTrue(near(bounds.getValue("nav").bottom, b.height.toFloat()))
    }

    /** Guards the rule in code: whatever screen or window is added later stays inside the bands. */
    @Test fun everyWindowStaysInsideTheBands() {
        val src = File("src/main/java").walkTopDown().filter { it.extension == "kt" }.associate { it.name to it.readText() }
        assertTrue("MainActivity wraps the app in SystemBarsFrame", src.getValue("MainActivity.kt").contains("SystemBarsFrame("))
        val bad = src.flatMap { (name, text) ->
            buildList {
                Regex("""ModalBottomSheet\(""").findAll(text).forEach { m ->
                    if (!text.substring(m.range.first, minOf(text.length, m.range.first + 400)).contains("contentWindowInsets")) add("$name: sheet without contentWindowInsets")
                }
                if (text.contains("decorFitsSystemWindows = false") && !text.contains("SystemBarsFrame(")) add("$name: full-screen dialog without SystemBarsFrame")
                if (name != "SystemBarsFrame.kt" && Regex("""WindowInsets\.(statusBars|navigationBars|systemBars)\b""").containsMatchIn(text)) add("$name: own system-bar insets (the frame owns them)")
            }
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }
}

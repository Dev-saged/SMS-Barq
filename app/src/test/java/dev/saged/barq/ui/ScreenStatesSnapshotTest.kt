package dev.saged.barq.ui

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.provider.Settings
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.saged.barq.R
import dev.saged.barq.data.db.Category
import dev.saged.barq.data.db.MessageEntity
import dev.saged.barq.data.db.Box as MsgBox
import dev.saged.barq.data.contacts.ContactInfo
import dev.saged.barq.ui.thread.MessageBubble
import dev.saged.barq.ui.thread.PhoneSheetContent
import dev.saged.barq.ui.thread.LinkSheetContent
import dev.saged.barq.ui.inbox.SearchQuickBar
import dev.saged.barq.data.db.SearchHit
import dev.saged.barq.data.db.ConversationEntity
import dev.saged.barq.data.settings.AppSettings
import dev.saged.barq.ui.components.ConversationRow
import dev.saged.barq.ui.components.contentSheet
import dev.saged.barq.ui.components.EmptyScene
import dev.saged.barq.ui.components.ListSkeleton
import dev.saged.barq.ui.components.PillNav
import dev.saged.barq.ui.components.PillNavItem
import dev.saged.barq.ui.components.ThreadSkeleton
import dev.saged.barq.ui.icons.BIcons
import dev.saged.barq.ui.settings.ClickRow
import dev.saged.barq.ui.settings.SettingsGroup
import dev.saged.barq.ui.settings.SwitchRow
import dev.saged.barq.ui.theme.BarqTheme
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

/** Draws the shared states at normal and 200% text, into build/snapshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-ldrtl-w400dp-h860dp-xhdpi", application = android.app.Application::class)
class ScreenStatesSnapshotTest {

    private fun shoot(name: String, fontScale: Float = 1f, dark: Boolean = false, content: @Composable () -> Unit) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java)
        val activity: Activity = controller.get()
        Settings.Global.putFloat(activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        controller.setup()
        (activity as ComponentActivity).setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale)) {
                BarqTheme(AppSettings(themeMode = if (dark) dev.saged.barq.data.settings.ThemeMode.DARK else dev.saged.barq.data.settings.ThemeMode.LIGHT)) {
                    androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.background) { Column(Modifier.fillMaxSize()) { content() } }
                }
            }
        }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        val view: View = activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        val out = File("build/snapshots").apply { mkdirs() }
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val colors = HashSet<Int>()
        for (x in 0 until bmp.width step 7) for (y in 0 until bmp.height step 7) colors += bmp.getPixel(x, y)
        assertTrue("$name is blank", colors.size > 3)
        controller.pause().stop().destroy()
    }

    @Composable
    private fun Rows() {
        val now = System.currentTimeMillis()
        listOf(
            ConversationEntity(threadId = 1, addresses = "0599123456", displayName = "محمود أبو شمالة", snippet = "وصلت الطلبية، تعال خذها قبل المغرب", date = now, unreadCount = 3),
            ConversationEntity(threadId = 2, addresses = "Bank", displayName = "بنك فلسطين", snippet = "تم إيداع 450 شيكل في حسابك", date = now - 3_600_000, category = Category.BANK, muted = true),
            ConversationEntity(threadId = 3, addresses = "0567654321", displayName = "0567654321", snippet = "تمام، بكرة الصبح", date = now - 90_000_000, pinned = true),
        ).forEach { ConversationRow(it, AppSettings(), selected = it.threadId == 3L, onClick = {}, onLongClick = {}, onAvatarClick = {}) }
    }

    @Composable
    private fun Nav() = PillNav(
        listOf(
            PillNavItem(BIcons.Messages, stringResource(R.string.inbox_title), true) {},
            PillNavItem(BIcons.Star, stringResource(R.string.starred_title), false) {},
            PillNavItem(BIcons.Archive, stringResource(R.string.archive), false) {},
            PillNavItem(BIcons.Settings, stringResource(R.string.settings), false) {},
        ),
    )

    @Composable
    private fun SettingsPart() = Column(Modifier.padding(16.dp)) {
        SettingsGroup(stringResource(R.string.group_appearance)) {
            ClickRow(BIcons.Moon, stringResource(R.string.theme), stringResource(R.string.language_system)) {}
            SwitchRow(BIcons.NavBar, stringResource(R.string.pill_nav), stringResource(R.string.pill_nav_sub), true) {}
        }
    }

    @Composable
    private fun FullInbox(search: Boolean = true) {
        if (search) dev.saged.barq.ui.inbox.SearchField("", false, {}, {}) {
            androidx.compose.material3.IconButton({}) { androidx.compose.material3.Icon(BIcons.More, null) }
        }
        dev.saged.barq.ui.inbox.FilterChips(null, {}, false, 4, {}, 2, {})
        val now = 1_766_000_000_000
        fun c(id: Long, name: String, text: String, unread: Int = 0, cat: Category = Category.PERSONAL, addr: String = "0599123456", mine: Boolean = false, muted: Boolean = false, pinned: Boolean = false) =
            ConversationEntity(threadId = id, addresses = addr, displayName = name, snippet = text, date = now - id * 9_000_000, unreadCount = unread, category = cat, lastFromMe = mine, muted = muted, pinned = pinned)
        listOf(
            c(1, "محمود أبو شمالة", "وصلت الطلبية، تعال خذها قبل المغرب", 3),
            c(2, "منصة التسجيل", "رمز الدخول 482913 لا تشاركه مع أحد", 1, Category.OTP, "Tasjeel"),
            c(3, "عبد الرحمن محمد عبد الفتاح أبو العبادلة", "مُحَمَّد إ أ آ ة ى: وين صرت؟ إلك ساعة بتقول جاي عالطريق", 120, muted = true),
            c(4, "بنك الساحل", "إيداع 450 شيكل، الرصيد 2310", cat = Category.BANK, addr = "Bank", muted = true),
            c(5, "ص", "تمام", mine = true),
            c(6, "0567555021", "https://example.ps/محل Al-Nour 24 · طلب #1045-B", addr = "0567555021", pinned = true),
            c(7, "شركة الاتصالات", "جدّد حزمتك اليوم واحصل على 5 جيجا إضافية", 1, Category.OFFERS, "Jawwal"),
        ).forEach { ConversationRow(it, AppSettings(), selected = false, onClick = {}, onLongClick = {}, onCopyCode = {}) }
    }

    @Composable
    private fun Chat(composer: Boolean = true) {
        val t = 1_766_000_000_000
        fun m(id: Long, body: String, mine: Boolean, at: Long, delivered: Boolean = false, box: Int = if (mine) MsgBox.SENT else MsgBox.INBOX) = MessageEntity(
            id = id, threadId = 1, address = "0599555214", body = body, date = at, box = box,
            deliveryStatus = if (delivered) dev.saged.barq.data.db.DeliveryStatus.DELIVERED else dev.saged.barq.data.db.DeliveryStatus.NONE,
        )
        val all = listOf(
            m(1, "بدي طلبية الطحين، قديش الشوال؟", true, t, true), m(2, "الشوال بـ95، بوصلك بكرة إذا فتح الطريق", false, t + 400_000),
            m(3, "تمام، احجزلي اثنين", true, t + 900_000, box = MsgBox.FAILED),
            m(7, "رقمي الجديد 0599555780 احفظه", true, t + 1_000_000).copy(deliveryStatus = dev.saged.barq.data.db.DeliveryStatus.FAILED),
            m(4, "وصلت الطلبية", false, t + 5_000_000), m(5, "إذا ما لقيتني احكي مع أخوي 0599555780", false, t + 5_010_000), m(6, "رمزك 482913", false, t + 5_020_000).copy(otp = "482913"),
        )
        dev.saged.barq.ui.thread.DayHeader("الجمعة")
        all.forEachIndexed { i, x ->
            if (x.id == 4L) dev.saged.barq.ui.thread.NewMessagesDivider(3)
            MessageBubble(x, AppSettings(), false, {}, {}, {}, joinsOlder = i > 4, joinsNewer = i in 3..5, marks = listOf("الجديد"))
        }
        if (composer) dev.saged.barq.ui.thread.Composer("", dev.saged.barq.ui.thread.SmsCount(0, 0), true, listOf("السلام عليكم", "بحكي معك بعدين"), emptyList(), -1, {}, {}, listOf("جاي الآن", "بعد ساعة"), onPickSim = {}, onSchedule = {}, onSend = {})
    }

    @Composable
    private fun Sections() = Column(Modifier.padding(16.dp)) {
        dev.saged.barq.ui.settings.SettingsSearchField("") {}
        SettingsGroup("") {
            dev.saged.barq.ui.settings.SettingsSection.entries.forEachIndexed { i, it ->
                if (i > 0) dev.saged.barq.ui.settings.RowDivider()
                ClickRow(it.icon(), stringResource(it.title), "الرد التلقائي: متوقف · مجموعات الإرسال") {}
            }
        }
    }

    /** The frame every screen has: bars in one tone, the content on its own sheet between them. */
    @Composable
    private fun Framed(top: @Composable () -> Unit, bottom: @Composable () -> Unit, body: @Composable () -> Unit) =
        androidx.compose.material3.Scaffold(containerColor = dev.saged.barq.ui.theme.barColor(), topBar = top, bottomBar = bottom) { p ->
            Column(with(Modifier) { contentSheet(p) }) { body() }
        }

    @Composable
    private fun InboxFrame(nav: Boolean) = Framed(
        { dev.saged.barq.ui.inbox.SearchField("", false, {}, {}) { androidx.compose.material3.IconButton({}) { androidx.compose.material3.Icon(BIcons.More, null) } } },
        { if (nav) Nav() },
    ) { FullInbox(search = false) }

    @Composable
    private fun ChatFrame() = Framed({
        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
        androidx.compose.material3.TopAppBar(
            title = { androidx.compose.material3.Text("محمود أبو شمالة") },
            colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(containerColor = dev.saged.barq.ui.theme.barColor()),
        )
    }, {
        dev.saged.barq.ui.thread.Composer(
            "إن شاء", dev.saged.barq.ui.thread.SmsCount(1, 64), true, listOf("السلام عليكم"), emptyList(), -1, {}, {},
            completions = listOf("الله بكرة بكون عندك", "الله خير").map { dev.saged.barq.domain.Completion("إن شاء $it", it) },
            onPickSim = {}, onSchedule = {}, onSend = {},
        )
    }) { Chat(composer = false) }

    @Test fun frameInbox() = shoot("f-inbox") { InboxFrame(false) }
    @Test fun frameInboxNav() = shoot("f-inbox-nav") { InboxFrame(true) }
    @Test fun frameInboxNavDark() = shoot("f-inbox-nav-dark", dark = true) { InboxFrame(true) }
    @Test fun frameSuggest() = shoot("f-suggest") {
        Framed({ Column(Modifier.padding(24.dp)) {} }, {
            dev.saged.barq.ui.thread.Composer("", dev.saged.barq.ui.thread.SmsCount(0, 0), true, listOf("السلام عليكم", "بحكي معك بعدين"), emptyList(), -1, {}, {}, listOf("بالشغل بخلص وبحكي معك", "جاي الآن"), onPickSim = {}, onSchedule = {}, onSend = {})
        }) { SettingsPart() }
    }
    @Test fun frameChat() = shoot("f-chat") { ChatFrame() }
    @Test fun frameChatDark() = shoot("f-chat-dark", dark = true) { ChatFrame() }
    @Test fun fullInbox() = shoot("n-inbox") { FullInbox() }
    @Test fun fullInboxDark() = shoot("n-inbox-dark", dark = true) { FullInbox() }
    @Test fun chat() = shoot("n-chat") { Chat() }
    @Test fun chatDark() = shoot("n-chat-dark", dark = true) { Chat() }
    @Test fun sections() = shoot("n-sections") { Sections() }
    @Test fun sectionsDark() = shoot("n-sections-dark", dark = true) { Sections() }
    @Test fun sectionsLarge() = shoot("n-sections-200", 2f) { Sections() }
    @Test @Config(qualifiers = "ar-ldrtl-w320dp-h1100dp-xhdpi") fun inboxSmallLarge() = shoot("n-inbox-320-200", 2f) { FullInbox() }
    @Test fun inbox() = shoot("inbox") { Rows(); Nav(); EmptyScene(BIcons.Sms, stringResource(R.string.empty_inbox), stringResource(R.string.empty_inbox_text)) }
    @Test fun inboxLarge() = shoot("inbox-200", 2f) { Rows(); Nav() }
    @Test fun loading() = shoot("loading") { ListSkeleton(4); ThreadSkeleton() }
    @Test fun failedEmptyLarge() = shoot("failed-empty-200", 2f) { EmptyScene(BIcons.CheckCircle, stringResource(R.string.failed_empty), stringResource(R.string.failed_empty_text)) }
    @Test fun settings() = shoot("settings") { SettingsPart(); EmptyScene(BIcons.Search, stringResource(R.string.empty_filtered), stringResource(R.string.settings_empty_text)) }
    @Test fun lists() = shoot("lists") {
        Column(Modifier.padding(16.dp)) {
            dev.saged.barq.ui.settings.ListCard("0599123456", "بنوك", onClick = {}) {}
            dev.saged.barq.ui.settings.ListCard("بنك فلسطين") {}
        }
        dev.saged.barq.ui.settings.EmptyHint(stringResource(R.string.group_empty), BIcons.People, stringResource(R.string.group_empty_text))
    }
    @Test fun foldersLarge() = shoot("folders-200", 2f) {
        EmptyScene(BIcons.Trash, stringResource(R.string.bin_empty), stringResource(R.string.bin_empty_text))
        EmptyScene(BIcons.Star, stringResource(R.string.starred_empty_title), stringResource(R.string.starred_empty))
    }
    @Test fun phoneInMessage() = shoot("phone") {
        val msg = MessageEntity(threadId = 1, address = "0597857250", body = "تواصل مع المكتب على 0599123456 أو +972567000111، الكود 482913", date = 1_766_000_000_000, box = MsgBox.INBOX)
        Column(Modifier.padding(16.dp)) { MessageBubble(msg, AppSettings(), false, {}, {}, {}) }
        PhoneSheetContent("0599123456", null) {}
        PhoneSheetContent("+972567000111", ContactInfo(1, null, "أبو محمد — المكتب", null, "+972567000111")) {}
    }
    @Test fun linksAndSearch() = shoot("links-search") {
        val hits = listOf(
            SearchHit(1, 10, "0599", "الفاتورة جاهزة على الرابط", 1_766_000_000_000, MsgBox.INBOX, "شركة الكهرباء", "0599", Category.PERSONAL),
            SearchHit(2, 10, "0599", "تذكير الفاتورة", 1_765_000_000_000, MsgBox.INBOX, "شركة الكهرباء", "0599", Category.PERSONAL),
            SearchHit(3, 11, "0598", "أرسلت لك الفاتورة", 1_764_000_000_000, MsgBox.INBOX, "أبو محمد", "0598", Category.PERSONAL),
        )
        SearchQuickBar(hits, true, dev.saged.barq.domain.SearchPeriod.WEEK, 11, {}, {})
        val msg = MessageEntity(threadId = 1, address = "0599", body = "الفاتورة جاهزة: https://pay.example.ps/bill/48291 والكود 482913", date = 1_766_000_000_000, box = MsgBox.INBOX)
        Column(Modifier.padding(16.dp)) { MessageBubble(msg, AppSettings(), false, {}, {}, {}, marks = listOf("الفاتوره")) }
        LinkSheetContent("https://pay.example.ps/bill/48291") {}
    }
    @Test fun toNewest() = shoot("to-newest") {
        androidx.compose.foundation.layout.Row(Modifier.padding(24.dp)) {
            dev.saged.barq.ui.thread.ToNewestButton(true, false) {}
            dev.saged.barq.ui.thread.ToNewestButton(true, true) {}
        }
        dev.saged.barq.ui.components.UnreadBadge(3)
        dev.saged.barq.ui.components.UnreadBadge(120)
    }
    @Test fun phoneLarge() = shoot("phone-200", 2f) { PhoneSheetContent("0599123456", null) {} }
    @Test fun settingsLarge() = shoot("settings-200", 2f) { SettingsPart() }
}

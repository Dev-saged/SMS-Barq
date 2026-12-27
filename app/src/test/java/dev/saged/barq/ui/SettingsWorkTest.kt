package dev.saged.barq.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import dev.saged.barq.data.BlockList
import dev.saged.barq.data.ConversationRepository
import dev.saged.barq.data.ProviderLock
import dev.saged.barq.data.backup.toBackup
import dev.saged.barq.data.backup.toSettings
import dev.saged.barq.data.contacts.ContactsRepository
import dev.saged.barq.data.contacts.PhoneGroups
import dev.saged.barq.data.db.BarqDatabase
import dev.saged.barq.data.db.Box
import dev.saged.barq.data.db.Category
import dev.saged.barq.data.db.ConversationEntity
import dev.saged.barq.data.db.MessageEntity
import dev.saged.barq.data.settings.AppSettings
import dev.saged.barq.data.settings.AutoReplyMode
import dev.saged.barq.data.settings.SettingsRepository
import dev.saged.barq.data.settings.ThemeMode
import dev.saged.barq.data.telephony.TelephonyProvider
import dev.saged.barq.domain.AutoReplyEngine
import dev.saged.barq.domain.ReplyEngine
import dev.saged.barq.notifications.Notifier
import dev.saged.barq.sms.ScheduleManager
import dev.saged.barq.ui.settings.AutoReplyScreen
import dev.saged.barq.ui.settings.BlockedScreen
import dev.saged.barq.ui.settings.GroupScreen
import dev.saged.barq.ui.settings.GroupsScreen
import dev.saged.barq.ui.settings.GroupsViewModel
import dev.saged.barq.ui.settings.LearnedRepliesScreen
import dev.saged.barq.ui.settings.ToolsViewModel
import dev.saged.barq.ui.theme.BarqTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode
import java.io.File
import java.time.Duration

/** The tools in Settings against a real database and the real screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-ldrtl-w400dp-h860dp-xhdpi", application = Application::class)
class SettingsWorkTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private lateinit var db: BarqDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var contacts: ContactsRepository
    private lateinit var conversations: ConversationRepository
    private lateinit var replies: ReplyEngine
    private lateinit var blocks: BlockList
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, BarqDatabase::class.java).allowMainThreadQueries().build()
        settings = SettingsRepository(context)
        contacts = ContactsRepository(context)
        blocks = BlockList(context, db.blocks())
        conversations = ConversationRepository(
            context, db, TelephonyProvider(context), contacts, settings, blocks,
            ScheduleManager(context, db.messages()), Notifier(context, db.conversations(), db.messages(), contacts), ProviderLock(),
        )
        replies = ReplyEngine(db, db.replies(), db.messages(), db.conversations(), settings, scope)
        runBlocking {
            settings.restore(AppSettings())
            settings.setReplyLearnVersion(0); settings.setReplyClearedAt(0); settings.setReplyLearnedAt(0)
        }
    }

    @After fun tearDown() {
        scope.cancel()
        db.close()
    }

    private var at = 1_766_000_000_000L
    private suspend fun person(id: Long, name: String, address: String = "059900000$id", category: Category = Category.PERSONAL) =
        db.conversations().upsert(ConversationEntity(threadId = id, addresses = address, displayName = name, snippet = "", date = at, category = category))
    private suspend fun says(id: Long, body: String, gap: Long = 3_600_000, address: String = "059900000$id") {
        at += gap
        db.messages().insert(MessageEntity(threadId = id, address = address, body = body, date = at, box = Box.INBOX))
    }
    private suspend fun iSay(id: Long, body: String, batch: Long = 0, other: Boolean = false) {
        at += 60_000
        db.messages().insert(MessageEntity(threadId = id, address = "059900000$id", body = body, date = at, box = Box.SENT, batchId = batch, fromOtherApp = other))
    }

    /** Lets view-model work on the main looper and Room's threads finish. */
    private fun until(what: String, done: suspend () -> Boolean) {
        repeat(200) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20))
            if (runBlocking { done() }) return
            Thread.sleep(20)
        }
        throw AssertionError("never happened: $what")
    }

    private fun groupsVm(id: Long = -1) =
        GroupsViewModel(context, SavedStateHandle(mapOf("groupId" to id)), db.groups(), contacts, PhoneGroups(context, contacts), db)

    private fun tools() = ToolsViewModel(blocks, db.rules(), db.templates(), replies, conversations, settings, scope)

    private fun history() = runBlocking {
        person(1, "محمود"); person(2, "سامي"); person(3, "ليلى")
        repeat(3) {
            says(1, "السلام عليكم"); says(1, "وينك اليوم", gap = 20_000); iSay(1, "بالشغل حبيبي بخلص وبحكي معك")
            says(2, "وينك اليوم"); iSay(2, "بالشغل بخلص وبحكي معك")
        }
    }

    @Test fun aNewGroupCanBeDeletedFromTheListAndFromItsPage() {
        val vm = groupsVm()
        var made = 0L
        vm.create("العائلة") { made = it }
        until("group made") { made > 0 }
        vm.create("الشغل") {}
        until("two groups") { db.groups().all().size == 2 }
        vm.delete(made)
        until("deleted from the list") { db.groups().all().map { it.name } == listOf("الشغل") }

        val id = runBlocking { db.groups().all().single().id }
        val page = groupsVm(id)
        page.addPasted("0599111222, 0598333444")
        until("members") { db.groups().members(id).size == 2 }
        var back = false
        page.delete { back = true }
        until("deleted from its page") { back }
        assertTrue(runBlocking { db.groups().all().isEmpty() && db.groups().members(id).isEmpty() })
    }

    @Test fun aRuleSortsTheConversationsAlreadyHere() {
        runBlocking { person(1, "محل النور", "ALNOUR"); says(1, "وصلت بضاعة جديدة", address = "ALNOUR") }
        val vm = tools()
        vm.saveRule("alnour", Category.OFFERS)
        until("moved") { db.conversations().get(1)?.category == Category.OFFERS }
        vm.saveRule("ALNOUR", Category.BANK)
        until("replaced") { db.conversations().get(1)?.category == Category.BANK }
        assertEquals(1, runBlocking { db.rules().all().size })
        vm.deleteRule(runBlocking { db.rules().all().single().id })
        until("back") { db.conversations().get(1)?.category == Category.PERSONAL }
    }

    @Test fun blockedWordsIgnoreSpellingAndDigitForms() = runBlocking {
        blocks.blockKeyword("إعلان"); blocks.blockKeyword("خصم ٥٠")
        assertTrue(blocks.hasBlockedKeyword("هذا اعلان مهم"))
        assertTrue(blocks.hasBlockedKeyword("خصم 50 بالمية"))
        assertFalse(blocks.hasBlockedKeyword("مرحبا كيفك"))
    }

    @Test fun learnsFromTheHistoryAndSuggestsTheUsersOwnWordsFirst() {
        history()
        runBlocking { replies.refresh() }
        val chips = runBlocking { replies.suggest("وينك اليوم", 3, 2) }
        assertEquals("بالشغل بخلص وبحكي معك", chips.first().reply)
        assertEquals("بخلص وبحكي معك", runBlocking { replies.complete("بالشغل ", 2) }.first().label)
        assertTrue(runBlocking { replies.analysed.first() } == 6)
    }

    @Test fun anEmptyDatabaseIsReadAgainAfterTheFirstImport() {
        replies.catchUp()
        Thread.sleep(300)
        assertEquals(0, runBlocking { settings.current().replyLearnVersion })
        history()
        replies.catchUp()
        until("learned") { db.replies().count() > 0 && settings.current().replyLearnVersion > 0 }
    }

    @Test fun bulkSendsAndOtherAppsAreNotTheUsersReplies() {
        runBlocking {
            person(1, "محمود"); person(2, "سامي")
            says(1, "شو الأخبار"); iSay(1, "عرض خاص لزبائننا الكرام", batch = 9)
            says(2, "شو الأخبار"); iSay(2, "رسالة من البوت", other = true)
            replies.refresh()
        }
        assertEquals(0, runBlocking { db.replies().count() })
        assertTrue(runBlocking { replies.complete("عرض ") }.isEmpty())
    }

    @Test fun clearedMeansNothingOldComesBack() {
        history()
        runBlocking { replies.refresh(); replies.clear() }
        replies.catchUp()
        Thread.sleep(300)
        runBlocking { replies.refresh() }
        assertEquals(0, runBlocking { db.replies().count() })
        assertTrue(runBlocking { replies.complete("بالشغل ", 2) }.isEmpty())
    }

    @Test fun aRemovedReplyIsNotLearnedBack() {
        history()
        runBlocking { replies.refresh() }
        val vm = tools()
        val r = runBlocking { replies.learned.first().first { it.reply == "بالشغل بخلص وبحكي معك" } }
        vm.forgetReply(r)
        until("forgotten") { replies.learned.first().none { it.reply == r.reply && it.incoming == r.incoming } }
        replies.rebuild()
        Thread.sleep(500)
        assertTrue(runBlocking { replies.learned.first().none { it.reply == r.reply && it.incoming == r.incoming } })
    }

    @Test fun removingWorksForWordsTheStemmerWouldCutTwice() {
        runBlocking {
            person(1, "محمود"); repeat(2) { says(1, "كيف الوالدين"); iSay(1, "بخير الحمد لله") }
            replies.refresh()
            val r = replies.learned.first().single()
            replies.forget(r)
            assertTrue(replies.learned.first().isEmpty())
            replies.refresh()
            assertTrue(replies.suggest("كيف الوالدين", 3, 1).none { it.reply == "بخير الحمد لله" })
        }
    }

    @Test fun aChipBlockedAfterTwoMessagesInARowStaysAway() = runBlocking {
        person(1, "محمود")
        repeat(3) { says(1, "السلام عليكم"); says(1, "وينك اليوم", gap = 20_000); iSay(1, "بالشغل حبيبي بخلص وبحكي معك") }
        says(1, "السلام عليكم"); says(1, "وينك اليوم", gap = 20_000)
        replies.refresh()
        val chip = replies.suggest("وينك اليوم", 3, 1).first().reply
        assertEquals("بالشغل حبيبي بخلص وبحكي معك", chip)
        replies.block(listOf("وينك اليوم", replies.burst(1, "وينك اليوم")), chip)
        assertTrue(replies.suggest("وينك اليوم", 3, 1).none { it.reply == chip })
    }

    @Test fun importingABackupKeepsAnEarlierClear() {
        history()
        runBlocking { replies.refresh(); replies.clear() }
        replies.learnImported()
        Thread.sleep(500)
        assertEquals(0, runBlocking { db.replies().count() })
    }

    @Test fun oneLinkDoesNotMarkAFriendsWholeHistoryAsSpam() = runBlocking {
        person(1, "0599000001"); says(1, "كيفك"); says(1, "هي الموقع https://maps.app.goo.gl/x اضغط على الرابط")
        conversations.reclassify(personalToo = true)
        assertEquals(Category.SPAM, db.conversations().get(1)?.category)
        assertEquals(1, db.messages().recentInThread(1, 9).count { it.category == Category.SPAM })
    }

    @Test fun theReplyWindowPassesMidnightAndEqualEndsMeanAllDay() {
        assertTrue(AutoReplyEngine.inWindow(23 * 60, 22 * 60, 7 * 60))
        assertFalse(AutoReplyEngine.inWindow(12 * 60, 22 * 60, 7 * 60))
        assertTrue(AutoReplyEngine.inWindow(12 * 60, 8 * 60, 8 * 60))
    }

    @Test fun sendingChoicesSurviveABackupAndOldBackupsKeepThePhonesChoice() {
        val mine = AppSettings(autoRetry = false, respectLimit = false, reactionsAsSms = true)
        val back = mine.toBackup().toSettings(AppSettings())
        assertTrue(!back.autoRetry && !back.respectLimit && back.reactionsAsSms)
        val old = AppSettings().toBackup().copy(autoRetry = null, respectLimit = null, reactionsAsSms = null).toSettings(mine)
        assertTrue(!old.autoRetry && !old.respectLimit && old.reactionsAsSms)
    }

    // ------------------------------------------------------------------ the screens themselves

    private fun shoot(name: String, font: Float = 1f, dark: Boolean = false, content: @Composable () -> Unit) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java)
        val activity = controller.get()
        Settings.Global.putFloat(activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        controller.setup()
        activity.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, font)) {
                BarqTheme(AppSettings(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT), content)
            }
        }
        repeat(20) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100)); Thread.sleep(20) }
        val view = activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        File(File("build/snapshots").apply { mkdirs() }, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        controller.pause().stop().destroy()
    }

    @Test fun screens() {
        history()
        val g = groupsVm()
        var id = 0L
        g.create("زبائن المحل") { id = it }
        g.create("العائلة") {}
        until("groups") { id > 0 && db.groups().all().size == 2 }
        val page = groupsVm(id)
        page.addPasted("0599111222, 0598333444")
        until("members") { db.groups().members(id).size == 2 }
        runBlocking { replies.refresh(); settings.setAutoReplyEnabled(true); settings.setAutoReplyMode(AutoReplyMode.LEARNED); settings.setAutoReplyWindow(true) }
        val vm = tools()
        shoot("s-groups") { GroupsScreen({}, {}, g) }
        shoot("s-group") { GroupScreen({}, {}, page) }
        shoot("s-autoreply") { AutoReplyScreen({}, {}, vm) }
        shoot("s-autoreply-dark", dark = true) { AutoReplyScreen({}, {}, vm) }
        shoot("s-autoreply-200", font = 2f) { AutoReplyScreen({}, {}, vm) }
        shoot("s-learned") { LearnedRepliesScreen({}, vm) }
        shoot("s-blocked") { BlockedScreen({}, vm) }
    }
}

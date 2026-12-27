package dev.saged.barq.ui.settings

import dev.saged.barq.ui.motion.rememberHaptics
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.saged.barq.BuildConfig
import dev.saged.barq.R
import dev.saged.barq.data.backup.BackupManager
import dev.saged.barq.data.settings.AppSettings
import dev.saged.barq.data.update.UpdateChecker
import dev.saged.barq.data.update.UpdateManager
import dev.saged.barq.data.settings.BackupFrequency
import dev.saged.barq.data.settings.LockMethod
import dev.saged.barq.ui.lock.AppLock
import dev.saged.barq.data.settings.SettingsRepository
import dev.saged.barq.data.settings.SwipeAction
import dev.saged.barq.data.settings.ThemeMode
import dev.saged.barq.data.sim.SimRepository
import dev.saged.barq.sms.ScheduleManager
import dev.saged.barq.ui.Routes
import dev.saged.barq.ui.components.TimeFormat
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import dev.saged.barq.ui.icons.BIcons

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: android.content.Context,
    val repo: SettingsRepository,
    private val backup: BackupManager,
    private val scheduler: ScheduleManager,
    private val updates: UpdateManager,
    private val conversations: dev.saged.barq.data.ConversationRepository,
    private val replies: dev.saged.barq.domain.ReplyEngine,
    @dev.saged.barq.di.AppScope private val appScope: kotlinx.coroutines.CoroutineScope,
    simRepository: SimRepository,
) : ViewModel() {
    val settings = repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    val sims = simRepository.activeSims()

    /** Settings found in an imported backup, waiting for the user's yes/no. */
    val pendingSettings = kotlinx.coroutines.flow.MutableStateFlow<AppSettings?>(null)

    /** Result of the last "check for updates" (null = nothing to show). */
    val update = kotlinx.coroutines.flow.MutableStateFlow<UpdateChecker.Result?>(null)
    val checking = kotlinx.coroutines.flow.MutableStateFlow(false)

    fun checkUpdates() {
        if (checking.value) return
        checking.value = true
        viewModelScope.launch {
            // A newer version opens the update sheet (UpdateLayer); only the other outcomes show here.
            update.value = updates.check().takeUnless { it is UpdateChecker.Result.Available }
            checking.value = false
        }
    }

    fun clearUpdate() {
        update.value = null
    }

    fun applyPendingSettings() {
        val s = pendingSettings.value ?: return
        pendingSettings.value = null
        viewModelScope.launch { backup.applySettings(s) }
    }

    fun update(block: suspend SettingsRepository.() -> Unit) = viewModelScope.launch { repo.block() }

    /** Conversations already here are sorted again, not only the next messages. */
    fun setSpamFilter(on: Boolean) = appScope.launch {
        repo.setSpamFilter(on)
        conversations.reclassify(personalToo = true)
    }

    /** A backup is being written or read: the rows wait, so it never runs twice. */
    val working = kotlinx.coroutines.flow.MutableStateFlow(false)

    private fun work(block: suspend () -> Unit) {
        if (!working.compareAndSet(false, true)) return
        viewModelScope.launch { try { block() } finally { working.value = false } }
    }

    fun canScheduleExact() = scheduler.canScheduleExact()

    fun export(uri: Uri, done: (Int?) -> Unit) = work {
        val n = runCatching { context.contentResolver.openOutputStream(uri)?.use { backup.export(it) } }.getOrNull()
        done(n)
    }

    fun exportXml(uri: Uri, done: (Int?) -> Unit) = work {
        val n = runCatching { context.contentResolver.openOutputStream(uri)?.use { backup.exportXml(it) } }.getOrNull()
        done(n)
    }

    fun xmlFileName() = backup.xmlFileName()

    fun import(uri: Uri, done: (Int?) -> Unit) = work {
        val result = runCatching { backup.import(uri) }.getOrNull()
        done(result?.imported)
        if ((result?.imported ?: 0) > 0) replies.learnImported()
        // The backup carries settings too: ask before replacing the current ones.
        if (result?.settings != null) pendingSettings.value = result.settings
    }

    fun setBackupFolder(uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        update { setBackupTreeUri(uri.toString()) }
    }

    fun backupNow(done: (Boolean) -> Unit) = work { done(backup.runAutomaticBackup()) }

    fun backupFileName() = backup.backupFileName()
}

/** The pages Settings is divided into, in the order they are shown. */
enum class SettingsSection(val title: Int) {
    LOOK(R.string.group_appearance),
    MESSAGES(R.string.group_messages),
    TOOLS(R.string.group_tools),
    SECURITY(R.string.group_protection),
    BACKUP(R.string.group_backup),
    ABOUT(R.string.group_about);

    fun icon() = when (this) {
        LOOK -> BIcons.Palette
        MESSAGES -> BIcons.Messages
        TOOLS -> BIcons.Bolt
        SECURITY -> BIcons.Lock
        BACKUP -> BIcons.CloudUp
        ABOUT -> BIcons.Info
    }
}

private enum class Dialog { LANGUAGE, THEME, FONT, DATE, SIM, SWIPE_START, SWIPE_END, BACKUP, LOCK_METHOD, LOCK_AFTER }

private tailrec fun android.content.Context.findActivity(): androidx.fragment.app.FragmentActivity? = when (this) {
    is androidx.fragment.app.FragmentActivity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}

private const val TAP_GAP_MS = 800L

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    open: (String) -> Unit,
    /** One section's page; null = the front page: the sections, or every matching row while searching. */
    section: SettingsSection? = null,
    vm: SettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val s by vm.settings.collectAsStateWithLifecycle()
    val pendingSettings by vm.pendingSettings.collectAsStateWithLifecycle()
    val update by vm.update.collectAsStateWithLifecycle()
    val checking by vm.checking.collectAsStateWithLifecycle()
    val working by vm.working.collectAsStateWithLifecycle()
    // يُقرأ من جديد عند الرجوع من إعدادات النظام
    var exactAlarms by remember { mutableStateOf(vm.canScheduleExact()) }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { exactAlarms = vm.canScheduleExact() }
    var dialog by remember { mutableStateOf<Dialog?>(null) }

    val exportedMsg = stringResource(R.string.export_done)
    val importedMsg = stringResource(R.string.import_done)
    val failedMsg = stringResource(R.string.operation_failed)
    val backupDoneMsg = stringResource(R.string.backup_now_done)
    val devUnlockedMsg = stringResource(R.string.dev_unlocked)
    var showWhatsNew by remember { mutableStateOf(false) }
    val lockUnavailable = stringResource(R.string.lock_unavailable)
    val activity = remember(context) { context.findActivity() }
    val lockMethods = listOf(
        LockMethod.ANY to stringResource(R.string.lock_any),
        LockMethod.BIOMETRIC to stringResource(R.string.lock_bio),
        LockMethod.DEVICE to stringResource(R.string.lock_pin),
    )
    val lockAfter = listOf(
        0 to stringResource(R.string.lock_now),
        60 to stringResource(R.string.lock_1m),
        300 to stringResource(R.string.lock_5m),
    )
    var taps by remember { mutableIntStateOf(0) }
    var lastTap by remember { mutableLongStateOf(0L) }
    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    val haptics = rememberHaptics()

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(dev.saged.barq.data.backup.BackupManager.MIME)) { uri ->
        if (uri != null) vm.export(uri) { n -> toast(if (n != null) String.format(exportedMsg, n) else failedMsg) }
    }
    val xmlExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(dev.saged.barq.data.backup.SmsXml.MIME)) { uri ->
        if (uri != null) vm.exportXml(uri) { n -> toast(if (n != null) String.format(exportedMsg, n) else failedMsg) }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.import(uri) { n -> toast(if (n != null) String.format(importedMsg, n) else failedMsg) }
    }
    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.setBackupFolder(uri)
    }

    val themeLabels = listOf(
        ThemeMode.SYSTEM to stringResource(R.string.theme_system),
        ThemeMode.LIGHT to stringResource(R.string.theme_light),
        ThemeMode.DARK to stringResource(R.string.theme_dark),
    )
    val fontLabels = listOf(
        0.9f to stringResource(R.string.font_small),
        1f to stringResource(R.string.font_normal),
        1.15f to stringResource(R.string.font_large),
        1.3f to stringResource(R.string.font_xlarge),
    )
    val datePatterns = listOf("dd/MM/yyyy", "MM/dd/yyyy", "yyyy-MM-dd", "d MMMM yyyy").map { p ->
        p to java.text.SimpleDateFormat(p, java.util.Locale.getDefault()).format(java.util.Date())
    }
    val swipeLabels = listOf(
        SwipeAction.NONE to stringResource(R.string.swipe_none),
        SwipeAction.ARCHIVE to stringResource(R.string.archive),
        SwipeAction.DELETE to stringResource(R.string.delete),
        SwipeAction.READ to stringResource(R.string.swipe_read_toggle),
        SwipeAction.PIN to stringResource(R.string.pin),
        SwipeAction.MUTE to stringResource(R.string.mute),
        SwipeAction.CALL to stringResource(R.string.swipe_call),
    )
    val backupLabels = listOf(
        BackupFrequency.OFF to stringResource(R.string.backup_off),
        BackupFrequency.DAILY to stringResource(R.string.backup_daily),
        BackupFrequency.WEEKLY to stringResource(R.string.backup_weekly),
    )
    fun <T> label(list: List<Pair<T, String>>, v: T) = list.firstOrNull { it.first == v }?.second.orEmpty()

    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val matches = remember { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.CompositionLocalProvider(LocalSettingsQuery provides query, LocalSettingsMatches provides matches) {
    fun shows(s: SettingsSection) = if (section == null) query.isNotBlank() else s == section
    @Composable
    fun groupTitle(title: Int) = if (section == null || section == SettingsSection.MESSAGES) stringResource(title) else ""
    SettingsScaffold(title = stringResource(section?.title ?: R.string.settings), onBack = onBack, bottomPadding = 16.dp) {
        if (section == null) item(key = "search") { SettingsSearchField(query) { query = it } }
        if (section == null && query.isBlank()) item(key = "sections") {
            val lines = mapOf(
                SettingsSection.LOOK to listOf(label(themeLabels, s.themeMode), label(fontLabels, s.fontScale)),
                SettingsSection.MESSAGES to listOf(stringResource(R.string.delivery_reports), stringResource(R.string.group_gestures)),
                SettingsSection.TOOLS to listOf(
                    stringResource(R.string.auto_reply_title) + ": " + stringResource(if (s.autoReplyEnabled) R.string.on else R.string.off),
                    stringResource(R.string.groups_title),
                ),
                SettingsSection.SECURITY to listOf(
                    stringResource(R.string.lock_setting) + ": " + stringResource(if (s.lockEnabled) R.string.on else R.string.off),
                    stringResource(R.string.spam_filter),
                ),
                SettingsSection.BACKUP to listOf(
                    stringResource(R.string.last_backup, if (s.lastBackupAt > 0) TimeFormat.full(s.lastBackupAt, s) else stringResource(R.string.never)),
                ),
                SettingsSection.ABOUT to listOf(stringResource(R.string.version_value, BuildConfig.VERSION_NAME), stringResource(R.string.check_updates)),
            )
            SettingsGroup("") {
                SettingsSection.entries.forEachIndexed { i, it ->
                    if (i > 0) RowDivider()
                    ClickRow(it.icon(), stringResource(it.title), lines.getValue(it).joinToString(" · ")) { open(Routes.settings(it)) }
                }
            }
        }
        if (shows(SettingsSection.LOOK)) item(key = "group_appearance") {
            SettingsGroup(groupTitle(R.string.group_appearance)) {
                val chosenLang = dev.saged.barq.util.LocaleHelper.chosen(context)
                ClickRow(
                    BIcons.Language, stringResource(R.string.language),
                    dev.saged.barq.util.LocaleHelper.languages.firstOrNull { it.tag == chosenLang }?.nativeName
                        ?: stringResource(R.string.language_system),
                ) { dialog = Dialog.LANGUAGE }
                RowDivider()
                SwitchRow(
                    BIcons.NavBar, stringResource(R.string.pill_nav), stringResource(R.string.pill_nav_sub),
                    s.pillNav,
                ) { v -> vm.update { setPillNav(v) } }
                RowDivider()
                ClickRow(BIcons.Moon, stringResource(R.string.theme), label(themeLabels, s.themeMode)) { dialog = Dialog.THEME }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    RowDivider()
                    SwitchRow(
                        BIcons.Palette, stringResource(R.string.material_you), stringResource(R.string.material_you_sub),
                        s.dynamicColor,
                    ) { v -> vm.update { setDynamicColor(v) } }
                }
                RowDivider()
                ClickRow(BIcons.TextSize, stringResource(R.string.font_size), label(fontLabels, s.fontScale)) { dialog = Dialog.FONT }
                RowDivider()
                ClickRow(BIcons.Calendar, stringResource(R.string.date_format), label(datePatterns, s.datePattern)) { dialog = Dialog.DATE }
                RowDivider()
                SwitchRow(BIcons.Clock, stringResource(R.string.use_24h), null, s.use24h) { v -> vm.update { setUse24h(v) } }
            }
        }
        if (shows(SettingsSection.MESSAGES)) item(key = "group_messages") {
            SettingsGroup(groupTitle(R.string.group_messages)) {
                SwitchRow(
                    BIcons.CheckDouble, stringResource(R.string.delivery_reports), stringResource(R.string.delivery_reports_sub),
                    s.deliveryReports,
                ) { v -> vm.update { setDeliveryReports(v) } }
                RowDivider()
                SwitchRow(
                    BIcons.Hash, stringResource(R.string.char_counter), stringResource(R.string.char_counter_sub),
                    s.showCounter,
                ) { v -> vm.update { setShowCounter(v) } }
                if (vm.sims.size > 1) {
                    RowDivider()
                    val simName = vm.sims.firstOrNull { it.subId == s.defaultSubId }?.label ?: stringResource(R.string.ask_system)
                    ClickRow(BIcons.Sim, stringResource(R.string.default_sim), simName) { dialog = Dialog.SIM }
                }
                RowDivider()
                SwitchRow(
                    BIcons.Smile, stringResource(R.string.reactions_sms), stringResource(R.string.reactions_sms_sub),
                    s.reactionsAsSms,
                ) { v -> vm.update { setReactionsAsSms(v) } }
                RowDivider()
                SwitchRow(
                    BIcons.Picture, stringResource(R.string.mms_receive), stringResource(R.string.mms_receive_sub),
                    s.mmsEnabled,
                ) { v -> vm.update { setMmsEnabled(v) } }
                if (!exactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    RowDivider()
                    ClickRow(BIcons.Alarm, stringResource(R.string.exact_alarms), stringResource(R.string.exact_alarms_sub)) {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + context.packageName))
                            )
                        }
                    }
                }
            }
        }
        if (shows(SettingsSection.SECURITY)) item(key = "group_protection") {
            SettingsGroup(groupTitle(R.string.group_protection)) {
                // App lock: the phone's own fingerprint / face / screen lock, confirmed before any change.
                SwitchRow(
                    BIcons.Fingerprint, stringResource(R.string.lock_setting), stringResource(R.string.lock_setting_sub),
                    s.lockEnabled,
                ) { on ->
                    val a = activity ?: return@SwitchRow
                    if (on && !AppLock.available(a, s.lockMethod)) {
                        toast(lockUnavailable)
                    } else {
                        AppLock.prompt(a, s.lockMethod) { ok ->
                            if (ok) {
                                if (on) AppLock.unlockNow()
                                vm.update { setLockEnabled(on) }
                            }
                        }
                    }
                }
                if (s.lockEnabled) {
                    RowDivider()
                    ClickRow(BIcons.Lock, stringResource(R.string.lock_method), label(lockMethods, s.lockMethod)) { dialog = Dialog.LOCK_METHOD }
                    RowDivider()
                    ClickRow(BIcons.Timer, stringResource(R.string.lock_after), label(lockAfter, s.lockAfterSec)) { dialog = Dialog.LOCK_AFTER }
                }
                RowDivider()
                SwitchRow(
                    BIcons.Shield, stringResource(R.string.spam_filter), stringResource(R.string.spam_filter_sub),
                    s.spamFilter,
                ) { v -> vm.setSpamFilter(v) }
                RowDivider()
                ClickRow(BIcons.Block, stringResource(R.string.blocked_title), stringResource(R.string.blocked_sub)) { open(Routes.BLOCKED) }
                RowDivider()
                ClickRow(BIcons.Category, stringResource(R.string.rules_title), stringResource(R.string.rules_sub)) { open(Routes.RULES) }
            }
        }
        if (shows(SettingsSection.TOOLS)) item(key = "group_tools") {
            SettingsGroup(groupTitle(R.string.group_tools)) {
                ClickRow(
                    BIcons.Robot, stringResource(R.string.auto_reply_title),
                    stringResource(if (s.autoReplyEnabled) R.string.on else R.string.off),
                ) { open(Routes.AUTO_REPLY) }
                RowDivider()
                ClickRow(BIcons.Bolt, stringResource(R.string.templates_title), stringResource(R.string.templates_sub)) { open(Routes.TEMPLATES) }
                RowDivider()
                ClickRow(BIcons.People, stringResource(R.string.groups_title), stringResource(R.string.groups_sub)) {
                    open(Routes.GROUPS)
                }
                RowDivider()
                ClickRow(BIcons.Chart, stringResource(R.string.stats_title), stringResource(R.string.stats_sub)) {
                    open(Routes.STATS)
                }
            }
        }
        if (shows(SettingsSection.MESSAGES)) item(key = "group_gestures") {
            SettingsGroup(groupTitle(R.string.group_gestures)) {
                ClickRow(BIcons.SwipeLeft, stringResource(R.string.swipe_start), label(swipeLabels, s.swipeStart)) { dialog = Dialog.SWIPE_START }
                RowDivider()
                ClickRow(BIcons.SwipeRight, stringResource(R.string.swipe_end), label(swipeLabels, s.swipeEnd)) { dialog = Dialog.SWIPE_END }
                RowDivider()
                SwitchRow(
                    BIcons.Trash, stringResource(R.string.recycle_bin), stringResource(R.string.recycle_bin_sub),
                    s.recycleBin,
                ) { v -> vm.update { setRecycleBin(v) } }
            }
        }
        if (shows(SettingsSection.BACKUP)) item(key = "group_backup") {
            SettingsGroup(groupTitle(R.string.group_backup)) {
                ClickRow(BIcons.Upload, stringResource(R.string.export_messages), stringResource(if (working) R.string.backup_working else R.string.export_sub)) {
                    if (!working) exportLauncher.launch(vm.backupFileName())
                }
                RowDivider()
                ClickRow(BIcons.Upload, stringResource(R.string.export_xml), stringResource(if (working) R.string.backup_working else R.string.export_xml_sub)) {
                    if (!working) xmlExportLauncher.launch(vm.xmlFileName())
                }
                RowDivider()
                ClickRow(BIcons.Download, stringResource(R.string.import_messages), stringResource(if (working) R.string.backup_working else R.string.import_sub)) {
                    if (!working) importLauncher.launch(arrayOf("application/gzip", "application/x-gzip", "application/json", "text/plain", "*/*"))
                }
                RowDivider()
                ClickRow(BIcons.CloudUp, stringResource(R.string.auto_backup), label(backupLabels, s.backupFrequency)) {
                    dialog = Dialog.BACKUP
                }
                RowDivider()
                val folder = s.backupTreeUri?.let { Uri.decode(it).substringAfterLast(':').ifBlank { it } }
                    ?: stringResource(R.string.backup_folder_default)
                ClickRow(BIcons.Folder, stringResource(R.string.backup_folder), folder) { folderLauncher.launch(null) }
                RowDivider()
                val last = if (s.lastBackupAt > 0) TimeFormat.full(s.lastBackupAt, s) else stringResource(R.string.never)
                ClickRow(BIcons.Sparkle, stringResource(R.string.backup_now), if (working) stringResource(R.string.backup_working) else stringResource(R.string.last_backup, last)) {
                    vm.backupNow { ok -> if (ok) haptics.confirm(); toast(if (ok) backupDoneMsg else failedMsg) }
                }
            }
        }
        if (shows(SettingsSection.ABOUT)) item(key = "group_about") {
            SettingsGroup(groupTitle(R.string.group_about)) {
                ClickRow(BIcons.ShieldCheck, stringResource(R.string.health_title), stringResource(R.string.health_sub)) {
                    open(Routes.HEALTH)
                }
                RowDivider()
                // Tapping the version 3 times in a row unlocks developer mode.
                ClickRow(BIcons.Info, stringResource(R.string.app_name), stringResource(R.string.version_value, BuildConfig.VERSION_NAME)) {
                    val now = SystemClock.uptimeMillis()
                    taps = if (now - lastTap < TAP_GAP_MS) taps + 1 else 1
                    lastTap = now
                    if (taps >= 3) {
                        taps = 0
                        if (!s.devMode) {
                            vm.update { setDevMode(true) }
                            toast(devUnlockedMsg)
                        }
                        open(Routes.DEVELOPER)
                    }
                }
                RowDivider()
                ClickRow(BIcons.Burst, stringResource(R.string.wn_settings), stringResource(R.string.version_value, BuildConfig.VERSION_NAME)) {
                    showWhatsNew = true
                }
                RowDivider()
                ClickRow(
                    BIcons.PhoneDown, stringResource(R.string.check_updates),
                    stringResource(if (checking) R.string.checking else R.string.check_updates_sub),
                ) { vm.checkUpdates() }
                if (s.devMode) {
                    RowDivider()
                    ClickRow(BIcons.Code, stringResource(R.string.dev_open), stringResource(R.string.dev_open_sub)) {
                        open(Routes.DEVELOPER)
                    }
                }
            }
        }
        // اسم القسم نفسه نتيجة بحث أيضاً
        if (section == null && query.isNotBlank()) item(key = "section_hits") {
            SettingsGroup("") {
                SettingsSection.entries.forEach { ClickRow(it.icon(), stringResource(it.title)) { open(Routes.settings(it)) } }
            }
        }
        if (query.isNotBlank()) item(key = "no_match") { SettingsNoMatch(query, matches.intValue) }
        // The very last thing in Settings, with nothing under it.
        if (query.isBlank() && (section == null || section == SettingsSection.ABOUT)) item { AboutCard() }
    }
    }

    if (showWhatsNew) dev.saged.barq.ui.whatsnew.WhatsNewSheet(onClose = { showWhatsNew = false })
    if (pendingSettings != null) {
        AlertDialog(
            onDismissRequest = { vm.pendingSettings.value = null },
            title = { Text(stringResource(R.string.restore_settings_title)) },
            text = { Text(stringResource(R.string.restore_settings_text)) },
            confirmButton = { TextButton(onClick = vm::applyPendingSettings) { Text(stringResource(R.string.restore_settings_yes)) } },
            dismissButton = { TextButton(onClick = { vm.pendingSettings.value = null }) { Text(stringResource(R.string.restore_settings_no)) } },
        )
    }
    when (val u = update) {
        is UpdateChecker.Result.Available -> Unit
        is UpdateChecker.Result.UpToDate -> {
            val msg = stringResource(R.string.update_none)
            androidx.compose.runtime.LaunchedEffect(u) {
                toast(msg)
                vm.clearUpdate()
            }
        }
        is UpdateChecker.Result.Failed -> AlertDialog(
            onDismissRequest = vm::clearUpdate,
            title = { Text(stringResource(R.string.update_failed)) },
            text = { Text(stringResource(R.string.update_failed_reason, u.reason), style = MaterialTheme.typography.bodySmall) },
            confirmButton = { TextButton(onClick = vm::clearUpdate) { Text(stringResource(android.R.string.ok)) } },
        )
        null -> Unit
    }

    when (dialog) {
        Dialog.LANGUAGE -> LanguageDialog(
            chosen = dev.saged.barq.util.LocaleHelper.chosen(context),
            onDismiss = { dialog = null },
        ) { tag ->
            dialog = null
            activity?.let { dev.saged.barq.util.LocaleHelper.apply(it, tag) }
        }
        Dialog.THEME -> ChoiceDialog(stringResource(R.string.theme), themeLabels, s.themeMode, { dialog = null }) { v ->
            dialog = null; vm.update { setThemeMode(v) }
        }
        Dialog.FONT -> ChoiceDialog(stringResource(R.string.font_size), fontLabels, s.fontScale, { dialog = null }) { v ->
            dialog = null; vm.update { setFontScale(v) }
        }
        Dialog.DATE -> ChoiceDialog(stringResource(R.string.date_format), datePatterns, s.datePattern, { dialog = null }) { v ->
            dialog = null; vm.update { setDatePattern(v) }
        }
        Dialog.SIM -> {
            val options = listOf(-1 to stringResource(R.string.ask_system)) + vm.sims.map { it.subId to it.label }
            ChoiceDialog(stringResource(R.string.default_sim), options, s.defaultSubId, { dialog = null }) { v ->
                dialog = null; vm.update { setDefaultSubId(v) }
            }
        }
        Dialog.SWIPE_START -> ChoiceDialog(stringResource(R.string.swipe_start), swipeLabels, s.swipeStart, { dialog = null }) { v ->
            dialog = null; vm.update { setSwipeStart(v) }
        }
        Dialog.SWIPE_END -> ChoiceDialog(stringResource(R.string.swipe_end), swipeLabels, s.swipeEnd, { dialog = null }) { v ->
            dialog = null; vm.update { setSwipeEnd(v) }
        }
        Dialog.LOCK_METHOD -> ChoiceDialog(stringResource(R.string.lock_method), lockMethods, s.lockMethod, { dialog = null }) { v ->
            dialog = null
            val a = activity
            if (a != null && !AppLock.available(a, v)) toast(lockUnavailable)
            else if (a != null) AppLock.prompt(a, v) { ok -> if (ok) vm.update { setLockMethod(v) } }
        }
        Dialog.LOCK_AFTER -> ChoiceDialog(stringResource(R.string.lock_after), lockAfter, s.lockAfterSec, { dialog = null }) { v ->
            dialog = null; vm.update { setLockAfter(v) }
        }
        Dialog.BACKUP -> ChoiceDialog(stringResource(R.string.auto_backup), backupLabels, s.backupFrequency, { dialog = null }) { v ->
            dialog = null; vm.update { setBackupFrequency(v) }
        }
        null -> Unit
    }
}

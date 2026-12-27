package dev.saged.barq.ui.compose

import dev.saged.barq.ui.theme.barColor
import dev.saged.barq.ui.components.contentSheet
import dev.saged.barq.ui.theme.BarqShape
import dev.saged.barq.ui.motion.rememberMotionEnabled
import dev.saged.barq.ui.motion.rememberHaptics
import dev.saged.barq.ui.motion.MotionSpecs
import androidx.compose.animation.animateContentSize
import android.telephony.SmsMessage
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.saged.barq.R
import dev.saged.barq.ui.components.pluralText
import dev.saged.barq.data.contacts.ContactEntry
import dev.saged.barq.data.contacts.ContactsRepository
import dev.saged.barq.data.contacts.PhoneGroup
import dev.saged.barq.data.contacts.PhoneGroups
import dev.saged.barq.data.db.GroupDao
import dev.saged.barq.domain.BulkPlan
import dev.saged.barq.sms.SendLimit
import dev.saged.barq.data.db.SendGroupWithCount
import dev.saged.barq.data.db.TemplateDao
import dev.saged.barq.data.settings.SettingsRepository
import dev.saged.barq.data.sim.SimInfo
import dev.saged.barq.data.sim.SimRepository
import dev.saged.barq.domain.PhoneUtils
import dev.saged.barq.domain.Personalize
import dev.saged.barq.sms.SendEngine
import dev.saged.barq.ui.components.ContactList
import dev.saged.barq.ui.thread.Composer
import dev.saged.barq.ui.thread.ScheduleDialog
import dev.saged.barq.ui.thread.SmsCount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import dev.saged.barq.ui.icons.BIcons

data class Recipient(val address: String, val name: String?)

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class ComposeViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val contacts: ContactsRepository,
    private val engine: SendEngine,
    private val groupDao: GroupDao,
    private val settingsRepository: SettingsRepository,
    private val simRepository: SimRepository,
    private val phoneGroups: PhoneGroups,
    private val sendLimit: SendLimit,
    templateDao: TemplateDao,
) : ViewModel() {

    val recipients = MutableStateFlow(
        savedState.get<String>("to").orEmpty().split(',', ';').map { it.trim() }.filter { it.isNotEmpty() }
            .map { Recipient(it, contacts.lookupCached(it)?.name) }
    )
    val query = MutableStateFlow("")
    val text = MutableStateFlow(savedState.get<String>("body").orEmpty())
    val count = MutableStateFlow(SmsCount(0, 0))
    val sims = MutableStateFlow<List<SimInfo>>(emptyList())
    val subId = MutableStateFlow(-1)

    val templates = templateDao.observe().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val groups = groupDao.observe().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList<SendGroupWithCount>())
    val settings = settingsRepository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Groups made in the phone's Contacts app. */
    val deviceGroups = MutableStateFlow<List<PhoneGroup>>(emptyList())

    /** A phone group is being read (big groups take a moment). */
    val addingGroup = MutableStateFlow(false)

    /** Every contact on the phone, sorted, with letter sections. */
    val allContacts = contacts.entries

    /** Instant local search results (empty while the box is empty). */
    val results = query.debounce(120).mapLatest { q -> if (q.isBlank()) emptyList() else contacts.search(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        onText(text.value)
        viewModelScope.launch(Dispatchers.IO) {
            contacts.warmUp()
            deviceGroups.value = runCatching { phoneGroups.groups() }.getOrDefault(emptyList())
        }
        refreshSims()
    }

    /** Adds one number of every person in a phone group; each gets a separate SMS. */
    fun addPhoneGroup(group: PhoneGroup) {
        if (addingGroup.value) return
        addingGroup.value = true
        viewModelScope.launch {
            try {
                addAll(phoneGroups.numbers(group))
            } finally {
                addingGroup.value = false
            }
        }
    }

    fun clearRecipients() {
        recipients.value = emptyList()
    }

    /** Re-read on every resume, so a SIM appears right after the phone permission is granted. */
    fun refreshSims() {
        viewModelScope.launch {
            val list = simRepository.activeSims()
            sims.value = list
            if (list.none { it.subId == subId.value }) {
                val def = settingsRepository.current().defaultSubId
                subId.value = if (list.any { it.subId == def }) def else list.firstOrNull()?.subId ?: -1
            }
        }
    }

    fun onText(value: String) {
        text.value = value
        count.value = if (value.isEmpty()) SmsCount(0, 0) else runCatching {
            val r = SmsMessage.calculateLength(value, false)
            SmsCount(r[0], r[2])
        }.getOrDefault(SmsCount(1, 0))
    }

    fun add(entry: ContactEntry) = add(entry.number, entry.name)

    fun add(address: String, name: String? = null) {
        val a = PhoneUtils.localPs(address)
        if (a.isEmpty()) return
        if (recipients.value.none { PhoneUtils.same(it.address, a) }) {
            recipients.value = recipients.value + Recipient(a, name ?: contacts.lookupCached(a)?.name)
        }
        query.value = ""
    }

    /** Adds every member of a saved group. */
    fun addGroup(groupId: Long) {
        viewModelScope.launch {
            addAll(groupDao.members(groupId).map { it.address to (it.name ?: contacts.lookupCached(it.address)?.name) })
        }
    }

    /** Every group at once (Barq's and the phone's), merged: each real number only once. */
    fun addAllGroups() {
        if (addingGroup.value) return
        addingGroup.value = true
        viewModelScope.launch {
            try {
                val all = ArrayList<Pair<String, String?>>()
                groups.value.forEach { g ->
                    groupDao.members(g.id).mapTo(all) { it.address to (it.name ?: contacts.lookupCached(it.address)?.name) }
                }
                deviceGroups.value.forEach { g -> all += phoneGroups.numbers(g) }
                addAll(all)
            } finally {
                addingGroup.value = false
            }
        }
    }

    /** What the last group added: new numbers and the repeated ones that were skipped. */
    val added = MutableStateFlow<Pair<Int, Int>?>(null)

    /**
     * Adds many numbers: written in the local form (Palestinian numbers become 05x) and a number
     * already in the list (in any form) is skipped, so nobody gets the message twice.
     */
    private fun addAll(numbers: List<Pair<String, String?>>) {
        val current = recipients.value.toMutableList()
        val keys = current.mapTo(HashSet()) { PhoneUtils.matchKey(it.address) }
        var new = 0
        var repeated = 0
        numbers.forEach { (number, name) ->
            if (!PhoneUtils.isPhoneNumber(number)) return@forEach
            val local = PhoneUtils.localPs(number)
            if (keys.add(PhoneUtils.matchKey(local))) {
                current += Recipient(local, name)
                new++
            } else repeated++
        }
        recipients.value = current
        added.value = new to repeated
    }

    /** Pasted lists ("0599…, 0598…" or one per line) become many recipients at once. */
    fun addTyped() {
        val parts = query.value.split(',', ';', '\n', '،').map { it.trim() }.filter { PhoneUtils.isPhoneNumber(it) }
        parts.forEach { add(it) }
    }

    /** Adds "{الاسم}" at the end of the text (each person will see their own name there). */
    fun insertName() {
        val t = text.value
        onText(if (t.isBlank()) Personalize.TOKEN + " " else t.trimEnd() + " " + Personalize.TOKEN)
    }

    fun remove(r: Recipient) {
        recipients.value = recipients.value - r
    }

    fun cycleSim() {
        val list = sims.value
        if (list.size < 2) return
        val i = list.indexOfFirst { it.subId == subId.value }
        subId.value = list[(i + 1).mod(list.size)].subId
    }

    /** True when the send goes to many people and so gets the review first. */
    fun isBulk(): Boolean {
        addTyped()
        return recipients.value.size > 1
    }

    /** What the send will do: messages in all, people without a name, the least time Android's limit allows. */
    fun review(): BulkPlan.Review {
        val limit = sendLimit.current()
        return BulkPlan.review(
            recipients.value.map { it.name }, text.value, if (limit.raised) 0 else limit.perMinute,
        ) { runCatching { SmsMessage.calculateLength(it, false)[0] }.getOrDefault(1) }
    }

    fun bulkIntroSeen() {
        viewModelScope.launch { settingsRepository.setBulkIntroShown(true) }
    }

    fun send(scheduledAt: Long = 0, done: (SendEngine.Outcome) -> Unit) {
        addTyped()
        val to = recipients.value.map { it.address }
        val body = text.value
        if (to.isEmpty() || body.isBlank()) return
        viewModelScope.launch {
            val sim = subId.value.takeIf { it >= 0 }
            done(
                if (Personalize.has(body)) {
                    // "{الاسم}": each person gets the message with their own name.
                    engine.sendPersonal(recipients.value.map { it.address to Personalize.apply(body, it.name) }, sim, scheduledAt)
                } else {
                    engine.sendNew(to, body, sim, scheduledAt)
                }
            )
        }
    }
}

@Composable
fun ComposeScreen(
    onBack: () -> Unit,
    onSent: (Long) -> Unit,
    onSentMany: () -> Unit,
    vm: ComposeViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val recipients by vm.recipients.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val all by vm.allContacts.collectAsStateWithLifecycle()
    val groups by vm.groups.collectAsStateWithLifecycle()
    val deviceGroups by vm.deviceGroups.collectAsStateWithLifecycle()
    val addingGroup by vm.addingGroup.collectAsStateWithLifecycle()
    val added by vm.added.collectAsStateWithLifecycle()
    val addedMsg = stringResource(R.string.groups_added)
    val addedDupMsg = stringResource(R.string.groups_added_dups)
    LaunchedEffect(added) {
        val (n, d) = added ?: return@LaunchedEffect
        Toast.makeText(context, if (d > 0) String.format(addedDupMsg, n, d) else String.format(addedMsg, n), Toast.LENGTH_SHORT).show()
        vm.added.value = null
    }
    var showAllRecipients by remember { mutableStateOf(false) }
    val text by vm.text.collectAsStateWithLifecycle()
    val count by vm.count.collectAsStateWithLifecycle()
    val templates by vm.templates.collectAsStateWithLifecycle()
    val sims by vm.sims.collectAsStateWithLifecycle()
    val subId by vm.subId.collectAsStateWithLifecycle()
    val appSettings by vm.settings.collectAsStateWithLifecycle()
    var showSchedule by remember { mutableStateOf(false) }
    var bulkIntro by remember { mutableStateOf<Long?>(null) }
    val focus = remember { FocusRequester() }
    val sendingMany = stringResource(R.string.sending_many)
    val scheduledMany = stringResource(R.string.scheduled_many)

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshSims() }
    LaunchedEffect(Unit) { if (recipients.isEmpty()) runCatching { focus.requestFocus() } }

    val afterSend: (SendEngine.Outcome) -> Unit = { outcome ->
        when (outcome) {
            is SendEngine.Outcome.Single -> onSent(outcome.threadId)
            is SendEngine.Outcome.Bulk -> {
                val msg = if (outcome.batchId != 0L) sendingMany else scheduledMany
                Toast.makeText(context, String.format(msg, outcome.count), Toast.LENGTH_SHORT).show()
                onSentMany()
            }
            SendEngine.Outcome.Empty -> Unit
        }
    }
    val haptics = rememberHaptics()
    fun trySend(at: Long) {
        if (vm.isBulk()) bulkIntro = at else { haptics.confirm(); vm.send(at, afterSend) }
    }

    Scaffold(
        containerColor = barColor(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(BIcons.Back, stringResource(R.string.back)) }
                },
                title = { Text(stringResource(R.string.new_message)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = barColor()),
            )
        },
        bottomBar = {
            Composer(
                text = text,
                count = count,
                showCounter = true,
                templates = templates.map { it.text },
                sims = sims,
                subId = subId,
                onText = vm::onText,
                onTemplate = { t -> vm.onText(if (text.isBlank()) t else "$text $t") },
                onPickSim = { vm.subId.value = it },
                onSchedule = { showSchedule = true },
                onSend = { trySend(0) },
            )
        },
    ) { padding ->
        Column(Modifier.contentSheet(padding)) {
            val scheme = MaterialTheme.colorScheme
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .then(if (rememberMotionEnabled()) Modifier.animateContentSize(MotionSpecs.soft()) else Modifier)
                    .clip(RoundedCornerShape(BarqShape.L))
                    .background(scheme.surfaceContainer)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                if (recipients.isNotEmpty()) {
                    // Hundreds of people: show a few names and a summary instead of a wall of chips.
                    val shown = if (showAllRecipients || recipients.size <= MAX_CHIPS) recipients else recipients.take(MAX_CHIPS)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        shown.forEach { r ->
                            InputChip(
                                selected = false,
                                onClick = { vm.remove(r) },
                                label = { Text(r.name ?: r.address) },
                                trailingIcon = { Icon(BIcons.Close, null, Modifier.padding(2.dp)) },
                                shape = RoundedCornerShape(BarqShape.S),
                                colors = InputChipDefaults.inputChipColors(
                                    containerColor = scheme.secondaryContainer,
                                    labelColor = scheme.onSecondaryContainer,
                                    trailingIconColor = scheme.onSecondaryContainer,
                                ),
                            )
                        }
                        if (recipients.size > MAX_CHIPS) {
                            AssistChip(
                                onClick = { showAllRecipients = !showAllRecipients },
                                label = {
                                    Text(
                                        if (showAllRecipients) stringResource(R.string.recipients_less)
                                        else stringResource(R.string.recipients_more, recipients.size - MAX_CHIPS)
                                    )
                                },
                                shape = RoundedCornerShape(BarqShape.S),
                            )
                            AssistChip(
                                onClick = { vm.clearRecipients(); showAllRecipients = false },
                                label = { Text(stringResource(R.string.recipients_clear)) },
                                leadingIcon = { Icon(BIcons.Close, null, Modifier.size(16.dp)) },
                                shape = RoundedCornerShape(BarqShape.S),
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.to_label), color = scheme.onSurfaceVariant, modifier = Modifier.padding(end = 10.dp))
                    Box(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        if (query.isEmpty()) {
                            Text(stringResource(R.string.recipient_hint), color = scheme.onSurfaceVariant)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = {
                                if (it.endsWith(",") || it.endsWith("\n")) {
                                    vm.query.value = it.dropLast(1)
                                    vm.addTyped()
                                } else {
                                    vm.query.value = it
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (recipients.isEmpty()) KeyboardType.Text else KeyboardType.Phone,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(onDone = { vm.addTyped() }),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface, textDirection = TextDirection.Content),
                            cursorBrush = SolidColor(scheme.primary),
                            modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        )
                    }
                    if (PhoneUtils.isPhoneNumber(query)) {
                        IconButton(onClick = vm::addTyped) { Icon(BIcons.PersonAdd, stringResource(R.string.add), tint = scheme.primary) }
                    }
                }
            }
            if (recipients.size > 1) {
                Text(
                    stringResource(R.string.bulk_hint, recipients.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp),
                )
            }
            if (recipients.isNotEmpty()) NameTokenRow(text, recipients, onInsert = { vm.insertName() })

            val searching = query.isNotBlank()
            when {
                searching -> ContactList(
                    entries = results,
                    sectioned = false,
                    onClick = vm::add,
                )
                // Someone is chosen: keep the screen calm, the list comes back as soon as you type.
                recipients.isNotEmpty() -> {
                    if (groups.isNotEmpty() || deviceGroups.isNotEmpty()) {
                        GroupChips(groups, deviceGroups, addingGroup, vm::addGroup, vm::addPhoneGroup, vm::addAllGroups)
                    }
                    Text(
                        stringResource(R.string.add_more_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                }
                else -> ContactList(
                    entries = all,
                    sectioned = true,
                    onClick = vm::add,
                    headerCount = if (groups.isNotEmpty() || deviceGroups.isNotEmpty()) 1 else 0,
                    header = {
                        if (groups.isNotEmpty() || deviceGroups.isNotEmpty()) {
                            item(key = "groups") {
                                GroupChips(groups, deviceGroups, addingGroup, vm::addGroup, vm::addPhoneGroup, vm::addAllGroups)
                            }
                        }
                    },
                )
            }
        }
    }

    if (showSchedule) {
        ScheduleDialog(
            onDismiss = { showSchedule = false },
            onPick = { at -> showSchedule = false; trySend(at) },
        )
    }
    bulkIntro?.let { at ->
        val review = remember(at) { vm.review() }
        val simLabel = sims.takeIf { it.size > 1 }?.firstOrNull { it.subId == subId }?.label
        AlertDialog(
            onDismissRequest = { bulkIntro = null },
            title = { Text(stringResource(R.string.bulk_review_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        pluralText(R.plurals.bulk_review_recipients, review.recipients, review.recipients),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(pluralText(R.plurals.bulk_review_total, review.parts, review.parts))
                    if (simLabel != null) Text(stringResource(R.string.bulk_review_sim, simLabel))
                    if (at == 0L) {
                        Text(
                            if (review.minutes <= 0) stringResource(R.string.bulk_review_quick)
                            else stringResource(
                                R.string.bulk_review_time, pluralText(R.plurals.bulk_review_minutes, review.minutes, review.minutes),
                            ),
                        )
                    }
                    if (review.unnamed > 0) {
                        Text(stringResource(R.string.bulk_review_noname, review.unnamed), color = MaterialTheme.colorScheme.error)
                    }
                    Text(
                        review.preview,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(BarqShape.S))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                            .padding(12.dp),
                    )
                    if (appSettings?.bulkIntroShown != true) {
                        Text(stringResource(R.string.bulk_intro_title), style = MaterialTheme.typography.labelLarge)
                        Text(stringResource(R.string.bulk_intro_text), style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    bulkIntro = null
                    vm.bulkIntroSeen()
                    haptics.confirm()
                    vm.send(at, afterSend)
                }) { Text(stringResource(R.string.send)) }
            },
            dismissButton = { TextButton(onClick = { bulkIntro = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

private const val MAX_CHIPS = 12

/**
 * "{الاسم}": a button to put it in the message, and once it is there a live preview with the first
 * recipient's name (or a note that people without a name get the message without it).
 */
@Composable
private fun NameTokenRow(text: String, recipients: List<Recipient>, onInsert: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val has = Personalize.has(text)
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!has) {
            AssistChip(
                onClick = onInsert,
                label = { Text(stringResource(R.string.name_insert)) },
                leadingIcon = { Icon(BIcons.IdCard, null, Modifier.size(16.dp), tint = scheme.primary) },
                shape = RoundedCornerShape(BarqShape.S),
            )
        } else {
            val named = recipients.firstOrNull { !it.name.isNullOrBlank() }
            val missing = recipients.count { it.name.isNullOrBlank() }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(BarqShape.M))
                    .background(scheme.primaryContainer.copy(alpha = 0.55f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(stringResource(R.string.name_preview), style = MaterialTheme.typography.labelMedium, color = scheme.primary)
                Text(
                    Personalize.apply(text, named?.name ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                )
                if (missing > 0) {
                    Text(
                        pluralText(R.plurals.name_missing, missing, missing),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Barq's saved groups, then the phone's own contact groups. One tap adds everybody. */
@Composable
private fun GroupChips(
    groups: List<SendGroupWithCount>,
    deviceGroups: List<PhoneGroup>,
    adding: Boolean,
    onPick: (Long) -> Unit,
    onPickPhone: (PhoneGroup) -> Unit,
    onPickAll: () -> Unit,
) {
    Column {
        Text(
            stringResource(if (adding) R.string.groups_adding else R.string.groups_send_to),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (groups.size + deviceGroups.size > 1) {
                item(key = "all_groups") {
                    AssistChip(
                        onClick = onPickAll,
                        enabled = !adding,
                        label = { Text(stringResource(R.string.groups_all)) },
                        leadingIcon = { Icon(BIcons.SelectAll, null, Modifier.size(18.dp)) },
                        shape = RoundedCornerShape(BarqShape.S),
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            leadingIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                    )
                }
            }
            items(groups, key = { "barq_${it.id}" }) { g ->
                AssistChip(
                    onClick = { onPick(g.id) },
                    label = { Text(stringResource(R.string.group_chip, g.name, g.members)) },
                    leadingIcon = { Icon(BIcons.People, null, Modifier.size(18.dp)) },
                    shape = RoundedCornerShape(BarqShape.S),
                    colors = AssistChipDefaults.assistChipColors(leadingIconContentColor = MaterialTheme.colorScheme.primary),
                )
            }
            items(deviceGroups, key = { "phone_${it.title}" }) { g ->
                AssistChip(
                    onClick = { onPickPhone(g) },
                    enabled = !adding,
                    label = { Text(stringResource(R.string.group_chip, g.title, g.members)) },
                    leadingIcon = { Icon(BIcons.Contacts, null, Modifier.size(18.dp)) },
                    shape = RoundedCornerShape(BarqShape.S),
                    colors = AssistChipDefaults.assistChipColors(leadingIconContentColor = MaterialTheme.colorScheme.tertiary),
                )
            }
        }
    }
}

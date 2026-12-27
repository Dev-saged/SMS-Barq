package dev.saged.barq.ui.settings

import kotlinx.coroutines.CoroutineScope
import dev.saged.barq.di.AppScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import dev.saged.barq.ui.components.localDigits
import dev.saged.barq.ui.components.TimeFormat
import dev.saged.barq.domain.PhoneUtils
import dev.saged.barq.data.db.LearnedReply
import dev.saged.barq.data.ConversationRepository
import dev.saged.barq.ui.theme.BarqShape
import dev.saged.barq.ui.motion.rememberPress
import dev.saged.barq.ui.motion.pressScale
import dev.saged.barq.ui.motion.entrance
import dev.saged.barq.ui.components.EmptyScene
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.saged.barq.R
import dev.saged.barq.ui.components.pluralText
import dev.saged.barq.data.BlockList
import dev.saged.barq.data.db.Category
import dev.saged.barq.data.db.CategoryRuleEntity
import dev.saged.barq.data.db.RuleDao
import dev.saged.barq.data.db.TemplateDao
import dev.saged.barq.data.db.TemplateEntity
import dev.saged.barq.data.settings.AppSettings
import dev.saged.barq.data.settings.AutoReplyMode
import dev.saged.barq.domain.ReplyTone
import dev.saged.barq.data.settings.SettingsRepository
import dev.saged.barq.domain.ReplyEngine
import dev.saged.barq.domain.ReplyIndex
import dev.saged.barq.ui.icons.BIcons
import dev.saged.barq.ui.components.icon
import dev.saged.barq.ui.components.label
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ToolsViewModel @Inject constructor(
    private val blockList: BlockList,
    private val rules: RuleDao,
    private val templates: TemplateDao,
    private val replyEngine: ReplyEngine,
    private val conversations: ConversationRepository,
    val settingsRepo: SettingsRepository,
    @AppScope private val appScope: CoroutineScope,
) : ViewModel() {
    private fun <T> kotlinx.coroutines.flow.Flow<List<T>>.state() = stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val numbers = blockList.numbers.state()
    val keywords = blockList.keywords.state()
    val ruleList = rules.observe().state()
    val templateList = templates.observe().state()
    val replyCount = replyEngine.count.stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    val replyBusy = replyEngine.busy
    val analysed = replyEngine.analysed.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val learned = replyEngine.learned.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val settings = settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private fun io(block: suspend () -> Unit) = viewModelScope.launch { block() }

    fun blockNumber(n: String) = io { blockList.blockNumber(n) }
    fun unblockNumber(e: dev.saged.barq.data.db.BlockedNumberEntity) = io { blockList.unblockNumber(e) }
    fun blockKeyword(k: String) = io { blockList.blockKeyword(k) }
    fun unblockKeyword(e: dev.saged.barq.data.db.BlockedKeywordEntity) = io { blockList.unblockKeyword(e) }

    /** Outlives the screen: leaving at once must not sort only half the conversations. */
    fun saveRule(sender: String, category: Category) = appScope.launch {
        val name = sender.trim()
        if (name.isEmpty()) return@launch
        // قاعدة واحدة لكل مرسل: الجديدة تحل محل القديمة
        val old = rules.all().firstOrNull { PhoneUtils.same(it.sender, name) || it.sender.equals(name, ignoreCase = true) }
        rules.upsert(CategoryRuleEntity(id = old?.id ?: 0, sender = name, category = category))
        conversations.reclassify(personalToo = true)
    }
    fun deleteRule(id: Long) = appScope.launch {
        rules.delete(id)
        conversations.reclassify(personalToo = true)
    }

    fun saveTemplate(t: TemplateEntity?, text: String) = io {
        if (text.isBlank()) return@io
        templates.upsert(t?.copy(text = text.trim()) ?: TemplateEntity(text = text.trim(), position = (templateList.value.maxOfOrNull { it.position } ?: -1) + 1))
    }
    fun deleteTemplate(id: Long) = io { templates.delete(id) }

    fun setAutoReplyMode(mode: AutoReplyMode) = io {
        settingsRepo.setAutoReplyMode(mode)
        if (mode == AutoReplyMode.LEARNED) replyEngine.catchUp()
    }

    fun setLearning(on: Boolean) = io {
        settingsRepo.setLearnReplies(on)
        if (on) replyEngine.catchUp()
    }

    fun rebuildReplies() = replyEngine.rebuild()
    fun clearReplies() = io { replyEngine.clear() }
    fun forgetReply(r: LearnedReply) = io { replyEngine.forget(r) }

    /** What the engine would answer to [incoming]: the reply and whether it would be sent by itself. */
    fun tryReply(incoming: String, onResult: (List<Pair<String, Boolean>>) -> Unit) = io {
        val found = replyEngine.preview(incoming)
        val sent = found.indexOfFirst { it.builtin || it.score >= ReplyIndex.AUTO_MIN }
        onResult(found.mapIndexed { i, s -> s.reply to (i == sent) })
    }

    fun update(block: suspend SettingsRepository.() -> Unit) = io { settingsRepo.block() }
}

// ---------------------------------------------------------------------------------- shared

@Composable
internal fun ListCard(title: String, subtitle: String? = null, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit) {
    val press = rememberPress()
    Row(
        modifier = Modifier
            .entrance()
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .then(if (onClick != null) Modifier.pressScale(press) else Modifier)
            .clip(RoundedCornerShape(BarqShape.M))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .then(if (onClick != null) Modifier.clickable(press, LocalIndication.current, onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing()
    }
}

@Composable
internal fun RemoveButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) { Icon(BIcons.Close, stringResource(R.string.remove)) }
}

@Composable
internal fun EmptyHint(text: String, icon: ImageVector = BIcons.Folder, hint: String = stringResource(R.string.empty_list_text)) {
    EmptyScene(icon, text, hint)
}

@Composable
internal fun AddFab(label: String, onClick: () -> Unit) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        icon = { Icon(BIcons.Plus, null) },
        text = { Text(label) },
        shape = RoundedCornerShape(BarqShape.M),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    )
}

@Composable
internal fun TextInputDialog(
    title: String,
    label: String,
    initial: String = "",
    secondLabel: String? = null,
    secondInitial: String = "",
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var first by remember { mutableStateOf(initial) }
    var second by remember { mutableStateOf(secondInitial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = first, onValueChange = { first = it }, label = { Text(label) }, modifier = Modifier.fillMaxWidth())
                if (secondLabel != null) {
                    OutlinedTextField(
                        value = second, onValueChange = { second = it }, label = { Text(secondLabel) },
                        minLines = 2, modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(first, second) }, enabled = first.isNotBlank()) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// ---------------------------------------------------------------------------------- blocked

@Composable
fun BlockedScreen(onBack: () -> Unit, vm: ToolsViewModel = hiltViewModel()) {
    val numbers by vm.numbers.collectAsStateWithLifecycle()
    val keywords by vm.keywords.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    var adding by remember { mutableStateOf(false) }

    SettingsScaffold(
        title = stringResource(R.string.blocked_title),
        onBack = onBack,
        floating = { AddFab(stringResource(if (tab == 0) R.string.block_number else R.string.block_keyword)) { adding = true } },
    ) {
        item {
            TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.numbers)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.keywords)) })
            }
            Text(
                stringResource(if (tab == 0) R.string.blocked_numbers_hint else R.string.blocked_keywords_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            )
        }
        if (tab == 0) {
            if (numbers.isEmpty()) item { EmptyHint(stringResource(R.string.nothing_here)) }
            items(numbers, key = { it.number }) { n -> ListCard(n.number) { RemoveButton { vm.unblockNumber(n) } } }
        } else {
            if (keywords.isEmpty()) item { EmptyHint(stringResource(R.string.nothing_here)) }
            items(keywords, key = { it.keyword }) { k -> ListCard(k.keyword) { RemoveButton { vm.unblockKeyword(k) } } }
        }
    }

    if (adding) {
        TextInputDialog(
            title = stringResource(if (tab == 0) R.string.block_number else R.string.block_keyword),
            label = stringResource(if (tab == 0) R.string.number else R.string.keyword),
            onDismiss = { adding = false },
            onSave = { v, _ ->
                adding = false
                if (tab == 0) vm.blockNumber(v) else vm.blockKeyword(v)
            },
        )
    }
}

// ---------------------------------------------------------------------------------- rules

@Composable
fun RulesScreen(onBack: () -> Unit, vm: ToolsViewModel = hiltViewModel()) {
    val rules by vm.ruleList.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }

    SettingsScaffold(
        title = stringResource(R.string.rules_title),
        onBack = onBack,
        floating = { AddFab(stringResource(R.string.add_rule)) { adding = true } },
    ) {
        item {
            Text(
                stringResource(R.string.rules_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            )
        }
        if (rules.isEmpty()) item { EmptyHint(stringResource(R.string.nothing_here)) }
        items(rules, key = { it.id }) { r ->
            ListCard(r.sender, r.category.label()) { RemoveButton { vm.deleteRule(r.id) } }
        }
    }

    if (adding) {
        var sender by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(Category.BANK) }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text(stringResource(R.string.add_rule)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = sender, onValueChange = { sender = it },
                        label = { Text(stringResource(R.string.sender_label)) },
                        supportingText = { Text(stringResource(R.string.sender_hint)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Category.entries.forEach { c ->
                            FilterChip(
                                selected = c == category,
                                onClick = { category = c },
                                label = { Text(c.label()) },
                                leadingIcon = { Icon(c.icon(), null, Modifier.size(16.dp)) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { adding = false; vm.saveRule(sender, category) }, enabled = sender.isNotBlank()) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

// ---------------------------------------------------------------------------------- templates

@Composable
fun TemplatesScreen(onBack: () -> Unit, vm: ToolsViewModel = hiltViewModel()) {
    val templates by vm.templateList.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<TemplateEntity?>(null) }
    var adding by remember { mutableStateOf(false) }

    SettingsScaffold(
        title = stringResource(R.string.templates_title),
        onBack = onBack,
        floating = { AddFab(stringResource(R.string.add_template)) { adding = true } },
    ) {
        item {
            Text(
                stringResource(R.string.templates_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            )
        }
        if (templates.isEmpty()) item { EmptyHint(stringResource(R.string.nothing_here)) }
        items(templates, key = { it.id }) { t ->
            ListCard(t.text, onClick = { editing = t }) { RemoveButton { vm.deleteTemplate(t.id) } }
        }
    }

    val current = editing
    if (adding || current != null) {
        TextInputDialog(
            title = stringResource(if (current != null) R.string.edit_template else R.string.add_template),
            label = stringResource(R.string.template_text),
            initial = current?.text.orEmpty(),
            onDismiss = { adding = false; editing = null },
            onSave = { v, _ ->
                vm.saveTemplate(current, v)
                adding = false
                editing = null
            },
        )
    }
}

// ---------------------------------------------------------------------------------- auto reply

@Composable
fun AutoReplyScreen(onBack: () -> Unit, openMemory: () -> Unit = {}, vm: ToolsViewModel = hiltViewModel()) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val learned by vm.replyCount.collectAsStateWithLifecycle()
    val busy by vm.replyBusy.collectAsStateWithLifecycle()
    val analysed by vm.analysed.collectAsStateWithLifecycle()
    var trying by remember { mutableStateOf(false) }
    var tryResult by remember { mutableStateOf<List<Pair<String, Boolean>>?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    var editingText by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf<Boolean?>(null) } // true = from, false = to
    var cooldownDialog by remember { mutableStateOf(false) }

    SettingsScaffold(
        title = stringResource(R.string.auto_reply_title),
        onBack = onBack,
    ) {
        item {
            val switchPress = rememberPress()
            val switchBg by animateColorAsState(
                if (s.autoReplyEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                label = "autoReply",
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .pressScale(switchPress)
                    .clip(RoundedCornerShape(BarqShape.XL))
                    .background(switchBg)
                    .toggleable(s.autoReplyEnabled, switchPress, LocalIndication.current, role = Role.Switch) { v -> vm.update { setAutoReplyEnabled(v) } }
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(BIcons.Robot, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.auto_reply_switch), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.auto_reply_switch_sub), style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = s.autoReplyEnabled, onCheckedChange = null)
            }
        }
        item {
            SettingsGroup(stringResource(R.string.auto_reply_mode)) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(16.dp).height(IntrinsicSize.Min)) {
                    SegmentedButton(
                        selected = s.autoReplyMode == AutoReplyMode.FIXED,
                        onClick = { vm.setAutoReplyMode(AutoReplyMode.FIXED) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        icon = { SegmentCheck(s.autoReplyMode == AutoReplyMode.FIXED) },
                        modifier = Modifier.fillMaxHeight(),
                    ) { Text(stringResource(R.string.mode_fixed), textAlign = TextAlign.Center) }
                    SegmentedButton(
                        selected = s.autoReplyMode == AutoReplyMode.LEARNED,
                        onClick = { vm.setAutoReplyMode(AutoReplyMode.LEARNED) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        icon = { SegmentCheck(s.autoReplyMode == AutoReplyMode.LEARNED) },
                        modifier = Modifier.fillMaxHeight(),
                    ) { Text(stringResource(R.string.mode_learned), textAlign = TextAlign.Center) }
                }
                Text(
                    stringResource(if (s.autoReplyMode == AutoReplyMode.FIXED) R.string.mode_fixed_sub else R.string.mode_learned_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                )
                if (s.autoReplyMode == AutoReplyMode.LEARNED) {
                    RowDivider()
                    Text(
                        stringResource(R.string.reply_tone),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp),
                    )
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(16.dp).height(IntrinsicSize.Min)) {
                        ReplyTone.entries.forEachIndexed { i, tone ->
                            SegmentedButton(
                                selected = s.replyTone == tone,
                                onClick = { vm.update { setReplyTone(tone) } },
                                shape = SegmentedButtonDefaults.itemShape(i, ReplyTone.entries.size),
                                icon = { SegmentCheck(s.replyTone == tone) },
                                modifier = Modifier.fillMaxHeight(),
                            ) {
                                Text(
                                    stringResource(
                                        when (tone) {
                                            ReplyTone.FORMAL -> R.string.tone_formal
                                            ReplyTone.FRIENDLY -> R.string.tone_friendly
                                            ReplyTone.BRIEF -> R.string.tone_brief
                                        },
                                    ),
                                )
                            }
                        }
                    }
                }
                RowDivider()
                ClickRow(BIcons.Edit, stringResource(R.string.fixed_reply_text), s.autoReplyText) { editingText = true }
            }
        }
        item {
            SettingsGroup(stringResource(R.string.reply_memory)) {
                SwitchRow(
                    BIcons.Sparkle, stringResource(R.string.learn_replies), stringResource(R.string.learn_replies_sub),
                    s.learnReplies,
                ) { v -> vm.setLearning(v) }
                RowDivider()
                ClickRow(
                    BIcons.Chats, stringResource(R.string.reply_learned_title),
                    if (busy) stringResource(R.string.reply_rebuilding)
                    else stringResource(R.string.reply_learned_sub, localDigits(analysed), localDigits(learned)),
                    onClick = openMemory,
                )
                RowDivider()
                ClickRow(BIcons.Flask, stringResource(R.string.reply_try)) { trying = true }
                RowDivider()
                ClickRow(
                    BIcons.Rewind, stringResource(R.string.reply_rebuild),
                    if (busy) stringResource(R.string.reply_rebuilding) else null,
                ) { if (!busy) vm.rebuildReplies() }
                RowDivider()
                ClickRow(BIcons.Trash, stringResource(R.string.reply_clear)) { confirmClear = true }
            }
            Text(
                stringResource(R.string.reply_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            )
        }
        item {
            SettingsGroup(stringResource(R.string.auto_reply_conditions)) {
                SwitchRow(
                    BIcons.Contacts, stringResource(R.string.contacts_only), stringResource(R.string.contacts_only_sub),
                    s.autoReplyContactsOnly,
                ) { v -> vm.update { setAutoReplyContactsOnly(v) } }
                RowDivider()
                ClickRow(BIcons.Timer, stringResource(R.string.cooldown), cooldownLabel(s.autoReplyCooldownMin)) {
                    cooldownDialog = true
                }
                RowDivider()
                SwitchRow(
                    BIcons.MoonSleep, stringResource(R.string.time_window),
                    stringResource(R.string.time_window_value, hm(s.autoReplyFromMin, s), hm(s.autoReplyToMin, s)),
                    s.autoReplyWindow,
                ) { v -> vm.update { setAutoReplyWindow(v) } }
                if (s.autoReplyWindow) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TextButton(onClick = { pickTime = true }) { Text(stringResource(R.string.from_time, hm(s.autoReplyFromMin, s))) }
                        TextButton(onClick = { pickTime = false }) { Text(stringResource(R.string.to_time, hm(s.autoReplyToMin, s))) }
                    }
                }
            }
            Text(
                stringResource(R.string.auto_reply_safety),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            )
        }
    }

    if (editingText) {
        TextInputDialog(
            title = stringResource(R.string.fixed_reply_text),
            label = stringResource(R.string.reply_text),
            initial = s.autoReplyText,
            onDismiss = { editingText = false },
            onSave = { v, _ ->
                editingText = false
                if (v.isNotBlank()) vm.update { setAutoReplyText(v.trim()) }
            },
        )
    }
    if (trying) {
        TextInputDialog(
            title = stringResource(R.string.reply_try),
            label = stringResource(R.string.reply_try_hint),
            onDismiss = { trying = false },
            onSave = { v, _ ->
                trying = false
                if (v.isNotBlank()) vm.tryReply(v) { tryResult = it }
            },
        )
    }
    tryResult?.let { found ->
        AlertDialog(
            onDismissRequest = { tryResult = null },
            title = { Text(stringResource(R.string.reply_try)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (found.isEmpty()) Text(stringResource(R.string.reply_try_none))
                    found.forEach { (reply, auto) ->
                        Text(stringResource(if (auto) R.string.reply_try_auto else R.string.reply_try_suggest, reply))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { tryResult = null }) { Text(stringResource(android.R.string.ok)) } },
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.reply_clear)) },
            text = { Text(stringResource(R.string.reply_clear_q)) },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; vm.clearReplies() }) { Text(stringResource(R.string.reply_clear)) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (cooldownDialog) {
        val options = listOf(0, 5, 15, 30, 60, 180, 720, 1440).map { it to cooldownLabel(it) }
        ChoiceDialog(stringResource(R.string.cooldown), options, s.autoReplyCooldownMin, { cooldownDialog = false }) { v ->
            cooldownDialog = false
            vm.update { setAutoReplyCooldown(v) }
        }
    }
    pickTime?.let { isFrom -> key(isFrom) {
        val minutes = if (isFrom) s.autoReplyFromMin else s.autoReplyToMin
        val state = rememberTimePickerState(initialHour = minutes / 60, initialMinute = minutes % 60, is24Hour = s.use24h)
        AlertDialog(
            onDismissRequest = { pickTime = null },
            text = { TimePicker(state) },
            confirmButton = {
                TextButton(onClick = {
                    val v = state.hour * 60 + state.minute
                    pickTime = null
                    vm.update { if (isFrom) setAutoReplyFrom(v) else setAutoReplyTo(v) }
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { pickTime = null }) { Text(stringResource(R.string.cancel)) } },
        )
    } }
}

/** The tick of the chosen segment; with very large text the words need its room. */
@Composable
private fun SegmentCheck(active: Boolean) {
    if (LocalDensity.current.fontScale < 1.5f) SegmentedButtonDefaults.Icon(active)
}

@Composable
private fun cooldownLabel(minutes: Int): String =
    if (minutes == 0) stringResource(R.string.cooldown_instant) else pluralText(R.plurals.cooldown_value, minutes, minutes)

private fun hm(minutes: Int, s: AppSettings): String = TimeFormat.clock(
    java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, minutes / 60)
        set(java.util.Calendar.MINUTE, minutes % 60)
    }.timeInMillis,
    s,
)

// ---------------------------------------------------------------------------------- learned replies

/** What Barq learned, most used first; removing one also keeps it from being learned back. */
@Composable
fun LearnedRepliesScreen(onBack: () -> Unit, vm: ToolsViewModel = hiltViewModel()) {
    val list by vm.learned.collectAsStateWithLifecycle()
    val analysed by vm.analysed.collectAsStateWithLifecycle()
    val total by vm.replyCount.collectAsStateWithLifecycle()
    SettingsScaffold(title = stringResource(R.string.reply_learned_title), onBack = onBack, bottomPadding = 24.dp) {
        item {
            Text(
                stringResource(R.string.reply_learned_sub, localDigits(analysed), localDigits(total)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            )
        }
        if (list.isEmpty()) item { EmptyHint(stringResource(R.string.nothing_here), BIcons.Sparkle, stringResource(R.string.learn_replies_sub)) }
        items(list, key = { it.incoming + "\n" + it.reply }) { r ->
            ListCard(r.reply, stringResource(R.string.reply_learned_for, r.incoming)) { RemoveButton { vm.forgetReply(r) } }
        }
    }
}

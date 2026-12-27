package dev.saged.barq.ui.thread

import androidx.compose.foundation.border
import dev.saged.barq.domain.Completion
import dev.saged.barq.ui.theme.barColor
import dev.saged.barq.ui.components.contentSheet
import dev.saged.barq.ui.theme.BarqShape
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.height
import dev.saged.barq.ui.motion.Entrance
import dev.saged.barq.ui.motion.rememberSkeletonVisible
import dev.saged.barq.ui.motion.rememberPress
import dev.saged.barq.ui.motion.rememberHaptics
import dev.saged.barq.ui.motion.rememberEntrance
import dev.saged.barq.ui.motion.pressScale
import dev.saged.barq.ui.motion.entrance
import dev.saged.barq.ui.motion.LocalEntrance
import dev.saged.barq.ui.components.sharedName
import dev.saged.barq.ui.components.ThreadSkeleton
import dev.saged.barq.ui.components.EmptyScene
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.LocalIndication
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import dev.saged.barq.domain.TextNorm
import dev.saged.barq.ui.components.sharedAvatar
import dev.saged.barq.ui.icons.BIcons
import dev.saged.barq.ui.theme.islandColor
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import android.widget.Toast
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.saged.barq.notifications.ActiveThread
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import dev.saged.barq.R
import dev.saged.barq.data.db.Box as MsgBox
import dev.saged.barq.data.db.MessageEntity
import dev.saged.barq.domain.PhoneUtils
import dev.saged.barq.domain.ReactionText
import dev.saged.barq.notifications.NotificationActionReceiver
import dev.saged.barq.ui.components.Avatar
import dev.saged.barq.ui.components.TimeFormat
import dev.saged.barq.ui.inbox.ConfirmDialog

@Composable
fun ThreadScreen(
    onBack: () -> Unit,
    forward: (String) -> Unit,
    openContact: (Long) -> Unit,
    vm: ThreadViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val conversation by vm.conversation.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val templates by vm.templates.collectAsStateWithLifecycle()
    val suggestions by vm.suggestions.collectAsStateWithLifecycle()
    val completions by vm.completions.collectAsStateWithLifecycle()
    val text by vm.text.collectAsStateWithLifecycle()
    val count by vm.count.collectAsStateWithLifecycle()
    val subId by vm.subId.collectAsStateWithLifecycle()
    val sims by vm.sims.collectAsStateWithLifecycle()
    val focusIndex by vm.focusIndex.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val searchHits by vm.searchHits.collectAsStateWithLifecycle()
    val searchIndex by vm.searchIndex.collectAsStateWithLifecycle()
    val searchTarget by vm.searchTarget.collectAsStateWithLifecycle()
    val newFrom by vm.newFrom.collectAsStateWithLifecycle()
    val pagingItems = vm.messages.collectAsLazyPagingItems()
    val listState = rememberLazyListState()
    var highlightId by remember { mutableLongStateOf(-1L) }
    var focusDone by remember { mutableStateOf(false) }
    val restoreIndex by vm.restoreIndex.collectAsStateWithLifecycle()
    var restoreDone by rememberSaveable { mutableStateOf(false) }
    val loadedAt: (Int) -> Boolean = { i -> i < pagingItems.itemCount && pagingItems.peek(i) != null }

    var menu by remember { mutableStateOf(false) }
    var showSchedule by remember { mutableStateOf(false) }
    var showCategory by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmBlock by remember { mutableStateOf(false) }
    var messageMenu by remember { mutableStateOf<MessageEntity?>(null) }

    val conv = conversation
    val addresses = conv?.addresses.orEmpty()
    val haptic = rememberHaptics()
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    // Opened on one message or where the reader stopped: the list starts far back, so no entrance around it.
    val entrance = if (vm.opensBack) remember { Entrance(played = true) } else rememberEntrance()
    val canReply = PhoneUtils.splitAddresses(addresses).all { PhoneUtils.isPhoneNumber(it) }
    val today = stringResource(R.string.today)
    val yesterday = stringResource(R.string.yesterday)

    // While this conversation is on screen, new messages here are read at once (no notification).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        ActiveThread.set(vm.threadId)
        vm.refreshSims()
        vm.onShown()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { ActiveThread.clear(vm.threadId) }
    DisposableEffect(Unit) { onDispose { ActiveThread.clear(vm.threadId) } }

    // New messages arrive at index 0 — follow them when already at the bottom. Only a really new
    // message counts (loading older pages while scrolling up changes nothing here).
    val newestId = if (pagingItems.itemCount > 0) pagingItems.peek(0)?.id else null
    var seenNewest by rememberSaveable { mutableStateOf<Long?>(null) }
    var newBelow by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(newestId) {
        if (newestId == null) return@LaunchedEffect
        val restoring = restoreIndex >= 0 && !restoreDone
        if (focusIndex < 0 && !restoring && listState.firstVisibleItemIndex <= 1) listState.animateScrollToItem(0)
        else if (seenNewest != null && seenNewest != newestId) newBelow = true
        seenNewest = newestId
        vm.markRead()
    }

    // Opened from a search result: settle on that message (while its neighbours load) and flash it.
    LaunchedEffect(focusIndex) {
        if (focusDone || focusIndex < 0) return@LaunchedEffect
        if (!listState.settleOn(focusIndex, loaded = loadedAt)) return@LaunchedEffect
        focusDone = true
        highlightId = vm.focusId
        delay(2_200)
        highlightId = -1L
    }

    // Back where the reader stopped last time (same bottom message and offset), once per open.
    LaunchedEffect(restoreIndex) {
        if (restoreDone || restoreIndex < 0) return@LaunchedEffect
        listState.restoreTo(restoreIndex, vm.restoreOffset, loadedAt)
        restoreDone = true
    }
    val awayFromNewest by remember { derivedStateOf { listState.firstVisibleItemIndex > 3 } }
    LaunchedEffect(awayFromNewest) { if (!awayFromNewest) newBelow = false }
    val searchOpen by rememberUpdatedState(searchQuery != null)
    fun savePosition() {
        if (searchOpen) return
        val first = listState.firstVisibleItemIndex
        vm.savePosition(
            first, listState.firstVisibleItemScrollOffset,
            if (loadedAt(first)) pagingItems.peek(first)?.id else null,
            if (loadedAt(0)) pagingItems.peek(0)?.id else null,
        )
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { savePosition() }
    DisposableEffect(Unit) { onDispose { savePosition() } }

    // Search in this conversation: jump to the shown result and keep it highlighted.
    BackHandler(enabled = searchQuery != null) { vm.closeSearch() }
    val hitIds = remember(searchHits) { searchHits.mapTo(HashSet()) { it.id } }
    val searchTerms = remember(searchQuery) { searchQuery?.takeIf { it.isNotBlank() }?.let { TextNorm.highlightTerms(it) } ?: emptyList() }
    val currentHitId = if (searchQuery != null) searchHits.getOrNull(searchIndex)?.id ?: -1L else -1L
    LaunchedEffect(searchTarget) {
        if (searchTarget >= 0) listState.settleOn(searchTarget, loaded = loadedAt)
    }

    Scaffold(
        containerColor = barColor(),
        topBar = {
            Column {
            if (searchQuery != null) {
                ThreadSearchBar(
                    query = searchQuery.orEmpty(),
                    position = if (searchHits.isEmpty()) 0 else searchIndex + 1,
                    total = searchHits.size,
                    onQuery = vm::onSearch,
                    onOlder = vm::olderHit,
                    onNewer = vm::newerHit,
                    onClose = vm::closeSearch,
                )
            } else TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(BIcons.Back, stringResource(R.string.back)) }
                },
                title = {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(BarqShape.S))
                            .combinedClickable(
                                enabled = conv != null,
                                onClick = { conv?.let { openContact(it.threadId) } },
                                onLongClick = {
                                    conv?.let {
                                        NotificationActionReceiver.copyText(context, PhoneUtils.localJoined(it.addresses))
                                        haptic.confirm()
                                    }
                                },
                            )
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (conv != null) {
                            Avatar(
                                conv.displayName, conv.addresses, conv.threadId, conv.category, size = 40.dp,
                                modifier = Modifier.sharedAvatar(conv.threadId),
                            )
                        }
                        Column {
                            Text(
                                conv?.displayName.orEmpty(),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = if (conv != null) Modifier.sharedName(conv.threadId) else Modifier,
                            )
                            if (conv != null && conv.displayName != conv.addresses && conv.displayName.any { it.isLetter() }) {
                                Text(
                                    PhoneUtils.localJoined(conv.addresses),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        textDirection = TextDirection.Ltr,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(BarqShape.XS))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                        .clickable {
                                            NotificationActionReceiver.copyText(context, PhoneUtils.localJoined(conv.addresses))
                                            haptic.confirm()
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                },
                actions = {
                    if (canReply && PhoneUtils.splitAddresses(addresses).size == 1) {
                        IconButton(onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(addresses))))
                            }
                        }) { Icon(BIcons.Phone, stringResource(R.string.call), tint = MaterialTheme.colorScheme.primary) }
                    }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(BIcons.More, stringResource(R.string.more)) }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.search_in_conversation)) },
                                leadingIcon = { Icon(BIcons.Search, null) },
                                onClick = { menu = false; vm.openSearch() },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(if (conv?.pinned == true) R.string.unpin else R.string.pin)) },
                                leadingIcon = { Icon(BIcons.Pin, null) },
                                onClick = { menu = false; vm.togglePin() },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(if (conv?.muted == true) R.string.unmute else R.string.mute)) },
                                leadingIcon = {
                                    Icon(if (conv?.muted == true) BIcons.Bell else BIcons.BellOff, null)
                                },
                                onClick = { menu = false; vm.toggleMute() },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.conversation_notifications)) },
                                leadingIcon = { Icon(BIcons.BellRing, null) },
                                onClick = { menu = false; vm.openNotificationSettings() },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.set_category)) },
                                leadingIcon = { Icon(BIcons.Category, null) },
                                onClick = { menu = false; showCategory = true },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.archive)) },
                                leadingIcon = { Icon(BIcons.Archive, null) },
                                onClick = { menu = false; vm.archive(onBack) },
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.block)) },
                                leadingIcon = { Icon(BIcons.Block, null) },
                                onClick = { menu = false; confirmBlock = true },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.delete_conversation)) },
                                leadingIcon = { Icon(BIcons.Trash, null) },
                                onClick = { menu = false; confirmDelete = true },
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = barColor()),
            )
            }
        },
        bottomBar = {
            if (canReply) {
                Composer(
                    text = text,
                    count = count,
                    showCounter = settings.showCounter,
                    templates = templates.map { it.text },
                    suggestions = suggestions,
                    completions = completions,
                    onCompletion = { haptic.tick(); vm.takeCompletion(it) },
                    onSuggestion = vm::insertSuggestion,
                    onBlockSuggestion = vm::blockSuggestion,
                    sims = sims,
                    subId = subId,
                    onText = vm::onTextChange,
                    onTemplate = vm::insertTemplate,
                    onPickSim = vm::pickSim,
                    onSchedule = { showSchedule = true },
                    onSend = { haptics.confirm(); vm.send() },
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .clip(RoundedCornerShape(BarqShape.XL))
                        .background(MaterialTheme.colorScheme.background)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(BIcons.Lock, null, Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.cannot_reply), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        floatingActionButton = {
            ToNewestButton(visible = awayFromNewest && searchQuery == null, hasNew = newBelow) {
                haptic.tick()
                scope.launch {
                    // من بعيد قفزة مباشرة، ومن قريب حركة
                    if (listState.firstVisibleItemIndex > 30) listState.scrollToItem(0) else listState.animateScrollToItem(0)
                }
            }
        },
    ) { padding ->
        val reading = pagingItems.itemCount == 0 && !pagingItems.loadState.append.endOfPaginationReached
        val skeleton = rememberSkeletonVisible(reading)
        if (skeleton) {
            ThreadSkeleton(Modifier.contentSheet(padding))
        } else if (pagingItems.itemCount == 0 && !reading) {
            Box(Modifier.contentSheet(padding).verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                EmptyScene(
                    BIcons.Messages, stringResource(R.string.thread_empty),
                    if (canReply) stringResource(R.string.thread_empty_text) else stringResource(R.string.empty_inbox_text),
                )
            }
        }
        CompositionLocalProvider(LocalEntrance provides entrance) {
        LazyColumn(
            state = listState,
            reverseLayout = true,
            contentPadding = PaddingValues(vertical = 8.dp),
            modifier = Modifier.contentSheet(padding),
        ) {
            items(
                count = if (skeleton) 0 else pagingItems.itemCount,
                key = pagingItems.itemKey { it.id },
                contentType = pagingItems.itemContentType { "message" },
            ) { index ->
                // A message not read yet keeps a bubble-sized place, so a jump far back stays put.
                val m = pagingItems[index] ?: run {
                    Box(Modifier.fillMaxWidth().height(PLACEHOLDER_HEIGHT))
                    return@items
                }
                val older = if (index + 1 < pagingItems.itemCount) pagingItems.peek(index + 1) else null
                val newer = if (index > 0) pagingItems.peek(index - 1) else null
                Column(Modifier.entrance()) {
                    if (older == null || !TimeFormat.isSameDay(older.date, m.date)) {
                        DayHeader(TimeFormat.dayHeader(m.date, settings, today, yesterday))
                    }
                    newFrom?.takeIf { it.first == m.id }?.let { NewMessagesDivider(it.second) }
                    Box {
                        MessageBubble(
                            message = m,
                            settings = settings,
                            highlighted = m.id == highlightId || m.id == currentHitId,
                            marks = when {
                                searchQuery != null && m.id in hitIds -> searchTerms
                                m.id == vm.focusId -> vm.searchedTerms
                                else -> emptyList()
                            },
                            onLongPress = { messageMenu = m },
                            onResend = { vm.resend(m.id) },
                            onCancelScheduled = { vm.cancelScheduled(m.id) },
                            joinsOlder = m.id != newFrom?.first && m.joins(older),
                            joinsNewer = (newer == null || newer.id != newFrom?.first) && m.joins(newer),
                        )
                        MessageMenu(
                            message = messageMenu?.takeIf { it.id == m.id },
                            onDismiss = { messageMenu = null },
                            onCopy = {
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                cm.setPrimaryClip(ClipData.newPlainText("sms", m.body))
                            },
                            onCopyCode = { code -> NotificationActionReceiver.copyToClipboard(context, code) },
                            onCopyNumber = { NotificationActionReceiver.copyText(context, PhoneUtils.localPs(m.address)) },
                            onForward = { forward(m.body) },
                            onResend = { vm.resend(m.id) },
                            onDelete = { vm.deleteMessage(m.id) },
                            onReact = { emoji -> vm.react(m.id, emoji) },
                            onStar = { vm.setStarred(m.id, !m.starred) },
                        )
                    }
                }
            }
        }
        }
    }

    if (showSchedule) {
        ScheduleDialog(
            onDismiss = { showSchedule = false },
            onPick = { at -> showSchedule = false; haptics.confirm(); vm.send(at) },
        )
    }
    if (showCategory && conv != null) {
        CategoryDialog(
            current = conv.category,
            onDismiss = { showCategory = false },
            onPick = { showCategory = false; vm.setCategory(it) },
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            text = stringResource(R.string.confirm_delete_conversation),
            onConfirm = { confirmDelete = false; vm.delete(onBack) },
            onDismiss = { confirmDelete = false },
        )
    }
    if (confirmBlock) {
        ConfirmDialog(
            text = stringResource(R.string.confirm_block),
            confirm = stringResource(R.string.block),
            onConfirm = { confirmBlock = false; vm.block(onBack) },
            onDismiss = { confirmBlock = false },
        )
    }
}

/** Back to the newest message; a dot says one arrived while reading older ones. */
@Composable
internal fun ToNewestButton(visible: Boolean, hasNew: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    AnimatedVisibility(visible, enter = fadeIn() + scaleIn(initialScale = 0.8f), exit = fadeOut() + scaleOut(targetScale = 0.8f)) {
        val label = stringResource(if (hasNew) R.string.to_newest_new else R.string.to_newest)
        Box {
            FilledIconButton(
                onClick = onClick,
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = scheme.surfaceContainerHighest, contentColor = scheme.onSurface,
                ),
            ) { Icon(BIcons.ChevronDown, label) }
            if (hasNew) {
                Box(
                    Modifier.align(Alignment.TopEnd).size(14.dp).clip(CircleShape)
                        .background(scheme.background).padding(2.dp).clip(CircleShape).background(scheme.primary),
                )
            }
        }
    }
}

@Composable
private fun MessageMenu(
    message: MessageEntity?,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onCopyCode: (String) -> Unit,
    onCopyNumber: () -> Unit,
    onForward: () -> Unit,
    onResend: () -> Unit,
    onDelete: () -> Unit,
    onReact: (String) -> Unit,
    onStar: () -> Unit,
) {
    DropdownMenu(expanded = message != null, onDismissRequest = onDismiss) {
        if (message == null) return@DropdownMenu
        // Reactions first: one tap, like in chat apps. The same one again removes it.
        if (message.box != MsgBox.QUEUED || message.scheduledAt == 0L) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                ReactionText.choices.forEach { emoji ->
                    val chosen = message.reaction == emoji
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (chosen) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0f))
                            .clickable { onDismiss(); onReact(emoji) },
                        contentAlignment = Alignment.Center,
                    ) { dev.saged.barq.ui.components.Emoji(emoji, 30.dp) }
                }
            }
            HorizontalDivider()
        }
        DropdownMenuItem(
            text = { Text(stringResource(R.string.copy_text)) },
            leadingIcon = { Icon(BIcons.Copy, null) },
            onClick = { onDismiss(); onCopy() },
        )
        message.otp?.let { code ->
            DropdownMenuItem(
                text = { Text(stringResource(R.string.copy_code_value, code)) },
                leadingIcon = { Icon(BIcons.ShieldCheck, null) },
                onClick = { onDismiss(); onCopyCode(code) },
            )
        }
        if (message.box == MsgBox.INBOX && PhoneUtils.isPhoneNumber(message.address)) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.copy_number)) },
                leadingIcon = { Icon(BIcons.Phone, null) },
                onClick = { onDismiss(); onCopyNumber() },
            )
        }
        DropdownMenuItem(
            text = { Text(stringResource(if (message.starred) R.string.unstar else R.string.star)) },
            leadingIcon = { Icon(if (message.starred) BIcons.Star else BIcons.StarFilled, null) },
            onClick = { onDismiss(); onStar() },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.forward)) },
            leadingIcon = { Icon(BIcons.Forward, null) },
            onClick = { onDismiss(); onForward() },
        )
        if (message.box == MsgBox.FAILED) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.resend)) },
                leadingIcon = { Icon(BIcons.Refresh, null) },
                onClick = { onDismiss(); onResend() },
            )
        }
        DropdownMenuItem(
            text = { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) },
            leadingIcon = { Icon(BIcons.Trash, null, tint = MaterialTheme.colorScheme.error) },
            onClick = { onDismiss(); onDelete() },
        )
    }
}

/** The top bar while searching inside the conversation: field, "3 / 12", older / newer, close. */
@Composable
private fun ThreadSearchBar(
    query: String,
    position: Int,
    total: Int,
    onQuery: (String) -> Unit,
    onOlder: () -> Unit,
    onNewer: () -> Unit,
    onClose: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onClose) { Icon(BIcons.Close, stringResource(R.string.close_search)) }
        },
        title = {
            Box(Modifier.fillMaxWidth()) {
                if (query.isEmpty()) {
                    Text(stringResource(R.string.search_in_conversation_hint), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface, textDirection = TextDirection.Content),
                    cursorBrush = SolidColor(scheme.primary),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            }
        },
        actions = {
            if (query.isNotBlank()) {
                Text(
                    if (total == 0) stringResource(R.string.search_no_results) else "${dev.saged.barq.ui.components.localDigits(position)} / ${dev.saged.barq.ui.components.localDigits(total)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            IconButton(onClick = onOlder, enabled = total > 0) { Icon(BIcons.ChevronUp, stringResource(R.string.search_older)) }
            IconButton(onClick = onNewer, enabled = total > 0) { Icon(BIcons.ChevronDown, stringResource(R.string.search_newer)) }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = barColor()),
    )
}

@Composable
fun Composer(
    text: String,
    count: SmsCount,
    showCounter: Boolean,
    templates: List<String>,
    sims: List<dev.saged.barq.data.sim.SimInfo>,
    subId: Int,
    onText: (String) -> Unit,
    onTemplate: (String) -> Unit,
    suggestions: List<String> = emptyList(),
    completions: List<Completion> = emptyList(),
    onCompletion: (Completion) -> Unit = {},
    onSuggestion: (String) -> Unit = {},
    onBlockSuggestion: (String) -> Unit = {},
    onPickSim: (Int) -> Unit,
    onSchedule: () -> Unit,
    onSend: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(barColor())
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        dev.saged.barq.ui.components.SimSwitch(sims, subId, onPickSim)
        if (text.isBlank() && suggestions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val context = LocalContext.current
                suggestions.forEachIndexed { i, r ->
                    SuggestionChip(
                        text = r,
                        first = i == 0,
                        onClick = { onSuggestion(r) },
                        onBlock = {
                            onBlockSuggestion(r)
                            Toast.makeText(context, R.string.reply_blocked_done, Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            }
        }
        // أثناء الكتابة تكملة الجملة مكان القوالب، فلا يعلو الشريط ولا يقفز
        val completing = text.isNotBlank() && completions.isNotEmpty()
        if (completing) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                completions.forEachIndexed { i, c ->
                    AssistChip(
                        onClick = { onCompletion(c) },
                        label = { Text(c.label, maxLines = 1) },
                        leadingIcon = if (i == 0) {
                            { Icon(BIcons.Sparkle, null, Modifier.size(16.dp), tint = scheme.primary) }
                        } else null,
                        shape = RoundedCornerShape(BarqShape.S),
                        colors = AssistChipDefaults.assistChipColors(containerColor = scheme.background),
                    )
                }
            }
        }
        if (templates.isNotEmpty() && !completing) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                templates.forEachIndexed { i, t ->
                    AssistChip(
                        onClick = { onTemplate(t) },
                        label = { Text(t, maxLines = 1) },
                        leadingIcon = if (i == 0) {
                            { Icon(BIcons.Bolt, null, Modifier.size(16.dp), tint = scheme.primary) }
                        } else null,
                        shape = RoundedCornerShape(BarqShape.S),
                        colors = AssistChipDefaults.assistChipColors(containerColor = scheme.background),
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(BarqShape.XL))
                    .background(scheme.background)
                    .padding(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f).padding(vertical = 10.dp)) {
                    if (text.isEmpty()) {
                        Text(stringResource(R.string.compose_hint), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = onText,
                        maxLines = 6,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface, textDirection = TextDirection.Content),
                        cursorBrush = SolidColor(scheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (showCounter && count.parts > 0) {
                    Text(
                        "${count.parts} · ${count.remaining}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (count.parts > 1) scheme.primary else scheme.onSurfaceVariant,
                        fontWeight = if (count.parts > 1) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                IconButton(onClick = onSchedule, modifier = Modifier.size(40.dp)) {
                    Icon(BIcons.Clock, stringResource(R.string.schedule_send), tint = scheme.primary)
                }
            }
            val press = rememberPress()
            FilledIconButton(
                onClick = onSend,
                enabled = text.isNotBlank(),
                interactionSource = press,
                modifier = Modifier.pressScale(press, 0.9f).size(52.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = scheme.primary),
            ) {
                Icon(BIcons.Send, stringResource(R.string.send))
            }
        }
    }
}

/** A reply chip: tap to use it, long-press (or the accessibility action) to never see it again. */
@Composable
private fun SuggestionChip(text: String, first: Boolean, onClick: () -> Unit, onBlock: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptic = rememberHaptics()
    var menu by remember { mutableStateOf(false) }
    val blockLabel = stringResource(R.string.reply_block)
    val press = rememberPress()
    Box(
        modifier = Modifier
            .pressScale(press)
            .minimumInteractiveComponentSize()
            .combinedClickable(
                interactionSource = press,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = { haptic.confirm(); menu = true },
            )
            .semantics { customActions = listOf(CustomAccessibilityAction(blockLabel) { onBlock(); true }) },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(BarqShape.M))
                .background(scheme.background)
                .border(1.dp, scheme.primary.copy(alpha = 0.45f), RoundedCornerShape(BarqShape.M))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (first) Icon(BIcons.Sparkle, null, Modifier.size(16.dp), tint = scheme.primary)
            Text(text, maxLines = 1, style = MaterialTheme.typography.labelLarge, color = scheme.primary)
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text(blockLabel) }, onClick = { menu = false; onBlock() })
        }
    }
}

private val PLACEHOLDER_HEIGHT = 64.dp

package dev.saged.barq.ui.inbox

import kotlinx.coroutines.withTimeoutOrNull
import dev.saged.barq.ui.theme.barColor
import dev.saged.barq.ui.components.contentSheet
import androidx.compose.foundation.layout.windowInsetsPadding
import dev.saged.barq.ui.theme.BarqShape
import dev.saged.barq.ui.components.localDigits
import dev.saged.barq.ui.motion.rememberSkeletonVisible
import dev.saged.barq.ui.motion.rememberPress
import dev.saged.barq.ui.motion.rememberHaptics
import dev.saged.barq.ui.motion.rememberEntrance
import dev.saged.barq.ui.motion.pressScale
import dev.saged.barq.ui.motion.entrance
import dev.saged.barq.ui.motion.MotionSpecs
import dev.saged.barq.ui.motion.LocalEntrance
import dev.saged.barq.ui.motion.AnimatedNumber
import dev.saged.barq.ui.components.ListSkeleton
import dev.saged.barq.ui.components.EmptyScene
import androidx.paging.LoadState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.layout.onSizeChanged
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import dev.saged.barq.domain.PhoneUtils
import androidx.compose.runtime.saveable.rememberSaveable
import dev.saged.barq.domain.SearchDirection
import dev.saged.barq.domain.SearchFilters
import dev.saged.barq.domain.SearchHas
import dev.saged.barq.domain.SearchPeriod
import kotlin.math.abs
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import dev.saged.barq.R
import dev.saged.barq.ui.components.pluralText
import dev.saged.barq.data.db.Category
import dev.saged.barq.data.db.ConversationEntity
import dev.saged.barq.data.db.done
import dev.saged.barq.data.db.BatchCounts
import dev.saged.barq.data.db.finished
import dev.saged.barq.data.db.MessageEntity
import dev.saged.barq.data.db.SearchHit
import dev.saged.barq.data.settings.AppSettings
import dev.saged.barq.data.settings.SwipeAction
import dev.saged.barq.domain.TextNorm
import dev.saged.barq.notifications.NotificationActionReceiver
import dev.saged.barq.ui.MainViewModel
import dev.saged.barq.ui.components.Avatar
import dev.saged.barq.ui.Routes
import dev.saged.barq.ui.components.LocalBottomBarInset
import dev.saged.barq.ui.components.LocalTabReselect
import dev.saged.barq.ui.icons.BIcons
import dev.saged.barq.ui.theme.islandColor
import dev.saged.barq.ui.components.ConversationRow
import dev.saged.barq.ui.components.TimeFormat
import dev.saged.barq.ui.components.label
import dev.saged.barq.ui.components.rememberContactName
import dev.saged.barq.ui.components.rememberDefaultSmsRequest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val SCROLL_RESTORE_MS = 3_000L

@Composable
fun InboxScreen(
    mainViewModel: MainViewModel,
    openThread: (Long) -> Unit,
    openThreadAt: (threadId: Long, messageId: Long, query: String) -> Unit,
    newMessage: () -> Unit,
    openArchive: () -> Unit,
    openBin: () -> Unit,
    openStarred: () -> Unit,
    openFailed: () -> Unit,
    openSettings: () -> Unit,
    openContact: (Long) -> Unit,
    openCrashLog: () -> Unit,
    openBatch: (Long) -> Unit,
    openExternal: (Long) -> Unit,
    openSendLimit: () -> Unit,
    vm: InboxViewModel = hiltViewModel(),
) {
    val pagingItems = vm.conversationsPaged.collectAsLazyPagingItems()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val unreadOnly by vm.unreadOnly.collectAsStateWithLifecycle()
    val failedCount by vm.failedCount.collectAsStateWithLifecycle()
    val unread by vm.unread.collectAsStateWithLifecycle()
    val openUnread by mainViewModel.openUnread.collectAsStateWithLifecycle()
    var confirmReadAll by remember { mutableStateOf(false) }
    // Without the recycle bin a delete is final, so it asks first; blocking several always asks.
    var confirmDelete by remember { mutableStateOf<List<Long>?>(null) }
    var confirmBlock by remember { mutableStateOf(false) }
    val query by vm.query.collectAsStateWithLifecycle()
    val selection by vm.selection.collectAsStateWithLifecycle()
    val otp by vm.freshOtp.collectAsStateWithLifecycle()
    val spamCount by vm.spamCount.collectAsStateWithLifecycle()
    val allHits by vm.messageHits.collectAsStateWithLifecycle()
    val hits by vm.shownHits.collectAsStateWithLifecycle()
    val hitThread by vm.hitThread.collectAsStateWithLifecycle()
    val bulk by vm.bulk.collectAsStateWithLifecycle()
    val external by vm.external.collectAsStateWithLifecycle()
    val gateway by vm.gateway.collectAsStateWithLifecycle()
    val isDefault by mainViewModel.isDefault.collectAsStateWithLifecycle()
    val sync by mainViewModel.syncProgress.collectAsStateWithLifecycle()
    val crashPending by mainViewModel.crashPending.collectAsStateWithLifecycle()

    val listState = rememberLazyListState()
    // نرجّع المستخدم لمكانه عند العودة من محادثة، ولا نحفظ الموضع قبل ذلك وإلا يُمحى الهدف
    // بالموضع المقصوص على أول صفحة لحظة العودة (تصل الصفحات المخزّنة تِباعاً).
    var restored by rememberSaveable { mutableStateOf(vm.scrollIndex == 0) }
    LaunchedEffect(Unit) {
        val target = vm.scrollIndex
        if (target > 0) {
            withTimeoutOrNull(SCROLL_RESTORE_MS) {
                snapshotFlow { pagingItems.loadState.refresh to pagingItems.itemCount }
                    .first { (state, count) -> state !is LoadState.Loading && count > target }
            }
            val count = pagingItems.itemCount
            if (count > 0) listState.scrollToItem(target.coerceAtMost(count - 1), vm.scrollOffset)
        }
        restored = true
    }
    LaunchedEffect(restored) {
        if (!restored) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }.collect { (i, o) ->
            if (pagingItems.itemCount > 0) {
                vm.scrollIndex = i
                vm.scrollOffset = o
            }
        }
    }
    val reselect = LocalTabReselect.current
    LaunchedEffect(reselect) {
        reselect?.collect { if (it == Routes.INBOX) listState.animateScrollToItem(0) }
    }
    val expandedFab by remember { derivedStateOf { listState.firstVisibleItemIndex < 2 } }
    val snackbar = remember { SnackbarHostState() }
    val haptic = rememberHaptics()
    val scope = rememberCoroutineScope()
    val requestDefault = rememberDefaultSmsRequest { mainViewModel.onPermissionsChanged() }
    val archivedMsg = stringResource(R.string.archived_done)
    val deletedMsg = stringResource(R.string.deleted_done)
    val undo = stringResource(R.string.undo)
    val searchFilters by vm.searchFilters.collectAsStateWithLifecycle()
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    val textSearch = query.isNotBlank()
    val searching = textSearch || searchFilters.active
    val entrance = rememberEntrance()
    // Only the first read counts as loading: a later refresh of an empty list keeps its empty state.
    var firstRead by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        snapshotFlow { pagingItems.loadState.refresh }.first { it !is LoadState.Loading }
        firstRead = true
    }
    val loading by remember { derivedStateOf { pagingItems.itemCount == 0 && (!firstRead || sync.running) } }
    val skeleton = rememberSkeletonVisible(loading && !searching)
    val readAllDone = stringResource(R.string.unread_all_done)

    // The "Unread" shortcut on the home screen opens the inbox straight on this view.
    LaunchedEffect(openUnread) {
        if (openUnread) {
            vm.setUnreadOnly(true)
            mainViewModel.consumeOpenUnread()
        }
    }
    // Back leaves the unread view first, then the app.
    androidx.activity.compose.BackHandler(enabled = unreadOnly && selection.isEmpty()) { vm.setUnreadOnly(false) }

    val context = LocalContext.current
    var pendingCall by remember { mutableStateOf<String?>(null) }
    val callPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        pendingCall?.let { placeCall(context, it, ok) }
        pendingCall = null
    }
    val noCallMsg = stringResource(R.string.swipe_call_none)

    fun call(c: ConversationEntity) {
        val number = PhoneUtils.splitAddresses(c.addresses).firstOrNull()?.trim()
            ?.takeIf { PhoneUtils.isPhoneNumber(it) }?.let(PhoneUtils::normalizeDigits)
        if (number == null) {
            scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(noCallMsg) }
            return
        }
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.CALL_PHONE) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) placeCall(context, number, true)
        else {
            pendingCall = number
            callPermission.launch(android.Manifest.permission.CALL_PHONE)
        }
    }

    fun onSwipe(action: SwipeAction, c: ConversationEntity) {
        if (action == SwipeAction.CALL) { call(c); return }
        if (action == SwipeAction.DELETE && !settings.recycleBin) { confirmDelete = listOf(c.threadId); return }
        vm.swipe(action, c)
        val msg = when (action) {
            SwipeAction.ARCHIVE -> archivedMsg
            SwipeAction.DELETE -> deletedMsg
            else -> null
        } ?: return
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar(msg, undo, duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) {
                if (action == SwipeAction.ARCHIVE) vm.undoArchive(c.threadId) else vm.undoDelete(listOf(c.threadId))
            }
        }
    }

    fun deleteSelected() {
        val ids = selection.toList()
        if (!settings.recycleBin) { confirmDelete = ids; return }
        vm.deleteSelected()
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar(deletedMsg, undo, duration = SnackbarDuration.Long)
            if (r == SnackbarResult.ActionPerformed) vm.undoDelete(ids)
        }
    }

    Scaffold(
        containerColor = barColor(),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (selection.isEmpty()) {
                SearchField(
                    value = query,
                    filtersActive = searchFilters.active,
                    onFilters = {
                        filtersOpen = !filtersOpen
                        scope.launch { listState.scrollToItem(0) }
                    },
                    onChange = {
                        vm.query.value = it
                        if (it.isBlank()) vm.hitThread.value = -1L
                        scope.launch { listState.scrollToItem(0) }
                    },
                ) { InboxMenu(openArchive, openBin, openSettings, openStarred) }
            } else {
                // The buttons follow what is selected: all pinned → "unpin", all muted → "unmute".
                val chosen = pagingItems.itemSnapshotList.items.filter { it.threadId in selection }
                val allPinned = chosen.isNotEmpty() && chosen.all { it.pinned }
                val allMuted = chosen.isNotEmpty() && chosen.all { it.muted }
                val allRead = chosen.isNotEmpty() && chosen.all { it.unreadCount == 0 }
                SelectionTopBar(
                    count = selection.size,
                    allPinned = allPinned,
                    allMuted = allMuted,
                    allRead = allRead,
                    onClose = vm::clearSelection,
                    onPin = { vm.pinSelected(!allPinned) },
                    onMute = { vm.muteSelected(!allMuted) },
                    onArchive = vm::archiveSelected,
                    onRead = { if (allRead) vm.unreadSelected() else vm.readSelected() },
                    onDelete = ::deleteSelected,
                    onBlock = { confirmBlock = true },
                    onCopyNumber = chosen.singleOrNull()?.let { c ->
                        { NotificationActionReceiver.copyText(context, PhoneUtils.localJoined(c.addresses)); vm.clearSelection() }
                    },
                )
            }
        },
        floatingActionButton = {
            if (selection.isEmpty()) {
                val press = rememberPress()
                ExtendedFloatingActionButton(
                    onClick = newMessage,
                    interactionSource = press,
                    expanded = expandedFab,
                    icon = { Icon(BIcons.Edit, contentDescription = null) },
                    text = { Text(stringResource(R.string.new_message)) },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(BarqShape.M),
                    modifier = Modifier.padding(bottom = LocalBottomBarInset.current).pressScale(press),
                )
            }
        },
    ) { padding ->
        CompositionLocalProvider(LocalEntrance provides entrance) {
        LazyColumn(
            state = listState,
            modifier = Modifier.contentSheet(padding),
            contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
        ) {
            // عنصر ثابت أول القائمة: بدونه تُدرَج الشرائح فوق الظاهر فلا تُرى
            item(key = "top", contentType = "top") { Spacer(Modifier.height(1.dp)) }
            // المدة والشخص يخصّان الرسائل، فتختفي المحادثات المطابقة بالاسم عند اختيار أحدهما
            val narrowed = searchFilters.period != SearchPeriod.ANY || allHits.any { it.threadId == hitThread }
            val convCount = if (searching && (!textSearch || narrowed)) 0 else pagingItems.itemCount
            if (!isDefault) {
                item(key = "default", contentType = "card") {
                    InfoCard(
                        icon = BIcons.Sms,
                        text = stringResource(R.string.not_default_banner),
                        action = stringResource(R.string.make_default),
                        onAction = requestDefault,
                    )
                }
            }
            // Crashes are for the developer only: normal users never see a crash card.
            if (crashPending && settings.devMode) {
                item(key = "crash", contentType = "card") {
                    InfoCard(
                        icon = BIcons.Bug,
                        text = stringResource(R.string.crash_banner),
                        action = stringResource(R.string.show),
                        onAction = {
                            mainViewModel.dismissCrash()
                            openCrashLog()
                        },
                    )
                }
            }
            // نصّ مع مدة فقط: يكفي الشريط السريع؛ بقية الفلاتر تفتح الشريط الكامل
            val quickOnly = textSearch && !filtersOpen && !searchFilters.copy(period = SearchPeriod.ANY).active
            if (filtersOpen || (searchFilters.active && !quickOnly)) {
                item(key = "search_filters", contentType = "chips") {
                    SearchFilterChips(searchFilters) { vm.searchFilters.value = it; scope.launch { listState.scrollToItem(0) } }
                }
            }
            if (textSearch && (allHits.isNotEmpty() || searchFilters.period != SearchPeriod.ANY)) {
                item(key = "search_quick", contentType = "chips") {
                    SearchQuickBar(
                        hits = allHits,
                        showPeriod = quickOnly,
                        period = searchFilters.period,
                        person = hitThread,
                        onPeriod = { vm.searchFilters.value = searchFilters.copy(period = it) },
                        onPerson = { vm.hitThread.value = it },
                    )
                }
            }
            if (!searching) {
                item(key = "chips", contentType = "chips") {
                    FilterChips(
                        selected = filter,
                        onSelect = { vm.filter.value = it; scope.launch { listState.scrollToItem(0) } },
                        unreadOnly = unreadOnly,
                        unreadCount = unread.conversations,
                        onUnread = { vm.setUnreadOnly(!unreadOnly); scope.launch { listState.scrollToItem(0) } },
                        failedCount = failedCount,
                        onFailed = openFailed,
                    )
                }
                if (unreadOnly) {
                    item(key = "unread_head", contentType = "card") {
                        UnreadHeader(unread, onMarkAll = { confirmReadAll = true })
                    }
                }
            }
            bulk?.let { b ->
                item(key = "bulk", contentType = "card") {
                    BulkCard(
                        ui = b,
                        onPause = { vm.pauseBulk(b.batchId) },
                        onResume = vm::resumeBulk,
                        onCancel = { vm.cancelBulk(b.batchId) },
                        onResend = { vm.resendFailed(b.batchId) },
                        onClose = { vm.dismissBulk() },
                        onDetails = { openBatch(b.batchId) },
                        onLimit = openSendLimit,
                    )
                }
            }
            gateway?.let { g ->
                if (!searching) {
                    item(key = "gateway", contentType = "card") {
                        BulkCard(
                            ui = g,
                            gateway = true,
                            onPause = { vm.pauseBulk(g.batchId) },
                            onResume = vm::resumeBulk,
                            onCancel = { vm.cancelBulk(g.batchId) },
                            onResend = { vm.resendFailed(g.batchId) },
                            onClose = { vm.dismissGateway() },
                            onDetails = { openBatch(g.batchId) },
                            onLimit = openSendLimit,
                        )
                    }
                }
            }
            external?.let { e ->
                if (!searching) {
                    item(key = "external", contentType = "card") {
                        ExternalCard(
                            ui = e,
                            onDetails = { openExternal(e.since) },
                            onResend = { vm.resendExternal(e.since) },
                            onClose = { vm.dismissExternal() },
                            onLimit = openSendLimit,
                        )
                    }
                }
            }
            item(key = "otp", contentType = "card") {
                AnimatedVisibility(
                    visible = otp != null && filter == null && !searching,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    otp?.let { m -> OtpCard(m, onCopied = { vm.onOtpCopied(m) }) { vm.dismissOtp(m.id) } }
                }
            }
            if (sync.running && sync.imported > 0) {
                item(key = "sync", contentType = "text") {
                    Text(
                        stringResource(R.string.importing, sync.imported),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }
            if (searching && convCount > 0) {
                item(key = "h_conv", contentType = "header") { ListHeader(stringResource(R.string.search_conversations)) }
            }
            if (skeleton) {
                item(key = "skeleton", contentType = "skeleton") { ListSkeleton(SKELETON_ROWS) }
            }
            items(
                count = if (skeleton) 0 else convCount,
                key = pagingItems.itemKey { it.threadId },
                contentType = pagingItems.itemContentType { "conversation" },
            ) { index ->
                val c = pagingItems[index] ?: return@items
                Box(Modifier.entrance()) {
                    SwipeableRow(
                        conversation = c,
                        settings = settings,
                        enabled = selection.isEmpty() && !searching,
                        onSwipe = ::onSwipe,
                    ) {
                        ConversationRow(
                            conversation = c,
                            settings = settings,
                            selected = c.threadId in selection,
                            onClick = {
                                if (selection.isNotEmpty()) {
                                    vm.toggleSelection(c.threadId)
                                } else {
                                    openThread(c.threadId)
                                }
                            },
                            onLongClick = { vm.toggleSelection(c.threadId) },
                            onAvatarClick = if (selection.isEmpty()) ({ openContact(c.threadId) }) else null,
                            onPressStart = { if (selection.isEmpty()) vm.warm(c.threadId) },
                            // بطاقة الرمز فوق القائمة تكفي لهذه المحادثة ما دامت ظاهرة
                            onCopyCode = if (selection.isEmpty() && (otp?.threadId != c.threadId || filter != null || searching)) ({ code ->
                                NotificationActionReceiver.copyToClipboard(context, code)
                                haptic.confirm()
                                vm.onCodeCopied(c.threadId)
                            }) else null,
                            divider = index < pagingItems.itemCount - 1,
                        )
                    }
                }
            }
            if (searching && hits.isNotEmpty()) {
                item(key = "h_msg", contentType = "header") {
                    ListHeader(stringResource(if (allHits.size >= HITS_LIMIT) R.string.search_messages_latest else R.string.search_messages, hits.size))
                }
                items(hits, key = { "hit_${it.id}" }, contentType = { "hit" }) { hit ->
                    SearchHitRow(hit, query, settings) { openThreadAt(hit.threadId, hit.id, query) }
                }
            }
            if (convCount == 0 && (searching || (!loading && !skeleton)) && (!searching || hits.isEmpty())) {
                item(key = "empty", contentType = "empty") {
                    if (unreadOnly && !searching) UnreadEmptyState() else EmptyState(searching || filter != null)
                }
            }
            if (filter == null && spamCount > 0 && !searching && !unreadOnly) {
                item(key = "spam", contentType = "card") {
                    InfoCard(
                        icon = BIcons.Shield,
                        text = pluralText(R.plurals.spam_banner, spamCount, spamCount),
                        action = stringResource(R.string.show),
                        onAction = { vm.filter.value = Category.SPAM },
                    )
                }
            }
        }
        }
    }

    confirmDelete?.let { ids ->
        ConfirmDialog(
            text = stringResource(R.string.confirm_delete_forever),
            onConfirm = { confirmDelete = null; vm.clearSelection(); vm.delete(ids) },
            onDismiss = { confirmDelete = null },
        )
    }
    if (confirmBlock) {
        ConfirmDialog(
            text = stringResource(if (settings.recycleBin) R.string.confirm_block_selected else R.string.confirm_block_selected_forever),
            confirm = stringResource(R.string.block),
            onConfirm = { confirmBlock = false; vm.blockSelected() },
            onDismiss = { confirmBlock = false },
        )
    }
    if (confirmReadAll) {
        AlertDialog(
            onDismissRequest = { confirmReadAll = false },
            icon = { Icon(BIcons.CheckDouble, null) },
            title = { Text(stringResource(R.string.unread_all_title)) },
            text = { Text(stringResource(R.string.unread_all_text, unread.messages, unread.conversations)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmReadAll = false
                    vm.markAllRead { n ->
                        if (n > 0) scope.launch {
                            snackbar.currentSnackbarData?.dismiss()
                            snackbar.showSnackbar(String.format(readAllDone, n), duration = SnackbarDuration.Short)
                        }
                    }
                }) { Text(stringResource(R.string.unread_all_yes)) }
            },
            dismissButton = { TextButton(onClick = { confirmReadAll = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** Top of the unread view: how much is waiting, and "mark all as read". */
@Composable
private fun UnreadHeader(summary: dev.saged.barq.data.db.UnreadSummary, onMarkAll: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(BarqShape.L))
            .background(scheme.primaryContainer)
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(BarqShape.S))
                .background(scheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(BIcons.ChatUnread, null, tint = scheme.onPrimary, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                if (summary.conversations == 0) stringResource(R.string.unread_none_short)
                else stringResource(R.string.unread_head, summary.messages, summary.conversations),
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onPrimaryContainer,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                stringResource(R.string.unread_head_hint),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onPrimaryContainer.copy(alpha = 0.75f),
            )
        }
        if (summary.conversations > 0) {
            TextButton(onClick = onMarkAll) {
                Icon(BIcons.CheckDouble, null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.unread_all_action), modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

/** Nothing unread: a calm "all caught up" instead of the usual empty inbox. */
@Composable
private fun UnreadEmptyState() {
    EmptyScene(BIcons.CheckDouble, stringResource(R.string.unread_empty_title), stringResource(R.string.unread_empty_text))
}

@Composable
private fun InboxMenu(
    openArchive: () -> Unit,
    openBin: () -> Unit,
    openSettings: () -> Unit,
    openStarred: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menu = true }) {
            Icon(BIcons.More, contentDescription = stringResource(R.string.more))
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.starred_title)) },
                leadingIcon = { Icon(BIcons.Star, null) },
                onClick = { menu = false; openStarred() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.archive)) },
                leadingIcon = { Icon(BIcons.Archive, null) },
                onClick = { menu = false; openArchive() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.recycle_bin)) },
                leadingIcon = { Icon(BIcons.Trash, null) },
                onClick = { menu = false; openBin() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.settings)) },
                leadingIcon = { Icon(BIcons.Settings, null) },
                onClick = { menu = false; openSettings() },
            )
        }
    }
}

@Composable
private fun SelectionTopBar(
    count: Int,
    allPinned: Boolean,
    allMuted: Boolean,
    onClose: () -> Unit,
    onPin: () -> Unit,
    onMute: () -> Unit,
    onArchive: () -> Unit,
    allRead: Boolean,
    onRead: () -> Unit,
    onDelete: () -> Unit,
    onBlock: () -> Unit,
    onCopyNumber: (() -> Unit)?,
) {
    var menu by remember { mutableStateOf(false) }
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onClose) { Icon(BIcons.Close, stringResource(R.string.cancel)) }
        },
        title = { Text(localDigits(count)) },
        actions = {
            IconButton(onClick = onPin) {
                Icon(BIcons.Pin, stringResource(if (allPinned) R.string.unpin else R.string.pin))
            }
            IconButton(onClick = onArchive) { Icon(BIcons.Archive, stringResource(R.string.archive)) }
            IconButton(onClick = onDelete) { Icon(BIcons.Trash, stringResource(R.string.delete)) }
            Box {
                IconButton(onClick = { menu = true }) { Icon(BIcons.More, stringResource(R.string.more)) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(if (allPinned) R.string.unpin else R.string.pin)) },
                        leadingIcon = { Icon(BIcons.Pin, null) },
                        onClick = { menu = false; onPin() },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(if (allRead) R.string.mark_unread else R.string.mark_read)) },
                        leadingIcon = {
                            Icon(if (allRead) BIcons.MailUnread else BIcons.CheckDouble, null)
                        },
                        onClick = { menu = false; onRead() },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(if (allMuted) R.string.unmute else R.string.mute)) },
                        leadingIcon = {
                            Icon(if (allMuted) BIcons.Bell else BIcons.BellOff, null)
                        },
                        onClick = { menu = false; onMute() },
                    )
                    onCopyNumber?.let { copy ->
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.copy_number)) },
                            leadingIcon = { Icon(BIcons.Copy, null) },
                            onClick = { menu = false; copy() },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.block)) },
                        leadingIcon = { Icon(BIcons.Block, null) },
                        onClick = { menu = false; onBlock() },
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = barColor()),
    )
}

@Composable
internal fun SearchField(
    value: String,
    filtersActive: Boolean,
    onFilters: () -> Unit,
    onChange: (String) -> Unit,
    menu: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .background(barColor())
            .windowInsetsPadding(TopAppBarDefaults.windowInsets)
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .heightIn(min = 56.dp)
            .clip(CircleShape)
            .background(scheme.background)
            .padding(start = 18.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(BIcons.Search, contentDescription = null, tint = scheme.onSurfaceVariant)
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(stringResource(R.string.search_hint), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface, textDirection = TextDirection.Content),
                cursorBrush = SolidColor(scheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                BIcons.Close, contentDescription = stringResource(R.string.clear),
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(BarqShape.S)).clickable { onChange("") },
            )
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(BarqShape.L))
                .background(if (filtersActive) scheme.primaryContainer else Color.Transparent)
                .clickable(onClick = onFilters),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                BIcons.Tune,
                contentDescription = stringResource(R.string.sf_filters),
                tint = if (filtersActive) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            )
        }
        menu()
    }
}

/** Above the results: when (today, week, month) and who (the people the results came from). */
@Composable
internal fun SearchQuickBar(
    hits: List<SearchHit>,
    showPeriod: Boolean,
    period: SearchPeriod,
    person: Long,
    onPeriod: (SearchPeriod) -> Unit,
    onPerson: (Long) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val people = remember(hits) {
        hits.groupBy { it.threadId }.entries
            .sortedByDescending { it.value.size }
            .take(8)
            .map { Triple(it.key, it.value.first().displayName, it.value.size) }
    }
    val haptic = rememberHaptics()
    @Composable
    fun chip(selected: Boolean, label: String, onClick: () -> Unit) {
        FilterChip(
            selected = selected,
            onClick = { haptic.tick(); onClick() },
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            shape = RoundedCornerShape(BarqShape.S),
            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = scheme.secondaryContainer),
            modifier = Modifier.widthIn(max = 200.dp),
        )
    }
    if (!showPeriod && people.size < 2) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showPeriod) {
            listOf(SearchPeriod.TODAY to R.string.sf_today, SearchPeriod.WEEK to R.string.sf_week, SearchPeriod.MONTH to R.string.sf_month)
                .forEach { (p, label) -> chip(period == p, stringResource(label)) { onPeriod(if (period == p) SearchPeriod.ANY else p) } }
        }
        if (people.size >= 2) {
            if (showPeriod) Box(Modifier.padding(horizontal = 2.dp).size(width = 1.dp, height = 22.dp).background(scheme.outlineVariant))
            people.forEach { (thread, name, n) ->
                chip(person == thread, "$name \u2066${localDigits(n)}\u2069") { onPerson(if (person == thread) -1L else thread) }
            }
        }
    }
}

@Composable
private fun SearchFilterChips(filters: SearchFilters, onChange: (SearchFilters) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    @Composable
    fun chip(selected: Boolean, label: Int, onClick: () -> Unit) {
        FilterChip(
            selected = selected,
            onClick = onClick,
            label = { Text(stringResource(label)) },
            shape = RoundedCornerShape(BarqShape.S),
            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = scheme.secondaryContainer),
        )
    }
    @Composable
    fun divider() = Box(Modifier.padding(horizontal = 2.dp).size(width = 1.dp, height = 22.dp).background(scheme.outlineVariant))
    fun period(p: SearchPeriod) = onChange(filters.copy(period = if (filters.period == p) SearchPeriod.ANY else p))
    fun direction(d: SearchDirection) = onChange(filters.copy(direction = if (filters.direction == d) SearchDirection.ANY else d))
    fun has(h: SearchHas) = onChange(filters.copy(has = if (h in filters.has) filters.has - h else filters.has + h))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        chip(filters.period == SearchPeriod.TODAY, R.string.sf_today) { period(SearchPeriod.TODAY) }
        chip(filters.period == SearchPeriod.WEEK, R.string.sf_week) { period(SearchPeriod.WEEK) }
        chip(filters.period == SearchPeriod.MONTH, R.string.sf_month) { period(SearchPeriod.MONTH) }
        divider()
        chip(filters.direction == SearchDirection.RECEIVED, R.string.sf_received) { direction(SearchDirection.RECEIVED) }
        chip(filters.direction == SearchDirection.SENT, R.string.sf_sent) { direction(SearchDirection.SENT) }
        divider()
        chip(SearchHas.LINK in filters.has, R.string.sf_link) { has(SearchHas.LINK) }
        chip(SearchHas.AMOUNT in filters.has, R.string.sf_amount) { has(SearchHas.AMOUNT) }
        chip(SearchHas.CODE in filters.has, R.string.sf_code) { has(SearchHas.CODE) }
        if (filters.active) {
            divider()
            TextButton(onClick = { onChange(SearchFilters()) }) { Text(stringResource(R.string.clear)) }
        }
    }
}

@Composable
private fun ListHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp),
    )
}

@Composable
internal fun FilterChips(
    selected: Category?,
    onSelect: (Category?) -> Unit,
    unreadOnly: Boolean,
    unreadCount: Int,
    onUnread: () -> Unit,
    failedCount: Int,
    onFailed: () -> Unit,
) {
    val options = listOf(Category.PERSONAL, Category.OTP, Category.BANK, Category.OFFERS, Category.SPAM)
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryChip(selected == null, stringResource(R.string.all)) { onSelect(null) }
        // "Unread" is a switch on top of the categories: unread bank messages, unread offers…
        FilterChip(
            selected = unreadOnly,
            onClick = onUnread,
            label = { Text(stringResource(R.string.unread_filter)) },
            trailingIcon = if (unreadCount > 0) {
                {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (unreadOnly) scheme.onPrimary else scheme.primary)
                            .padding(horizontal = 7.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedNumber(
                            unreadCount,
                            text = { if (it > 999) localDigits(999) + "+" else localDigits(it) },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (unreadOnly) scheme.primary else scheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            } else null,
            shape = CircleShape,
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = scheme.primary,
                selectedLabelColor = scheme.onPrimary,
                selectedLeadingIconColor = scheme.onPrimary,
                selectedTrailingIconColor = scheme.onPrimary,
            ),
        )
        if (failedCount > 0) {
            FilterChip(
                selected = false,
                onClick = onFailed,
                label = {
                    Row {
                        Text(stringResource(R.string.failed_filter) + " · ")
                        AnimatedNumber(failedCount)
                    }
                },
                leadingIcon = {
                    Icon(BIcons.AlertFilled, contentDescription = null, modifier = Modifier.size(16.dp), tint = scheme.error)
                },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = scheme.errorContainer.copy(alpha = 0.5f),
                    labelColor = scheme.onErrorContainer,
                ),
            )
        }
        options.forEach { cat -> CategoryChip(cat == selected, cat.label()) { onSelect(cat) } }
    }
}

@Composable
private fun CategoryChip(selected: Boolean, label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = scheme.primaryContainer,
            selectedLabelColor = scheme.onPrimaryContainer,
        ),
    )
}

@Composable
private fun OtpCard(message: MessageEntity, onCopied: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var copied by remember(message.id) { mutableStateOf(false) }
    val buttonColor by animateColorAsState(if (copied) scheme.tertiary else scheme.primary, label = "copy")
    val sender = rememberContactName(message.address)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(BarqShape.L))
            .background(scheme.primaryContainer)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(BIcons.ShieldCheck, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
            Text(
                stringResource(R.string.new_code_from, sender),
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                BIcons.Close, stringResource(R.string.dismiss), tint = scheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp).clip(RoundedCornerShape(BarqShape.S)).clickable(onClick = onDismiss),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = message.otp.orEmpty().chunked(3).joinToString(" "),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
                color = scheme.onPrimaryContainer,
                style = MaterialTheme.typography.headlineLarge.copy(textDirection = TextDirection.Ltr),
                modifier = Modifier.weight(1f),
            )
            val press = rememberPress()
            Button(
                interactionSource = press,
                onClick = {
                    NotificationActionReceiver.copyToClipboard(context, message.otp.orEmpty())
                    copied = true
                    onCopied()
                },
                shape = RoundedCornerShape(BarqShape.L),
                colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
                modifier = Modifier.heightIn(min = 44.dp).pressScale(press),
            ) {
                Icon(if (copied) BIcons.Check else BIcons.Copy, null, Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(if (copied) R.string.copied else R.string.copy))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(BIcons.Clock, null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(15.dp))
            Text(
                stringResource(R.string.code_card_hint),
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onPrimaryContainer,
            )
        }
    }
}

/** Live card for the last bulk send: progress, pause / resume, cancel, resend failed. */
@Composable
private fun BulkCard(
    ui: BulkUi,
    gateway: Boolean = false,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onResend: () -> Unit,
    onClose: () -> Unit,
    onDetails: () -> Unit,
    onLimit: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val c = ui.counts
    val finished = c.finished && !ui.preparing
    val progress by animateFloatAsState(
        if (c.total == 0) 0f else c.done.toFloat() / c.total, MotionSpecs.soft(), label = "bulk",
    )
    // One touch when the user's whole send has gone out; never per message, never for the gateway.
    val haptics = rememberHaptics()
    var watched by rememberSaveable(ui.batchId) { mutableStateOf(false) }
    LaunchedEffect(finished) {
        if (!finished) watched = true
        else if (watched) {
            watched = false
            if (!gateway && c.sent > 0 && c.failed == 0) haptics.confirm()
        }
    }
    val title = when {
        ui.preparing || c.total == 0 -> stringResource(R.string.bulk_preparing)
        finished -> stringResource(R.string.bulk_done_title)
        ui.paused -> stringResource(R.string.bulk_paused_title, c.done, c.total)
        else -> stringResource(R.string.bulk_sending_title, c.done, c.total)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(BarqShape.L))
            .background(scheme.surfaceContainer)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(BarqShape.S)).background(scheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (gateway) BIcons.Wifi else BIcons.Send, null,
                    tint = scheme.onPrimaryContainer, modifier = Modifier.size(18.dp),
                )
            }
            if (gateway) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.gateway_card_title), style = MaterialTheme.typography.titleSmall)
                    Text(title, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                }
            } else {
                Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            }
            if (!finished && !ui.preparing && c.total > 0) {
                AnimatedNumber(
                    c.done * 100 / c.total,
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.primary,
                    fontWeight = FontWeight.Bold,
                    text = { "\u2066$it%\u2069" },
                )
            }
            if (finished) {
                Icon(
                    BIcons.Close, stringResource(R.string.dismiss), tint = scheme.onSurfaceVariant,
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onClose).minimumInteractiveComponentSize().size(20.dp),
                )
            }
        }
        if (ui.preparing || c.total == 0) {
            // ui-audit-ok: تحضير الدفعة قبل معرفة عددها
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(BarqShape.XXS)))
        } else {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(BarqShape.XXS)),
                color = if (c.failed > 0 && finished) scheme.error else scheme.primary,
            )
            Text(
                stringResource(R.string.bulk_counts, c.sent, c.failed, c.pending) +
                    (if (c.delivered > 0) " · " + stringResource(R.string.bulk_delivered, c.delivered) else "") +
                    (if (c.retrying > 0) " · " + stringResource(R.string.bulk_retrying, c.retrying) else ""),
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
            if (!finished && (ui.stalled || ui.waitingLimit)) {
                LimitHint(stalled = ui.stalled, onLimit = onLimit)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            when {
                finished && c.failed > 0 -> FilledTonalButton(onClick = onResend) {
                    Text(stringResource(R.string.bulk_resend_failed))
                }
                !finished && !ui.preparing && c.total > 0 -> {
                    FilledTonalButton(onClick = if (ui.paused) onResume else onPause) {
                        Text(stringResource(if (ui.paused) R.string.bulk_resume else R.string.bulk_pause))
                    }
                    TextButton(onClick = onCancel) {
                        Text(stringResource(R.string.bulk_cancel), color = scheme.error)
                    }
                }
            }
            if (c.total > 0) {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDetails) { Text(stringResource(R.string.bulk_details)) }
            }
        }
    }
}

/** Why a bulk send is slow right now, with a shortcut to raise Android's limit. */
@Composable
private fun LimitHint(stalled: Boolean, onLimit: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BarqShape.S))
            .background(scheme.tertiaryContainer)
            .clickable(onClick = onLimit)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(BIcons.Gauge, null, tint = scheme.onTertiaryContainer, modifier = Modifier.size(18.dp))
        Text(
            stringResource(if (stalled) R.string.bulk_stalled else R.string.bulk_waiting_limit),
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onTertiaryContainer,
            modifier = Modifier.weight(1f),
        )
        Text(stringResource(R.string.send_limit_short), style = MaterialTheme.typography.labelLarge, color = scheme.onTertiaryContainer)
    }
}

/** Live card for messages another app sent (a gateway, a bot…): what went out, what failed. */
@Composable
private fun ExternalCard(
    ui: ExternalUi,
    onDetails: () -> Unit,
    onResend: () -> Unit,
    onClose: () -> Unit,
    onLimit: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val c = ui.counts
    val sending = c.pending > 0
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(BarqShape.L))
            .background(scheme.surfaceContainer)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(BarqShape.S)).background(scheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(BIcons.Chats, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.external_title), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(if (sending) R.string.external_sending else R.string.external_done, c.done, c.total),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
            if (!sending) {
                Icon(
                    BIcons.Close, stringResource(R.string.dismiss), tint = scheme.onSurfaceVariant,
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onClose).minimumInteractiveComponentSize().size(20.dp),
                )
            }
        }
        LinearProgressIndicator(
            progress = { if (c.total == 0) 0f else c.done.toFloat() / c.total },
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(BarqShape.XXS)),
            color = if (c.failed > 0 && !sending) scheme.error else scheme.secondary,
        )
        Text(
            stringResource(R.string.bulk_counts, c.sent, c.failed, c.pending) +
                (if (c.delivered > 0) " · " + stringResource(R.string.bulk_delivered, c.delivered) else ""),
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
        )
        if (c.failed > 0 && c.errorHintLimit()) LimitHint(stalled = false, onLimit = onLimit)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (c.failed > 0 && !sending) {
                FilledTonalButton(onClick = onResend) { Text(stringResource(R.string.external_resend)) }
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onDetails) { Text(stringResource(R.string.bulk_details)) }
        }
    }
}

/** Many failures from another app usually mean Android's limit stopped it. */
private fun BatchCounts.errorHintLimit(): Boolean = failed >= 10

/** One message found by search: who, the matching words highlighted, and when. */
@Composable
private fun SearchHitRow(hit: SearchHit, query: String, settings: AppSettings, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val yesterday = stringResource(R.string.yesterday)
    val highlight = scheme.primary
    val snippet = remember(hit.body, query, highlight) { highlightSnippet(hit.body, query, highlight) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Avatar(hit.displayName, hit.addresses, hit.threadId, hit.category, size = 44.dp)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    hit.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    TimeFormat.short(hit.date, settings, yesterday),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Text(
                snippet,
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                color = scheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A short piece of [body] around the first match, with every searched word in bold color. */
private fun highlightSnippet(body: String, query: String, color: Color): AnnotatedString {
    val terms = TextNorm.highlightTerms(query).filter { it.isNotBlank() }
    val folded = TextNorm.fold1to1(body)
    val first = terms.mapNotNull { t -> folded.indexOf(t).takeIf { it >= 0 } }.minOrNull() ?: 0
    val start = (first - 40).coerceAtLeast(0)
    val text = body.substring(start).replace('\n', ' ')
    val foldedPart = folded.substring(start).replace('\n', ' ')
    return buildAnnotatedString {
        if (start > 0) append("…")
        val offset = length
        append(text)
        terms.forEach { t ->
            var i = foldedPart.indexOf(t)
            while (i >= 0) {
                addStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold, background = color.copy(alpha = 0.14f)), offset + i, offset + i + t.length)
                i = foldedPart.indexOf(t, i + t.length)
            }
        }
    }
}

@Composable
fun InfoCard(icon: ImageVector, text: String, action: String, onAction: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(BarqShape.M))
            .background(scheme.surfaceContainer)
            .clickable(onClick = onAction)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(action, style = MaterialTheme.typography.labelLarge, color = scheme.primary)
    }
}

@Composable
private fun EmptyState(filtered: Boolean) {
    if (filtered) EmptyScene(BIcons.Search, stringResource(R.string.empty_filtered), stringResource(R.string.empty_filtered_text))
    else EmptyScene(BIcons.Sms, stringResource(R.string.empty_inbox), stringResource(R.string.empty_inbox_text))
}

private const val SKELETON_ROWS = 7

/** اتصال مباشر إن مُنح الإذن، وإلا يفتح الطالب والرقم جاهز. */
private fun placeCall(context: android.content.Context, number: String, granted: Boolean) {
    val uri = android.net.Uri.fromParts("tel", number, null)
    val direct = granted && runCatching {
        context.startActivity(android.content.Intent(android.content.Intent.ACTION_CALL, uri).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess
    if (!direct) runCatching {
        context.startActivity(android.content.Intent(android.content.Intent.ACTION_DIAL, uri).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** نسبة السحب من عرض الصف اللازمة لتنفيذ الإجراء: لمسة خفيفة أو سحبة سريعة قصيرة لا تنفّذ. */
private const val SWIPE_COMMIT = 0.45f

/**
 * Swipe actions configured in settings. In RTL "start" is the right edge.
 *
 * The state is a plain `remember` (not saved): when a row comes back after "Undo", it always
 * starts closed — no stuck coloured strip. Actions that keep the row (pin, mute, read) spring back.
 */
@Composable
fun SwipeableRow(
    conversation: ConversationEntity,
    settings: AppSettings,
    enabled: Boolean,
    onSwipe: (SwipeAction, ConversationEntity) -> Unit,
    content: @Composable () -> Unit,
) {
    val startAction = settings.swipeStart
    val endAction = settings.swipeEnd
    val density = LocalDensity.current
    val currentOnSwipe by rememberUpdatedState(onSwipe)
    val currentConversation by rememberUpdatedState(conversation)
    val binOn by rememberUpdatedState(settings.recycleBin)
    var widthPx by remember { mutableFloatStateOf(0f) }
    val holder = remember(conversation.threadId) { arrayOfNulls<SwipeToDismissBoxState>(1) }
    val state = remember(conversation.threadId, startAction, endAction, density) {
        SwipeToDismissBoxState(
            initialValue = SwipeToDismissBoxValue.Settled,
            density = density,
            confirmValueChange = { value ->
                val passed = value == SwipeToDismissBoxValue.Settled || runCatching {
                    abs(holder[0]!!.requireOffset()) >= widthPx * SWIPE_COMMIT
                }.getOrDefault(false)
                val action = if (!passed) SwipeAction.NONE else when (value) {
                    SwipeToDismissBoxValue.StartToEnd -> startAction
                    SwipeToDismissBoxValue.EndToStart -> endAction
                    SwipeToDismissBoxValue.Settled -> SwipeAction.NONE
                }
                if (action != SwipeAction.NONE) currentOnSwipe(action, currentConversation)
                // Only actions that remove the row from the list stay dismissed.
                action == SwipeAction.ARCHIVE || (action == SwipeAction.DELETE && binOn)
            },
            positionalThreshold = { it * SWIPE_COMMIT },
        ).also { holder[0] = it }
    }
    val haptic = rememberHaptics()
    LaunchedEffect(state, widthPx) {
        snapshotFlow { widthPx > 0f && runCatching { abs(state.requireOffset()) >= widthPx * SWIPE_COMMIT }.getOrDefault(false) }
            .distinctUntilChanged()
            .filter { it }
            .collect { haptic.confirm() }
    }
    SwipeToDismissBox(
        state = state,
        modifier = Modifier.onSizeChanged { widthPx = it.width.toFloat() },
        enableDismissFromStartToEnd = enabled && startAction != SwipeAction.NONE,
        enableDismissFromEndToStart = enabled && endAction != SwipeAction.NONE,
        backgroundContent = {
            val action = when (state.dismissDirection) {
                SwipeToDismissBoxValue.StartToEnd -> startAction
                SwipeToDismissBoxValue.EndToStart -> endAction
                SwipeToDismissBoxValue.Settled -> SwipeAction.NONE
            }
            SwipeBackground(
                action,
                alignStart = state.dismissDirection == SwipeToDismissBoxValue.StartToEnd,
                unread = conversation.unreadCount > 0,
            )
        },
    ) { content() }
}

@Composable
private fun SwipeBackground(action: SwipeAction, alignStart: Boolean, unread: Boolean) {
    val scheme = MaterialTheme.colorScheme
    if (action == SwipeAction.NONE) return
    val (bg, fg) = when (action) {
        SwipeAction.DELETE -> scheme.errorContainer to scheme.onErrorContainer
        SwipeAction.ARCHIVE -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        else -> scheme.primaryContainer to scheme.onPrimaryContainer
    }
    val icon = when (action) {
        SwipeAction.DELETE -> BIcons.Trash
        SwipeAction.ARCHIVE -> BIcons.Archive
        SwipeAction.READ -> if (unread) BIcons.MailRead else BIcons.MailUnread
        SwipeAction.PIN -> BIcons.Pin
        SwipeAction.MUTE -> BIcons.BellOff
        SwipeAction.CALL -> BIcons.Phone
        SwipeAction.NONE -> BIcons.Close
    }
    val label = when (action) {
        SwipeAction.DELETE -> stringResource(R.string.delete)
        SwipeAction.ARCHIVE -> stringResource(R.string.archive_action)
        SwipeAction.READ -> stringResource(if (unread) R.string.mark_read else R.string.mark_unread)
        SwipeAction.PIN -> stringResource(R.string.pin)
        SwipeAction.MUTE -> stringResource(R.string.mute)
        SwipeAction.CALL -> stringResource(R.string.swipe_call)
        SwipeAction.NONE -> ""
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(BarqShape.L))
            .background(bg)
            .padding(horizontal = 24.dp),
        contentAlignment = if (alignStart) Alignment.CenterStart else Alignment.CenterEnd,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = fg)
            Text(label, color = fg, style = MaterialTheme.typography.labelLarge)
        }
    }
}

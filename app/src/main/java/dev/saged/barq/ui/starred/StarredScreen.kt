package dev.saged.barq.ui.starred

import dev.saged.barq.ui.theme.BarqShape
import dev.saged.barq.ui.motion.rememberSkeletonVisible
import dev.saged.barq.ui.motion.rememberEntrance
import dev.saged.barq.ui.motion.pressable
import dev.saged.barq.ui.motion.entrance
import dev.saged.barq.ui.motion.LocalEntrance
import dev.saged.barq.ui.components.ListSkeleton
import dev.saged.barq.ui.components.EmptyScene
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import dev.saged.barq.ui.theme.islandColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.saged.barq.R
import dev.saged.barq.data.db.MessageDao
import dev.saged.barq.data.db.StarredMessage
import dev.saged.barq.data.settings.AppSettings
import dev.saged.barq.data.settings.SettingsRepository
import dev.saged.barq.ui.components.LocalBottomBarInset
import dev.saged.barq.ui.components.TimeFormat
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import dev.saged.barq.ui.icons.BIcons

@HiltViewModel
class StarredViewModel @Inject constructor(
    private val messages: MessageDao,
    settingsRepository: SettingsRepository,
) : ViewModel() {
    val starred = messages.observeStarred().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val settings = settingsRepository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    fun unstar(id: Long) = viewModelScope.launch { messages.setStarred(id, false) }
}

/** Every starred message in one place; a tap opens it in its conversation. */
@Composable
fun StarredScreen(onBack: () -> Unit, openAt: (Long, Long) -> Unit, vm: StarredViewModel = hiltViewModel()) {
    val list by vm.starred.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(BIcons.Back, stringResource(R.string.back)) } },
                title = { Text(stringResource(R.string.starred_title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.background, scrolledContainerColor = scheme.background),
                scrollBehavior = scroll,
            )
        },
    ) { padding ->
        val items = list
        if (rememberSkeletonVisible(items == null)) {
            ListSkeleton(rows = 5, modifier = Modifier.padding(padding).padding(top = 8.dp))
            return@Scaffold
        }
        if (items != null && items.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                EmptyScene(BIcons.Star, stringResource(R.string.starred_empty_title), stringResource(R.string.starred_empty))
            }
            return@Scaffold
        }
        CompositionLocalProvider(LocalEntrance provides rememberEntrance()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + LocalBottomBarInset.current),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items.orEmpty(), key = { it.message.id }) { s ->
                StarredRow(s, settings, Modifier.animateItem()) { openAt(s.message.threadId, s.message.id) }
            }
        }
        }
    }
}

@Composable
private fun StarredRow(s: StarredMessage, settings: AppSettings, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val m = s.message
    Column(
        modifier = modifier
            .entrance()
            .fillMaxWidth()
            .pressable(RoundedCornerShape(BarqShape.L), onClick = onOpen)
            .background(islandColor())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(BIcons.StarFilled, null, tint = scheme.primary, modifier = Modifier.size(16.dp))
            Text(
                s.displayName ?: m.address,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(TimeFormat.full(m.date, settings), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
        }
        Text(
            m.body,
            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
            maxLines = 6,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

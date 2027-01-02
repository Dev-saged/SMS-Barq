package dev.saged.barq.ui.settings

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.RowScope
import dev.saged.barq.ui.theme.barColor
import dev.saged.barq.ui.components.contentSheet
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.text.font.FontWeight
import dev.saged.barq.ui.motion.rememberPress
import dev.saged.barq.ui.motion.rememberEntrance
import dev.saged.barq.ui.motion.pressScale
import dev.saged.barq.ui.motion.entrance
import dev.saged.barq.ui.motion.SkeletonTiming
import dev.saged.barq.ui.motion.LocalEntrance
import kotlinx.coroutines.delay
import dev.saged.barq.ui.components.EmptyScene
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.LocalIndication
import dev.saged.barq.ui.theme.islandColor
import dev.saged.barq.ui.theme.BarqShape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.saged.barq.R
import dev.saged.barq.ui.icons.BIcons

@Composable
fun SettingsScaffold(
    title: String,
    onBack: () -> Unit,
    floating: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    /** Room left under the list (for a floating button); Settings ends on its about card instead. */
    bottomPadding: Dp = 96.dp,
    content: LazyListScope.() -> Unit,
) {
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        containerColor = barColor(),
        floatingActionButton = floating,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(BIcons.Back, stringResource(R.string.back)) }
                },
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = barColor(),
                    scrolledContainerColor = barColor(),
                ),
                scrollBehavior = scroll,
            )
        },
    ) { padding ->
        CompositionLocalProvider(LocalEntrance provides rememberEntrance()) {
            LazyColumn(
                modifier = Modifier.contentSheet(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding),
                content = content,
            )
        }
    }
}

/** Text typed in the settings search: rows that do not mention it hide themselves. */
val LocalSettingsQuery = androidx.compose.runtime.compositionLocalOf { "" }

/** How many rows on screen match the search. */
val LocalSettingsMatches = androidx.compose.runtime.compositionLocalOf<MutableIntState?> { null }

@Composable
private fun CountMatch() {
    val matches = LocalSettingsMatches.current ?: return
    DisposableEffect(matches) {
        matches.intValue++
        onDispose { matches.intValue-- }
    }
}

/** Shown when no setting mentions [query]; the short wait lets the rows report first. */
@Composable
fun SettingsNoMatch(query: String, matches: Int) {
    var none by remember { mutableStateOf(false) }
    LaunchedEffect(query, matches) {
        if (query.isBlank() || matches > 0) none = false
        else {
            delay(SkeletonTiming.SHOW_AFTER_MS)
            none = true
        }
    }
    if (none) EmptyScene(BIcons.Search, stringResource(R.string.empty_filtered), stringResource(R.string.settings_empty_text))
}

@Composable
private fun searching(): Boolean = LocalSettingsQuery.current.isNotBlank()

@Composable
private fun matchesSearch(vararg texts: String?): Boolean {
    val query = LocalSettingsQuery.current
    if (query.isBlank()) return true
    val needle = dev.saged.barq.domain.TextNorm.forName(query)
    return texts.any { it != null && dev.saged.barq.domain.TextNorm.forName(it).contains(needle) }
}

@Composable
fun SettingsSearchField(query: String, onChange: (String) -> Unit) {
    val container = islandColor()
    androidx.compose.material3.TextField(
        value = query,
        onValueChange = onChange,
        singleLine = true,
        placeholder = { Text(stringResource(R.string.search_settings)) },
        leadingIcon = { Icon(BIcons.Search, null) },
        shape = CircleShape,
        colors = androidx.compose.material3.TextFieldDefaults.colors(
            focusedContainerColor = container,
            unfocusedContainerColor = container,
            focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
            unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    )
}

@Composable
fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    val searching = searching()
    Column(Modifier.entrance().padding(top = if (searching) 6.dp else if (title.isEmpty()) 8.dp else 18.dp)) {
        if (!searching && title.isNotEmpty()) Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(BarqShape.Island))
                .background(islandColor()),
            content = content,
        )
    }
}

@Composable
private fun RowIcon(icon: ImageVector) {
    Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
}

@Composable
fun SwitchRow(icon: ImageVector, title: String, subtitle: String? = null, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    if (!matchesSearch(title, subtitle)) return
    CountMatch()
    val press = rememberPress()
    val dim = if (enabled) 1f else 0.5f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(checked, press, LocalIndication.current, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .pressScale(press)
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .graphicsLayer { alpha = dim },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        RowIcon(icon)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
fun ClickRow(icon: ImageVector, title: String, value: String? = null, onClick: () -> Unit) {
    if (!matchesSearch(title, value)) return
    CountMatch()
    val press = rememberPress()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(press, LocalIndication.current, onClick = onClick)
            .pressScale(press)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        RowIcon(icon)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (value != null) {
                Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * A gap in the background's colour that also rounds the corners of the rows above and below it,
 * so every row reads as a block of its own.
 */
@Composable
fun RowDivider() {
    if (searching()) return
    val color = MaterialTheme.colorScheme.background
    Spacer(
        Modifier.fillMaxWidth().height(4.dp).drawBehind {
            drawRect(color)
            val r = BarqShape.XS.toPx()
            listOf(0f to -1f, size.height to 1f).forEach { (y, dir) ->
                listOf(0f to 1f, size.width to -1f).forEach { (x, side) ->
                    drawPath(
                        Path().apply {
                            moveTo(x, y)
                            lineTo(x, y + dir * r)
                            quadraticTo(x, y, x + side * r, y)
                            close()
                        },
                        color,
                    )
                }
            }
        },
    )
}

@Composable
fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onDismiss: () -> Unit,
    onPick: (T) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(BarqShape.S))
                            .clickable { onPick(value) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = value == selected, onClick = { onPick(value) })
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

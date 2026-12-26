package dev.saged.barq.ui.components

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.runtime.remember
import dev.saged.barq.domain.OtpDetector
import androidx.compose.ui.semantics.Role
import dev.saged.barq.ui.theme.BarqShape
import dev.saged.barq.ui.motion.rememberPress
import dev.saged.barq.ui.motion.pressScale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import dev.saged.barq.R
import dev.saged.barq.data.db.Box as MsgBox
import dev.saged.barq.data.db.Category
import dev.saged.barq.data.db.ConversationEntity
import dev.saged.barq.data.db.sortTime
import dev.saged.barq.data.settings.AppSettings
import dev.saged.barq.ui.theme.LocalBarqColors
import dev.saged.barq.ui.icons.BIcons

private val AvatarSize = 48.dp
private val RowPadding = 16.dp
private val AvatarGap = 14.dp

/** Fixed width for the time/badge column so every row lines up, whatever the text length. */
private val TrailingWidth = 56.dp

/**
 * One conversation in a list. Layout is fixed-column:
 *   [avatar] [name ……………… | time ]
 *            [last message … | badge]
 * followed by a thin divider that starts after the avatar.
 */
@Composable
fun ConversationRow(
    conversation: ConversationEntity,
    settings: AppSettings,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    onAvatarClick: (() -> Unit)? = null,
    onPressStart: (() -> Unit)? = null,
    /** Offers to copy the code of an unread code message right in the list. */
    onCopyCode: ((String) -> Unit)? = null,
    container: Color = MaterialTheme.colorScheme.background,
    divider: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val unread = conversation.unreadCount > 0
    val bg by animateColorAsState(if (selected) scheme.secondaryContainer else container, label = "rowBg")
    val yesterday = stringResource(R.string.yesterday)
    val draft = conversation.draft
    val failed = conversation.lastBox == MsgBox.FAILED
    val pending = conversation.lastBox == MsgBox.QUEUED || conversation.lastBox == MsgBox.OUTBOX
    val snippet = rememberWithNames(conversation.snippet)

    val press = rememberPress()
    if (onPressStart != null) {
        val latest by rememberUpdatedState(onPressStart)
        LaunchedEffect(press) {
            press.interactions.collect { if (it is PressInteraction.Press) latest() }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(bg)
            .combinedClickable(press, LocalIndication.current, onClick = onClick, onLongClick = onLongClick)
            .semantics { this.selected = selected },
    ) {
        Row(
            modifier = Modifier.pressScale(press).fillMaxWidth().padding(horizontal = RowPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                Avatar(
                    name = conversation.displayName,
                    address = conversation.addresses,
                    seed = conversation.threadId,
                    category = conversation.category,
                    size = AvatarSize,
                    onClick = onAvatarClick,
                    modifier = Modifier.sharedAvatar(conversation.threadId),
                )
                if (selected) {
                    Icon(
                        BIcons.CheckCircleFilled, contentDescription = null, tint = scheme.primary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(container),
                    )
                }
            }
            Spacer(Modifier.width(AvatarGap))
            Column(Modifier.weight(1f)) {
                // Line 1: name (+ small tags) | time
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = conversation.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (unread) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false).sharedName(conversation.threadId),
                        )
                        // البنوك والأكواد تظهر من أيقونتها
                        val roomForTag = LocalDensity.current.fontScale < 1.5f
                        if (roomForTag && (conversation.category == Category.OFFERS || conversation.category == Category.SPAM)) CategoryTag(conversation.category)
                        if (conversation.muted) {
                            Icon(BIcons.BellOff, stringResource(R.string.state_muted), Modifier.size(15.dp), tint = scheme.onSurfaceVariant)
                        }
                    }
                    Text(
                        text = TimeFormat.short(conversation.sortTime, settings, yesterday),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (unread) scheme.primary else scheme.onSurfaceVariant,
                        fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        textAlign = TextAlign.End,
                        modifier = Modifier.widthIn(min = TrailingWidth).padding(start = 8.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))
                // Line 2: last message | unread badge / pin
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (failed && draft == null) {
                        Icon(
                            BIcons.Alert, null, Modifier.padding(end = 6.dp).size(16.dp),
                            tint = scheme.error,
                        )
                    } else if (pending && draft == null) {
                        Icon(
                            BIcons.Clock, stringResource(R.string.status_sending), Modifier.padding(end = 6.dp).size(15.dp),
                            tint = scheme.primary,
                        )
                    }
                    Text(
                        text = when {
                            draft != null -> stringResource(R.string.draft_prefix, draft)
                            failed -> stringResource(R.string.send_failed_short)
                            conversation.lastFromMe -> stringResource(R.string.you_prefix, snippet)
                            else -> snippet
                        },
                        // em: يكبر الارتفاع مع الخط فلا يُقصّ ذيل ع وج بالخط الكبير
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 1.6.em),
                        color = when {
                            draft != null || failed -> scheme.error
                            unread -> scheme.onSurface
                            else -> scheme.onSurfaceVariant
                        },
                        fontWeight = if (unread) FontWeight.Medium else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    val code = if (onCopyCode != null && unread && !conversation.lastFromMe && conversation.category == Category.OTP) {
                        remember(conversation.snippet) { OtpDetector.detect(conversation.snippet) }
                    } else null
                    if (code != null) CopyCodeButton(onLongClick) { onCopyCode?.invoke(code) } else Box(
                        modifier = Modifier.widthIn(min = TrailingWidth).padding(start = 8.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        when {
                            unread -> UnreadBadge(conversation.unreadCount)
                            conversation.pinned -> Icon(
                                BIcons.PinFilled, stringResource(R.string.state_pinned), Modifier.size(16.dp), tint = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        if (divider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = RowPadding + AvatarSize + AvatarGap),
                thickness = 0.6.dp,
                color = scheme.outlineVariant.copy(alpha = 0.55f),
            )
        }
    }
}

@Composable
private fun CopyCodeButton(onLongClick: () -> Unit, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // مساحة اللمس 44dp دون أن يطول الصف
    Box(
        Modifier.padding(start = 8.dp).height(24.dp).requiredHeight(44.dp) // ui-audit-ok: مساحة لمس تفيض عن الصف
            .clip(CircleShape).combinedClickable(role = Role.Button, onLongClick = onLongClick, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.copy_code),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onPrimaryContainer,
            maxLines = 1,
            modifier = Modifier
                .clip(CircleShape)
                .background(scheme.primaryContainer)
                .padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

@Composable
fun CategoryTag(category: Category) {
    val colors = LocalBarqColors.current.category(category, MaterialTheme.colorScheme)
    Text(
        text = category.label(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = colors.content,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(BarqShape.XS))
            .background(colors.container)
            .padding(horizontal = 7.dp, vertical = 1.dp),
    )
}

@Composable
fun UnreadBadge(count: Int) {
    Box(
        modifier = Modifier
            .widthIn(min = 22.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (count > 99) localDigits(99) + "+" else localDigits(count),
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
        )
    }
}

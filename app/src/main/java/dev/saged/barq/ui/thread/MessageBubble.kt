package dev.saged.barq.ui.thread

import androidx.compose.ui.graphics.Color
import androidx.compose.material3.HorizontalDivider
import dev.saged.barq.ui.components.localDigits
import dev.saged.barq.ui.theme.BarqShape
import dev.saged.barq.ui.motion.rememberHaptics
import android.content.Intent
import android.graphics.BitmapFactory
import android.telephony.SmsMessage
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.compose.ui.graphics.luminance
import dev.saged.barq.R
import dev.saged.barq.ui.components.pluralText
import dev.saged.barq.data.db.Attachment
import dev.saged.barq.data.db.Box as MsgBox
import dev.saged.barq.data.db.DeliveryStatus
import dev.saged.barq.data.db.MessageEntity
import dev.saged.barq.data.db.isIncoming
import dev.saged.barq.data.settings.AppSettings
import dev.saged.barq.notifications.NotificationActionReceiver
import dev.saged.barq.ui.components.TimeFormat
import dev.saged.barq.ui.components.LocalContacts
import dev.saged.barq.ui.components.contactsVersion
import dev.saged.barq.domain.PhoneSpan
import dev.saged.barq.domain.PhoneSpans
import dev.saged.barq.domain.TextNorm
import dev.saged.barq.domain.CopyableValues
import dev.saged.barq.domain.CopySpan
import dev.saged.barq.sms.SendErrors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import dev.saged.barq.ui.icons.BIcons

private val urlRegex = Regex("(?i)\\b((https?://|www\\.)[^\\s]+)")

@Composable
private fun linkify(text: String, terms: List<String>, linkColor: Color, onPhone: (PhoneSpan) -> Unit, onLink: (String) -> Unit): AnnotatedString {
    val context = LocalContext.current
    val haptic = rememberHaptics()
    val contacts = LocalContacts.current
    val version = contactsVersion()
    val scheme = MaterialTheme.colorScheme
    val markStyle = SpanStyle(color = scheme.onTertiaryContainer, background = scheme.tertiaryContainer, fontWeight = FontWeight.Bold)
    return remember(text, linkColor, version, terms, markStyle) {
        val urls = urlRegex.findAll(text).map { m ->
            val raw = m.value.trimEnd('.', ',', ')', '،')
            m.range.first until m.range.first + raw.length
        }.toList()
        val phones = PhoneSpans.find(text).filter { p -> urls.none { p.range.first in it } }
        // الرقم أولاً، ثم الروابط، ثم القيم القابلة للنسخ؛ ما يتداخل مع سابقه يُترك
        val marks = (phones.map { Mark(it.range, 0, phone = it) } +
            urls.map { Mark(it, 1) } +
            CopyableValues.find(text).map { Mark(it.range, 2, copy = it) })
            .sortedWith(compareBy({ it.range.first }, { it.rank }))
        buildAnnotatedString {
            var last = 0
            marks.forEach { mark ->
                val range = mark.range
                if (range.first < last) return@forEach
                append(text.substring(last, range.first))
                val raw = text.substring(range.first, range.last + 1)
                val phone = mark.phone
                val copy = mark.copy
                when {
                    phone != null -> {
                        val name = contacts?.lookupCached(phone.number)?.name
                        val style = if (name != null) {
                            SpanStyle(color = linkColor, fontWeight = FontWeight.SemiBold, background = linkColor.copy(alpha = 0.12f))
                        } else {
                            SpanStyle(color = linkColor, fontWeight = FontWeight.SemiBold, background = linkColor.copy(alpha = 0.07f), fontFeatureSettings = "tnum")
                        }
                        withLink(LinkAnnotation.Clickable(tag = "phone:" + phone.number, styles = TextLinkStyles(style)) {
                            haptic.tick()
                            onPhone(phone)
                        }) { append(if (name != null) "\u2068$name\u2069" else "\u2066$raw\u2069") }
                    }
                    copy == null -> {
                        val url = if (raw.startsWith("www.", ignoreCase = true)) "https://$raw" else raw
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "url:$url",
                                styles = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Medium)),
                            ) {
                                haptic.tick()
                                onLink(url)
                            }
                        ) { append("\u2066$raw\u2069") }
                    }
                    else -> withLink(
                        LinkAnnotation.Clickable(
                            tag = copy.value,
                            styles = TextLinkStyles(
                                SpanStyle(fontWeight = FontWeight.SemiBold, background = linkColor.copy(alpha = 0.16f))
                            ),
                        ) {
                            NotificationActionReceiver.copyText(context, copy.value)
                            haptic.confirm()
                        }
                    ) { append(raw) }
                }
                last = range.last + 1
            }
            if (last < text.length) append(text.substring(last))
        }.let { built -> if (terms.isEmpty()) built else markTerms(built, terms, markStyle) }
    }
}

/** Lights the searched words inside the message itself (same folding as the search, so «أ» finds «ا»). */
private fun markTerms(text: AnnotatedString, terms: List<String>, style: SpanStyle): AnnotatedString {
    val folded = TextNorm.fold1to1(text.text)
    if (folded.length != text.length) return text
    return buildAnnotatedString {
        append(text)
        terms.filter { it.isNotBlank() }.forEach { t ->
            var i = folded.indexOf(t)
            while (i >= 0) {
                addStyle(style, i, i + t.length)
                i = folded.indexOf(t, i + t.length)
            }
        }
    }
}

private class Mark(val range: IntRange, val rank: Int, val phone: PhoneSpan? = null, val copy: CopySpan? = null)

@Composable
fun MessageBubble(
    message: MessageEntity,
    settings: AppSettings,
    highlighted: Boolean,
    onLongPress: () -> Unit,
    onResend: () -> Unit,
    onCancelScheduled: () -> Unit,
    joinsOlder: Boolean = false,
    joinsNewer: Boolean = false,
    marks: List<String> = emptyList(),
) {
    val scheme = MaterialTheme.colorScheme
    // Dark theme: a bright bubble glares at night, so my messages use the deeper container tone.
    val dark = scheme.background.luminance() < 0.5f
    val incoming = message.isIncoming
    val scheduled = message.box == MsgBox.QUEUED && message.scheduledAt > System.currentTimeMillis()
    val container = when {
        incoming -> scheme.surfaceContainerHigh
        scheduled -> scheme.surface
        message.box == MsgBox.FAILED -> scheme.errorContainer
        else -> if (dark) scheme.primaryContainer else scheme.primary
    }
    val content = when {
        incoming || scheduled -> scheme.onSurface
        message.box == MsgBox.FAILED -> scheme.onErrorContainer
        else -> if (dark) scheme.onPrimaryContainer else scheme.onPrimary
    }
    // RTL: start = right side. Incoming on the start side, mine on the end side.
    // Messages sent in a row read as one block: tight spacing and a squared corner where they meet.
    val joint = if (joinsOlder) 6.dp else 20.dp
    val shape = if (incoming) RoundedCornerShape(joint, 20.dp, 20.dp, 6.dp)
    else RoundedCornerShape(20.dp, joint, 6.dp, 20.dp)
    val failed = message.box == MsgBox.FAILED
    // A message opened from search flashes briefly.
    val flash by animateColorAsState(
        if (highlighted) scheme.tertiaryContainer else scheme.background.copy(alpha = 0f),
        tween(450), label = "flash",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(flash)
            .padding(
                start = 12.dp, end = 12.dp,
                top = if (joinsOlder) 1.dp else 5.dp, bottom = if (joinsNewer) 1.dp else 5.dp,
            ),
        horizontalAlignment = if (incoming) Alignment.Start else Alignment.End,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        // Failed: a clear red mark beside the bubble (towards the middle of the screen).
        if (failed) {
            Icon(
                BIcons.AlertFilled,
                contentDescription = stringResource(R.string.send_failed_short),
                tint = scheme.error,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(shape)
                .background(container)
                .then(if (scheduled) Modifier.border(1.5.dp, scheme.primary, shape) else Modifier)
                .combinedClickable(
                    onClick = { if (failed) onResend() },
                    onLongClick = onLongPress,
                )
                .padding(horizontal = 16.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            message.attachments.forEach { AttachmentView(it) }
            if (message.body.isNotBlank()) {
                var phone by remember { mutableStateOf<PhoneSpan?>(null) }
                var link by remember { mutableStateOf<String?>(null) }
                Text(
                    text = linkify(message.body, marks, if (incoming) scheme.primary else content, onPhone = { phone = it }, onLink = { link = it }),
                    style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                    color = content,
                )
                phone?.let { p ->
                    val contacts = LocalContacts.current
                    val version = contactsVersion()
                    val info = remember(p.number, version) { contacts?.lookupCached(p.number) }
                    PhoneSheet(p.number, info) { phone = null }
                }
                link?.let { url -> LinkSheet(url) { link = null } }
            }
            if (incoming && message.otp != null) OtpStrip(message.otp)
        }
      }
        Reactions(message, incoming)
        // Messages sent together share one time, under the last of them.
        val plainSent = message.box == MsgBox.SENT && message.deliveryStatus != DeliveryStatus.FAILED && !message.fromOtherApp
        val quiet = joinsNewer && (incoming || plainSent)
        if (!quiet || message.starred || message.autoReply) Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (message.starred) Icon(BIcons.StarFilled, null, Modifier.size(12.dp), tint = scheme.primary)
            if (message.autoReply) Icon(BIcons.Robot, null, Modifier.size(12.dp), tint = scheme.onSurfaceVariant)
            Text(
                text = TimeFormat.clock(if (scheduled) message.scheduledAt else message.date, settings),
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
            if (!incoming && !scheduled) StatusIcon(message, scheme.onSurfaceVariant)
            if (message.box == MsgBox.SENT && !quiet) OutgoingFooter(message, scheduled, settings, onCancelScheduled, onResend)
        }
        if (!incoming && message.box != MsgBox.SENT) OutgoingFooter(message, scheduled, settings, onCancelScheduled, onResend)
    }
}

/** Reactions under the bubble: the other person's and mine, in a small pill. */
@Composable
private fun Reactions(message: MessageEntity, incoming: Boolean) {
    val list = listOfNotNull(message.theirReaction, message.reaction)
    if (list.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .offset(y = (-6).dp)
            .padding(start = if (incoming) 10.dp else 0.dp, end = if (incoming) 0.dp else 10.dp)
            .clip(RoundedCornerShape(50))
            .background(scheme.surfaceContainerHighest)
            .border(1.5.dp, scheme.background, RoundedCornerShape(50))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        list.distinct().forEach { dev.saged.barq.ui.components.Emoji(it, 18.dp) }
        if (list.size == 2 && list[0] == list[1]) {
            Text("2", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StatusIcon(message: MessageEntity, tint: androidx.compose.ui.graphics.Color) {
    val icon = when {
        message.box == MsgBox.FAILED -> BIcons.Alert
        message.box == MsgBox.QUEUED || message.box == MsgBox.OUTBOX -> BIcons.Clock
        message.deliveryStatus == DeliveryStatus.DELIVERED -> BIcons.CheckDouble
        else -> BIcons.Check
    }
    Icon(icon, null, Modifier.size(13.dp), tint = tint)
}

@Composable
private fun OutgoingFooter(
    message: MessageEntity,
    scheduled: Boolean,
    settings: AppSettings,
    onCancel: () -> Unit,
    onResend: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    if (message.box == MsgBox.FAILED) {
        FailedFooter(message, onResend)
        return
    }
    val parts = remember(message.body) {
        runCatching { SmsMessage.calculateLength(message.body, false)[0] }.getOrDefault(1)
    }
    val retrying = message.box == MsgBox.QUEUED && message.retryAt > 0
    val label = when {
        scheduled -> stringResource(R.string.scheduled_for, TimeFormat.full(message.scheduledAt, settings))
        retrying -> stringResource(
            R.string.status_retrying, TimeFormat.clock(message.retryAt, settings), stringResource(SendErrors.reason(message.errorCode)),
        )
        message.box == MsgBox.FAILED -> stringResource(R.string.failed_tap_retry)
        message.box == MsgBox.QUEUED -> stringResource(R.string.status_queued)
        message.box == MsgBox.OUTBOX -> stringResource(R.string.status_sending)
        message.deliveryStatus == DeliveryStatus.DELIVERED -> stringResource(R.string.status_delivered)
        message.deliveryStatus == DeliveryStatus.FAILED -> stringResource(R.string.status_not_delivered)
        message.fromOtherApp && message.box == MsgBox.SENT -> stringResource(R.string.status_sent_other_app)
        parts > 1 -> pluralText(R.plurals.status_sent_parts, parts, parts)
        else -> null
    } ?: return
    Row(
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (message.box == MsgBox.FAILED) scheme.error else if (scheduled) scheme.primary else scheme.onSurfaceVariant,
            fontWeight = if (scheduled) FontWeight.SemiBold else FontWeight.Normal,
        )
        if (scheduled) {
            Text(
                stringResource(R.string.cancel),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clip(RoundedCornerShape(BarqShape.XS)).clickable(onClick = onCancel).padding(2.dp),
            )
        }
    }
}

@Composable
private fun OtpStrip(code: String) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var copied by remember(code) { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(BarqShape.S))
            .background(scheme.primaryContainer)
            .clickable {
                NotificationActionReceiver.copyToClipboard(context, code)
                copied = true
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            code,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp,
            color = scheme.onPrimaryContainer,
            style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Ltr),
        )
        Icon(
            if (copied) BIcons.Check else BIcons.Copy,
            contentDescription = stringResource(R.string.copy_code),
            tint = scheme.onPrimaryContainer,
            modifier = Modifier.size(18.dp),
        )
        Text(
            stringResource(if (copied) R.string.copied else R.string.copy),
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun AttachmentView(attachment: Attachment) {
    val context = LocalContext.current
    val open = {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", File(attachment.path))
            context.startActivity(
                Intent(Intent.ACTION_VIEW).setDataAndType(uri, attachment.mime)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        Unit
    }
    if (attachment.mime.startsWith("image/")) {
        val bitmap by produceState<ImageBitmap?>(null, attachment.path) {
            value = withContext(Dispatchers.IO) { decodeSampled(attachment.path, 720) }
        }
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = stringResource(R.string.state_attachment),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .widthIn(max = 260.dp)
                    .heightIn(max = 320.dp)
                    .clip(RoundedCornerShape(BarqShape.S))
                    .clickable(onClick = open),
            )
        } else {
            Box(Modifier.size(200.dp, 140.dp).clip(RoundedCornerShape(BarqShape.S)).background(MaterialTheme.colorScheme.surfaceVariant))
        }
    } else {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(BarqShape.S))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = open)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(BIcons.Clip, null, Modifier.size(18.dp))
            Text(attachment.name ?: attachment.mime, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

private fun decodeSampled(path: String, maxSide: Int): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (bounds.outWidth / sample > maxSide * 2 || bounds.outHeight / sample > maxSide * 2) sample *= 2
    BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
}.getOrNull()

/** Where the unread messages start. */
@Composable
fun NewMessagesDivider(count: Int) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HorizontalDivider(Modifier.weight(1f), color = scheme.outlineVariant)
        Text(
            stringResource(R.string.new_messages) + " · " + localDigits(count),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = scheme.primary,
        )
        HorizontalDivider(Modifier.weight(1f), color = scheme.outlineVariant)
    }
}

@Composable
fun DayHeader(text: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Why it failed, in plain Arabic, with a visible "Resend" button. */
@Composable
private fun FailedFooter(message: MessageEntity, onResend: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.padding(top = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(SendErrors.reason(message.errorCode)),
            style = MaterialTheme.typography.labelSmall,
            color = scheme.error,
            modifier = Modifier.widthIn(max = 220.dp),
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(BarqShape.S))
                .background(scheme.errorContainer)
                .clickable(onClick = onResend)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(BIcons.Refresh, null, tint = scheme.onErrorContainer, modifier = Modifier.size(15.dp))
            Text(
                stringResource(R.string.resend),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onErrorContainer,
            )
        }
    }
}

/** Two neighbouring messages from the same side, minutes apart on the same day, are shown as one block. */
fun MessageEntity.joins(other: MessageEntity?): Boolean =
    other != null && other.isIncoming == isIncoming && other.reactionTo == 0L && reactionTo == 0L &&
        kotlin.math.abs(other.date - date) < 3 * 60_000L && TimeFormat.isSameDay(other.date, date)

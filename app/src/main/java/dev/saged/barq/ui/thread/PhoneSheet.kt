package dev.saged.barq.ui.thread

import dev.saged.barq.ui.components.sheetInsets
import dev.saged.barq.ui.theme.BarqShape
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import dev.saged.barq.R
import dev.saged.barq.data.contacts.ContactInfo
import dev.saged.barq.domain.PhoneUtils
import dev.saged.barq.notifications.NotificationActionReceiver
import dev.saged.barq.ui.icons.BIcons
import dev.saged.barq.ui.motion.entrance
import dev.saged.barq.ui.motion.pressScale
import dev.saged.barq.ui.motion.rememberHaptics

/** What a number inside a message can do: copy it, call it, message it, save or open its contact. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneSheet(number: String, contact: ContactInfo?, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        contentWindowInsets = { sheetInsets() },
    ) { PhoneSheetContent(number, contact, onDismiss) }
}

@Composable
internal fun PhoneSheetContent(number: String, contact: ContactInfo?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val shown = remember(number) { PhoneUtils.localPs(number) }
    val copyNumber = {
        NotificationActionReceiver.copyText(context, number)
        haptic.confirm()
        onDismiss()
    }
    run {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(60.dp).clip(CircleShape).background(scheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (contact != null) BIcons.Person else BIcons.Phone, null, Modifier.size(28.dp), tint = scheme.onPrimaryContainer)
            }
            Text(
                contact?.name ?: stringResource(R.string.number_not_saved),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
            // الرقم نفسه: يُنسخ بلمسة، اتجاهه دائماً من اليسار
            Text(
                "\u2066$shown\u2069",
                style = MaterialTheme.typography.headlineSmall.copy(
                    textDirection = TextDirection.Ltr,
                    fontFeatureSettings = "tnum",
                    letterSpacing = MaterialTheme.typography.headlineSmall.letterSpacing,
                ),
                color = scheme.primary,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(BarqShape.S))
                    .clickable(onClickLabel = stringResource(R.string.copy)) { copyNumber() }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
            val actions = listOf<Triple<ImageVector, String, () -> Unit>>(
                Triple(BIcons.Copy, stringResource(R.string.copy), copyNumber),
                Triple(BIcons.Phone, stringResource(R.string.call)) {
                    context.open(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number))))
                    onDismiss()
                },
                Triple(BIcons.Sms, stringResource(R.string.messages_button)) {
                    context.open(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(number))).setPackage(context.packageName))
                    onDismiss()
                },
                if (contact != null) {
                    Triple(BIcons.IdCard, stringResource(R.string.open_contact)) {
                        context.open(Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.getLookupUri(contact.contactId, contact.lookupKey)))
                        onDismiss()
                    }
                } else {
                    Triple(BIcons.PersonAdd, stringResource(R.string.save_number)) {
                        context.open(
                            Intent(ContactsContract.Intents.Insert.ACTION)
                                .setType(ContactsContract.RawContacts.CONTENT_TYPE)
                                .putExtra(ContactsContract.Intents.Insert.PHONE, number)
                        )
                        onDismiss()
                    }
                },
            )
            // بخط كبير تصير الأزرار صفّين حتى لا تنكسر الكلمات
            val perRow = if (LocalDensity.current.fontScale >= 1.4f) 2 else 4
            Column(Modifier.fillMaxWidth().padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.chunked(perRow).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (icon, label, action) -> Action(Modifier.weight(1f), icon, label, action) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Action(modifier: Modifier, icon: ImageVector, label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    Column(
        modifier
            .entrance()
            .pressScale(source)
            .clip(RoundedCornerShape(BarqShape.M))
            .background(scheme.surfaceContainerHigh)
            .clickable(interactionSource = source, indication = androidx.compose.material3.ripple(), role = Role.Button, onClick = onClick)
            .heightIn(min = 76.dp)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = scheme.primary)
        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, )
    }
}

private fun Context.open(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
    } catch (_: SecurityException) {
    }
}

/** What a link inside a message can do: open it, copy it, share it. Nothing opens by accident. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkSheet(url: String, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        contentWindowInsets = { sheetInsets() },
    ) { LinkSheetContent(url, onDismiss) }
}

@Composable
internal fun LinkSheetContent(url: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val host = remember(url) { runCatching { Uri.parse(url).host }.getOrNull()?.removePrefix("www.") ?: url }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(60.dp).clip(CircleShape).background(scheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(BIcons.External, null, Modifier.size(28.dp), tint = scheme.onPrimaryContainer)
        }
        Text(
            "\u2066$host\u2069",
            style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Ltr),
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            url,
            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
        val actions = listOf<Triple<ImageVector, String, () -> Unit>>(
            Triple(BIcons.External, stringResource(R.string.open_link)) {
                context.open(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                onDismiss()
            },
            Triple(BIcons.Copy, stringResource(R.string.copy)) {
                NotificationActionReceiver.copyText(context, url)
                haptic.confirm()
                onDismiss()
            },
            Triple(BIcons.Share, stringResource(R.string.share)) {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url)
                context.open(Intent.createChooser(send, null))
                onDismiss()
            },
        )
        Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            actions.forEach { (icon, label, action) -> Action(Modifier.weight(1f), icon, label, action) }
        }
    }
}

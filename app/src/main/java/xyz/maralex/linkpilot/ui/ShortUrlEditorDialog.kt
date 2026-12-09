package xyz.maralex.linkpilot.ui

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import xyz.maralex.linkpilot.LocalLocaleStrings
import xyz.maralex.linkpilot.domain.shorturl.ShortUrl
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlDraft

/**
 * Resolves the label for the "use the default domain" choice (step 2 radio
 * and review step). When the instance's default domain is known it is shown
 * in parentheses, e.g. "Standard-Domain (s.maralex.xyz)"; otherwise the
 * plain label is returned unchanged. Pure function, covered by unit tests.
 */
internal fun resolveDefaultDomainLabel(defaultDomain: String?, defaultLabel: String): String =
    if (defaultDomain.isNullOrBlank()) defaultLabel else "$defaultLabel ($defaultDomain)"

@Composable
internal fun ShortUrlEditorDialog(
    title: String, domains: List<String>, tags: List<String>, saving: Boolean,
    initial: ShortUrl? = null, onDismiss: () -> Unit, onSave: (ShortUrlDraft) -> Unit,
    defaultDomain: String? = null,
) {
    val strings = LocalLocaleStrings.current
    var step by remember(initial) { mutableIntStateOf(0) }
    var longUrl by remember(initial) { mutableStateOf(initial?.longUrl.orEmpty()) }
    var customSlug by remember(initial) { mutableStateOf("") }
    var selectedDomain by remember(initial) { mutableStateOf(initial?.domain.orEmpty()) }
    var itemTitle by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var selectedTags by remember(initial) { mutableStateOf(initial?.tags.orEmpty()) }
    var newTag by remember(initial) { mutableStateOf("") }
    val creating = initial == null
    val validUrl = runCatching { Uri.parse(longUrl.trim()).let { it.scheme in setOf("http", "https") && !it.host.isNullOrBlank() } }.getOrDefault(false)
    // The footer (Back / Next-Create-Save / Cancel) lives inside the dialog
    // `text` content instead of AlertDialog's button slots. Root cause of the
    // old layout bug: AlertDialog lays out its confirmButton slot and its
    // dismissButton slot in a FlowRow of its own, so the Cancel button wrapped
    // onto a separate row below Back + Next/Create (see Alex's screenshot).
    // Inside `text` we own the layout: a primary row (Back + Next/Create/Save,
    // each weight(1f)) plus Cancel as a full-width row below it. Three buttons
    // in a single row was rejected: on a narrow phone the labels would be
    // squeezed and could truncate; two rows can never wrap and each button
    // keeps a full 48dp touch height. The empty confirmButton below is
    // required by LinkPilotAlertDialog's signature; it renders nothing, but
    // Material 3 still reserves the button area's padding, so a small blank
    // strip remains at the very bottom of the dialog (cosmetic, accepted).
    LinkPilotAlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title)
                if (creating) {
                    Text(listOf(strings["short_urls.stepTarget"], strings["short_urls.stepAssignment"], strings["short_urls.stepReview"])[step], style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    LinearProgressIndicator(progress = (step + 1) / 3f, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        text = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = MaterialTheme.shapes.large,
            ) {
            Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()).padding(4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (step) {
                    0 -> {
                        Text(strings["short_urls.destinationQuestion"], style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(longUrl, { longUrl = it }, Modifier.fillMaxWidth(), label = { Text(strings["short_urls.longUrl"]) }, placeholder = { Text("https://example.com/my-page") }, singleLine = true, isError = longUrl.isNotBlank() && !validUrl)
                        if (longUrl.isNotBlank() && !validUrl) Text(strings["short_urls.invalidUrl"], color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        if (creating) {
                            OutlinedTextField(customSlug, { customSlug = it }, Modifier.fillMaxWidth(), label = { Text(strings["short_urls.customSlug"]) }, singleLine = true)
                            Text(strings["short_urls.customSlugHint"], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    1 -> {
                        Text(strings["short_urls.domainTags"], style = MaterialTheme.typography.titleMedium)
                        if (creating && (domains.isNotEmpty() || !defaultDomain.isNullOrBlank())) {
                            domains.forEach { domain ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = selectedDomain == domain, onClick = { selectedDomain = domain })
                                    Text(domain)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = selectedDomain.isBlank(), onClick = { selectedDomain = "" })
                                Text(resolveDefaultDomainLabel(defaultDomain, strings["short_urls.defaultDomainChoice"]))
                            }
                        }
                        OutlinedTextField(itemTitle, { itemTitle = it }, Modifier.fillMaxWidth(), label = { Text(strings["short_urls.titleField"]) }, singleLine = true)
                        OutlinedTextField(newTag, { newTag = it }, Modifier.fillMaxWidth(), label = { Text(strings["short_urls.newTag"]) }, singleLine = true)
                        SecondaryActionButton(onClick = {
                            val value = newTag.trim()
                            if (value.isNotEmpty() && selectedTags.none { it.equals(value, true) }) selectedTags = selectedTags + value
                            newTag = ""
                        }, enabled = newTag.isNotBlank()) { Text(strings["short_urls.addTag"]) }
                        tags.forEach { tag ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = tag in selectedTags, onCheckedChange = { checked -> selectedTags = if (checked) selectedTags + tag else selectedTags - tag })
                                Text(tag)
                            }
                        }
                    }
                    else -> {
                        Text(strings["short_urls.reviewDetails"], style = MaterialTheme.typography.titleMedium)
                        Text(strings["short_urls.target"], style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(longUrl)
                        if (creating) {
                            Text(strings["short_urls.slug"], style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(customSlug.ifBlank { strings["short_urls.generated"] })
                            Text(strings["short_urls.domainLabel"], style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(selectedDomain.ifBlank { resolveDefaultDomainLabel(defaultDomain, strings["short_urls.defaultDomain"]) })
                        }
                        Text(strings["short_urls.titlePrefix"] + itemTitle.ifBlank { strings["short_urls.noTitle"] })
                        Text(strings["short_urls.tagsPrefix"] + selectedTags.joinToString().ifBlank { strings["short_urls.noTags"] })
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (creating && step > 0) SecondaryActionButton(modifier = Modifier.weight(1f), onClick = { step-- }, enabled = !saving) { Text(strings["short_urls.back"]) }
                        Button(modifier = Modifier.weight(1f), onClick = {
                            if (creating && step < 2) step++
                            else onSave(ShortUrlDraft(longUrl.trim(), customSlug.takeIf { creating && it.isNotBlank() }, selectedDomain.takeIf { creating && it.isNotBlank() }, itemTitle.takeIf { it.isNotBlank() }, selectedTags))
                        }, enabled = !saving && validUrl) {
                            Text(if (saving) strings["short_urls.saving"] else if (creating && step < 2) strings["short_urls.next"] else if (creating) strings["short_urls.create"] else strings["short_urls.saveChanges"])
                        }
                    }
                    SecondaryActionButton(modifier = Modifier.fillMaxWidth(), onClick = onDismiss, enabled = !saving) { Text(strings["common.cancel"]) }
                }
            }
            }
        },
        confirmButton = {},
        dismissButton = null,
    )
}

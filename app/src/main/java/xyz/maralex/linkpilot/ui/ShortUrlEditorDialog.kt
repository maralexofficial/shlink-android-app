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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import xyz.maralex.linkpilot.LocalLocaleStrings
import xyz.maralex.linkpilot.domain.shorturl.ShortUrl
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlDraft

@Composable
internal fun ShortUrlEditorDialog(
    title: String, domains: List<String>, tags: List<String>, saving: Boolean,
    initial: ShortUrl? = null, onDismiss: () -> Unit, onSave: (ShortUrlDraft) -> Unit,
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
                        if (creating) OutlinedTextField(customSlug, { customSlug = it }, Modifier.fillMaxWidth(), label = { Text(strings["short_urls.customSlug"]) }, singleLine = true)
                    }
                    1 -> {
                        Text(strings["short_urls.domainTags"], style = MaterialTheme.typography.titleMedium)
                        if (creating && domains.isNotEmpty()) {
                            domains.forEach { domain ->
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    RadioButton(selected = selectedDomain == domain, onClick = { selectedDomain = domain })
                                    Text(domain)
                                }
                            }
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                RadioButton(selected = selectedDomain.isBlank(), onClick = { selectedDomain = "" })
                                Text(strings["short_urls.defaultDomainChoice"])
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
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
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
                            Text(selectedDomain.ifBlank { strings["short_urls.defaultDomain"] })
                        }
                        Text(strings["short_urls.titlePrefix"] + itemTitle.ifBlank { strings["short_urls.noTitle"] })
                        Text(strings["short_urls.tagsPrefix"] + selectedTags.joinToString().ifBlank { strings["short_urls.noTags"] })
                    }
                }
            }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (creating && step > 0) SecondaryActionButton(onClick = { step-- }, enabled = !saving) { Text(strings["short_urls.back"]) }
                Button(onClick = {
                    if (creating && step < 2) step++
                    else onSave(ShortUrlDraft(longUrl.trim(), customSlug.takeIf { creating && it.isNotBlank() }, selectedDomain.takeIf { creating && it.isNotBlank() }, itemTitle.takeIf { it.isNotBlank() }, selectedTags))
                }, enabled = !saving && validUrl) {
                    Text(if (saving) strings["short_urls.saving"] else if (creating && step < 2) strings["short_urls.next"] else if (creating) strings["short_urls.create"] else strings["short_urls.saveChanges"])
                }
            }
        },
        dismissButton = { SecondaryActionButton(onClick = onDismiss, enabled = !saving) { Text(strings["common.cancel"]) } },
    )
}

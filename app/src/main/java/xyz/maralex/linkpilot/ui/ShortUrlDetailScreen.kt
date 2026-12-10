package xyz.maralex.linkpilot.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import xyz.maralex.linkpilot.LocalLocaleStrings
import xyz.maralex.linkpilot.domain.shorturl.ShortUrl

private val dayLabelFormatter = DateTimeFormatter.ofPattern("dd.MM.")

/**
 * Full-screen detail of one short URL.
 *
 * The screen itself owns no data loading: the [ShortUrl] item comes from the
 * list state (resolved by MainNavigationShell). System back is handled by the
 * shell's LinkPilotBackHandler, which pops the navigation stack; the
 * in-content back button below calls the same [onBack].
 *
 * Copy, share and QR generation are slots: the callbacks and [qrBitmap] are
 * wired by the shell (copy/share: Phases 3/4, QR: Phase 4). Saving the QR
 * code as a PNG is a slot too ([onSaveQr]): the shell encodes the PNG and
 * writes it to the gallery. The QR section is hidden while [qrBitmap] is
 * null. Delete feedback is emitted by ShortUrlsViewModel through its
 * feedbackEvents after a successful delete; copy/share/save feedback is
 * emitted by the shell handlers that own those actions.
 */
@Composable
internal fun ShortUrlDetailScreen(
    shortUrl: ShortUrl,
    onBack: () -> Unit,
    onEdit: (ShortUrl) -> Unit,
    onDelete: (ShortUrl) -> Unit,
    onCopyShortUrl: (String) -> Unit = {},
    onCopyLongUrl: (String) -> Unit = {},
    onShare: (String) -> Unit = {},
    onSaveQr: () -> Unit = {},
    qrBitmap: Bitmap? = null,
    // Visit history, loaded lazily by the shell when the detail opens.
    // Idle hides the section until the first load starts.
    visitsState: ShortUrlVisitsUiState = ShortUrlVisitsUiState.Idle,
    onRetryVisits: () -> Unit = {},
) {
    val strings = LocalLocaleStrings.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.Start)) {
            Text("← ${strings["short_urls.back"]}")
        }

        Text(
            shortUrl.title ?: shortUrl.shortCode,
            style = MaterialTheme.typography.headlineMedium,
        )

        // Short link, including the copy slot (Phase 3 owns the implementation).
        LinkPilotCard(contentPadding = 16.dp, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
            Text(
                strings["short_urls.shortLinkLabel"],
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SelectionContainer {
                Text(
                    shortUrl.shortUrl,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                strings["short_urls.slugReadonly"],
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SecondaryActionButton(onClick = { onCopyShortUrl(shortUrl.shortUrl) }) {
                Text(strings["short_urls.copyShortUrl"])
            }
        }

        // QR code, rendered only once Phase 4 supplies a bitmap. Tapping it
        // opens the enlarged view below.
        qrBitmap?.let { bitmap ->
            LinkPilotCard(contentPadding = 16.dp, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Text(
                    strings["short_urls.qrCode"],
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = strings["short_urls.qrCode"],
                    modifier = Modifier
                        .size(180.dp)
                        .align(Alignment.CenterHorizontally)
                        .clickable { showQrDialog = true },
                )
                SecondaryActionButton(
                    onClick = onSaveQr,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(strings["qr.save"])
                }
            }
        }

        // Destination, including the copy slot (Phase 3 owns the implementation).
        LinkPilotCard(contentPadding = 16.dp, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
            Text(strings["short_urls.destinationQuestion"], style = MaterialTheme.typography.titleSmall)
            SelectionContainer {
                Text(
                    shortUrl.longUrl,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            shortUrl.domain?.let {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    strings["short_urls.domainInfo"].replace("{domain}", it),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SecondaryActionButton(onClick = { onCopyLongUrl(shortUrl.longUrl) }) {
                Text(strings["short_urls.copyLongUrl"])
            }
        }

        // Visits.
        LinkPilotCard(contentPadding = 16.dp, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
            Text(
                strings["short_urls.visitsLabel"],
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                shortUrl.totalVisits.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                strings["short_urls.nonBotVisits"].replace("{count}", shortUrl.nonBotVisits.toString()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                strings["short_urls.botVisits"].replace("{count}", shortUrl.botVisits.toString()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Visit history: last non-bot visit plus visits per day for the
        // last 7 days, as minimal bars (no chart library). A failed load
        // shows its own message and a retry button, never zeros as data.
        if (visitsState != ShortUrlVisitsUiState.Idle) {
            LinkPilotCard(contentPadding = 16.dp, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Text(
                    strings["short_urls.visitsHistoryTitle"],
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                when (visitsState) {
                    ShortUrlVisitsUiState.Idle -> {}
                    ShortUrlVisitsUiState.Loading -> {
                        Text(
                            strings["short_urls.visitsLoading"],
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ShortUrlVisitsUiState.Failed -> {
                        Text(
                            strings["short_urls.visitsLoadFailed"],
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        SecondaryActionButton(onClick = onRetryVisits) {
                            Text(strings["short_urls.retry"])
                        }
                    }
                    is ShortUrlVisitsUiState.Loaded -> {
                        val stats = visitsState.stats
                        Text(
                            stats.lastVisitDate?.let {
                                strings["short_urls.lastVisit"].replace(
                                    "{date}",
                                    ShortUrlDateFormatter.format(it),
                                )
                            } ?: strings["short_urls.noVisitsYet"],
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val maxCount = stats.visitsPerDay.maxOfOrNull { it.count } ?: 0L
                        stats.visitsPerDay.forEach { day ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    day.date.format(dayLabelFormatter),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(52.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .background(
                                            MaterialTheme.colorScheme.surface,
                                            RoundedCornerShape(4.dp),
                                        ),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(
                                                if (maxCount > 0) day.count.toFloat() / maxCount else 0f,
                                            )
                                            .fillMaxHeight()
                                            .background(
                                                MaterialTheme.colorScheme.primary,
                                                RoundedCornerShape(4.dp),
                                            ),
                                    )
                                }
                                Text(
                                    day.count.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.width(28.dp),
                                )
                            }
                        }
                        Text(
                            strings["short_urls.visitsHistoryNote"],
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Tags and metadata.
        LinkPilotCard(contentPadding = 16.dp, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
            Text(strings["short_urls.metadataHeading"], style = MaterialTheme.typography.titleSmall)
            Text(
                strings["short_urls.tagsInfo"].replace(
                    "{tags}",
                    shortUrl.tags.joinToString().ifBlank { strings["short_urls.noTags"] },
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            shortUrl.validSince?.let {
                Text(
                    strings["short_urls.validSince"].replace("{date}", ShortUrlDateFormatter.format(it)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            shortUrl.validUntil?.let {
                Text(
                    strings["short_urls.validUntil"].replace("{date}", ShortUrlDateFormatter.format(it)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            shortUrl.maxVisits?.let {
                Text(
                    strings["short_urls.maxVisits"].replace("{count}", it.toString()),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                strings["short_urls.created"].replace("{date}", ShortUrlDateFormatter.format(shortUrl.dateCreated)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Actions. Edit opens the editor dialog on the list screen (the shell
        // pops back and hands the item over); delete is confirmed here, in the
        // one dialog this screen ever shows.
        Button(
            onClick = { onEdit(shortUrl) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(strings["short_urls.edit"])
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SecondaryActionButton(
                onClick = { onShare(shortUrl.shortUrl) },
                modifier = Modifier.weight(1f),
            ) {
                Text(strings["short_urls.share"])
            }
            DestructiveActionButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.weight(1f),
            ) {
                Text(strings["short_urls.delete"])
            }
        }
    }

    if (showDeleteDialog) {
        LinkPilotAlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(strings["short_urls.delete"]) },
            text = { Text(strings["short_urls.confirmDelete"].replace("{url}", shortUrl.shortUrl)) },
            confirmButton = {
                DestructiveActionButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(shortUrl)
                    },
                ) {
                    Text(strings["short_urls.delete"], color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                SecondaryActionButton(onClick = { showDeleteDialog = false }) {
                    Text(strings["common.cancel"])
                }
            },
        )
    }

    if (showQrDialog && qrBitmap != null) {
        LinkPilotAlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text(strings["short_urls.qrCode"]) },
            text = {
                Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = strings["short_urls.qrCode"],
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                SecondaryActionButton(onClick = { showQrDialog = false }) {
                    Text(strings["common.cancel"])
                }
            },
        )
    }
}

/**
 * Fallback shown when the shell cannot resolve a [AppDestination.ShortUrlDetail]
 * to a list item any more (for example the list was reloaded and the item is
 * gone, or the profile changed while the detail was on the stack).
 */
@Composable
internal fun ShortUrlDetailNotFound(onBack: () -> Unit) {
    val strings = LocalLocaleStrings.current
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.Start)) {
            Text("← ${strings["short_urls.back"]}")
        }
        LinkPilotCard(contentPadding = 16.dp, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
            Text(strings["short_urls.notFoundError"], style = MaterialTheme.typography.titleMedium)
        }
        SecondaryActionButton(onClick = onBack) { Text(strings["short_urls.back"]) }
    }
}

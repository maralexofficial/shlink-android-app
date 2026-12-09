package xyz.maralex.linkpilot.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import xyz.maralex.linkpilot.LocalLocaleStrings

/**
 * Displays a QR code bitmap. Tapping it opens the enlarged dialog; [onClick]
 * is an additional callback for the call site (e.g. analytics) and defaults
 * to doing nothing.
 *
 * The bitmap itself is produced by [QrCodeGenerator] and cached by the call
 * site, e.g. `remember(shortUrl) { QrCodeGenerator.generate(shortUrl) }` in
 * the detail screen — this composable never regenerates it.
 */
@Composable
fun QrCodeImage(
    bitmap: Bitmap,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val strings = LocalLocaleStrings.current
    var enlarged by remember { mutableStateOf(false) }
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = strings["qr.description"],
        modifier = modifier
            .size(192.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                onClick()
                enlarged = true
            },
    )
    if (enlarged) {
        QrCodeEnlargedDialog(bitmap = bitmap, onDismiss = { enlarged = false })
    }
}

/**
 * Full-size view of a QR code, opened from [QrCodeImage]. Kept separate so
 * the detail screen can also open it directly if it ever needs to.
 */
@Composable
fun QrCodeEnlargedDialog(
    bitmap: Bitmap,
    onDismiss: () -> Unit,
) {
    val strings = LocalLocaleStrings.current
    LinkPilotAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings["qr.enlarge"]) },
        text = {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = strings["qr.description"],
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .padding(8.dp),
            )
        },
        confirmButton = {
            SecondaryActionButton(onClick = onDismiss) { Text(strings["common.close"]) }
        },
        dismissButton = null,
    )
}

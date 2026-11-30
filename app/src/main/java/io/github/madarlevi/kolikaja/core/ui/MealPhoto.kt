// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import io.github.madarlevi.kolikaja.R

private const val PHOTO_ASPECT = 16f / 9f
private const val SCRIM_ALPHA = 0.72f
private const val UNSPLASH = "Unsplash"

/**
 * The photo area of a meal: an internet photo with its corner badge and Unsplash credit.
 *
 * Images load straight from the given URLs (hotlinking) and are shown only once loaded; until then
 * the photo's dominant colour (or a neutral surface) is the background. [compact] uses the ~400 px
 * thumbnail and a small credit line (list cards), otherwise the ~1080 px image with a full credit row.
 * Nothing is drawn when there is no photo.
 *
 * TODO(Round 2): user photos ([MealPhotoChoice.User]) are served by the KoliKaja server and need the
 * auth header; they are not shown yet.
 */
@Composable
fun MealPhoto(name: String, choice: MealPhotoChoice, modifier: Modifier = Modifier, compact: Boolean = false) {
    if (choice !is MealPhotoChoice.Stock) return
    val photo = choice.photo
    val loader = appContainer().stockImageLoader
    var loaded by remember(photo.imageUrl) { mutableStateOf(false) }
    val background = photo.colorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.surfaceVariant
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().aspectRatio(PHOTO_ASPECT).background(background)) {
            AsyncImage(
                model = if (compact) photo.thumbUrl else photo.imageUrl,
                contentDescription = name,
                imageLoader = loader,
                contentScale = ContentScale.Crop,
                onState = { loaded = it is AsyncImagePainter.State.Success },
                modifier = Modifier.matchParentSize()
            )
            if (loaded) {
                PhotoBadge(stringResource(R.string.photo_badge_internet), Modifier.align(Alignment.TopStart).padding(8.dp))
            }
        }
        if (loaded) {
            if (compact) CompactCredit(photo) else FullCredit(photo)
        }
    }
}

/** Corner badge on a dark scrim, readable over any photo. */
@Composable
fun PhotoBadge(label: String, modifier: Modifier = Modifier, showGlobe: Boolean = true) {
    Row(
        modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = SCRIM_ALPHA)).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (showGlobe) Image(globeIcon, contentDescription = null, modifier = Modifier.size(14.dp))
        Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall)
    }
}

/** "Photo: Author / Unsplash" as one text; the two names are links when their URLs are valid. */
@Composable
private fun creditText(photo: StockPhotoView): AnnotatedString {
    val handler = LocalUriHandler.current
    val styles = TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline))
    val prefix = stringResource(R.string.photo_credit_prefix)
    fun link(url: String) = LinkAnnotation.Clickable("credit", styles) { openExternalLink(handler, url, allowHttp = false) }
    return buildAnnotatedString {
        append(prefix)
        if (photo.authorUrl != null) withLink(link(photo.authorUrl)) { append(photo.authorName) } else append(photo.authorName)
        append(" / ")
        if (photo.photoUrl != null) withLink(link(photo.photoUrl)) { append(UNSPLASH) } else append(UNSPLASH)
    }
}

/** List cards: one small line. The links are text links (no room for 48 dp targets on a card). */
@Composable
private fun CompactCredit(photo: StockPhotoView) {
    Text(
        creditText(photo),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

/** Detail screen: the two links are buttons with 48 dp touch targets. */
@Composable
private fun FullCredit(photo: StockPhotoView) {
    val handler = LocalUriHandler.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.photo_credit_prefix), color = muted, style = MaterialTheme.typography.bodySmall)
        CreditLink(photo.authorName, photo.authorUrl, handler, Modifier.weight(1f, fill = false))
        Text("/", color = muted, style = MaterialTheme.typography.bodySmall)
        CreditLink(UNSPLASH, photo.photoUrl, handler)
    }
}

@Composable
private fun CreditLink(text: String, url: String?, handler: UriHandler, modifier: Modifier = Modifier) {
    if (url == null) {
        Text(text, style = MaterialTheme.typography.bodySmall, modifier = modifier.padding(horizontal = 4.dp), maxLines = 1)
    } else {
        TextButton(onClick = { openExternalLink(handler, url, allowHttp = false) }, modifier = modifier) {
            Text(
                text,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Simple outline globe (the app has no icon library). */
private val globeIcon: ImageVector by lazy {
    ImageVector.Builder("globe", 14.dp, 14.dp, 24f, 24f).apply {
        path(stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
            moveTo(12f, 2f)
            arcTo(10f, 10f, 0f, true, true, 12f, 22f)
            arcTo(10f, 10f, 0f, true, true, 12f, 2f)
            moveTo(2f, 12f)
            lineTo(22f, 12f)
            moveTo(12f, 2f)
            arcTo(4.5f, 10f, 0f, true, false, 12f, 22f)
            arcTo(4.5f, 10f, 0f, true, false, 12f, 2f)
        }
    }.build()
}

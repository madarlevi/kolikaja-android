// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import io.github.madarlevi.kolikaja.R
import io.github.madarlevi.kolikaja.api.models.StockPhotoSource
import io.github.madarlevi.kolikaja.core.report.ReportFlagButton
import io.github.madarlevi.kolikaja.core.report.ReportTarget
import io.github.madarlevi.kolikaja.core.report.reportTargetFor
import java.util.UUID

private const val PHOTO_ASPECT = 16f / 9f
private const val SCRIM_ALPHA = 0.72f

/**
 * The photo area of a meal: the user cover photo (badge "User photo") or the internet photo (badge,
 * Unsplash credit), with a report flag in the corner; nothing is drawn when there is no photo.
 *
 * User photos come from the KoliKaja server and are loaded with the authenticated image loader (access token
 * only for the server's origin); internet photos load straight from Unsplash without credentials. Images
 * are shown, with badge, flag and credit, only once loaded; until then the photo's dominant colour (or a
 * neutral surface) is the background. [compact] uses the small thumbnail and a small credit line (list cards),
 * otherwise the larger image with a full credit row. [onReport] receives what a report would be about
 * (the photo, or the meal for an internet photo).
 */
@Composable
fun MealPhoto(
    name: String,
    mealId: UUID,
    choice: MealPhotoChoice,
    onReport: (ReportTarget) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val container = appContainer()
    val reportTarget = reportTargetFor(choice, mealId)
    when (choice) {
        is MealPhotoChoice.User -> {
            val serverUrl = container.sessionManager.state.value.serverUrl
            val reference = if (compact) choice.photo.urls.thumb else choice.photo.urls.medium
            val url = resolvePhotoUrl(serverUrl, reference) ?: return
            PhotoFrame(
                model = url,
                name = name,
                loader = container.photoImageLoader,
                badge = stringResource(R.string.photo_badge_user),
                showGlobe = false,
                background = MaterialTheme.colorScheme.surfaceVariant,
                onReport = reportTarget?.let { { onReport(it) } },
                modifier = modifier
            )
        }
        is MealPhotoChoice.Stock -> {
            val photo = choice.photo
            PhotoFrame(
                model = if (compact) photo.thumbUrl else photo.imageUrl,
                name = name,
                loader = if (photo.viaServer) container.photoImageLoader else container.stockImageLoader,
                badge = stringResource(R.string.photo_badge_internet),
                showGlobe = true,
                background = photo.colorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.surfaceVariant,
                onReport = reportTarget?.let { { onReport(it) } },
                modifier = modifier,
                credit = { if (compact) CompactCredit(photo) else FullCredit(photo) }
            )
        }
        MealPhotoChoice.None -> Unit
    }
}

/** The 16:9 photo with its badge and report flag; [credit] (internet photos) is shown below once loaded. */
@Composable
fun PhotoFrame(
    model: String,
    name: String,
    loader: ImageLoader,
    badge: String,
    showGlobe: Boolean,
    background: Color,
    onReport: (() -> Unit)?,
    modifier: Modifier = Modifier,
    credit: @Composable () -> Unit = {}
) {
    var loaded by remember(model) { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().aspectRatio(PHOTO_ASPECT).background(background)) {
            AsyncImage(
                model = model,
                contentDescription = name,
                imageLoader = loader,
                contentScale = ContentScale.Crop,
                onState = { loaded = it is AsyncImagePainter.State.Success },
                modifier = Modifier.matchParentSize()
            )
            if (loaded) {
                PhotoBadge(badge, Modifier.align(Alignment.TopStart).padding(8.dp), showGlobe)
                if (onReport != null) ReportFlagButton(onReport, Modifier.align(Alignment.TopEnd))
            }
        }
        if (loaded) credit()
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

/** "Photo: Author / Source · Licence" as one text; author, source and licence are links when their URLs are valid. */
@Composable
private fun creditText(photo: StockPhotoView): AnnotatedString = creditText(photo.credit)

/** The same credit line for any credit, for example a search result in the photo picker. */
@Composable
internal fun creditText(credit: StockCredit): AnnotatedString {
    val handler = LocalUriHandler.current
    val styles = TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline))
    // Unsplash asks for exactly "Photo by <author> on Unsplash" (API guidelines, kolikaja T-76).
    val unsplash = credit.source == StockPhotoSource.UNSPLASH
    val prefix = stringResource(if (unsplash) R.string.unsplash_credit_prefix else R.string.photo_credit_prefix)
    val separator = if (unsplash) stringResource(R.string.unsplash_credit_separator) else " / "
    fun link(url: String) = LinkAnnotation.Clickable("credit", styles) { openExternalLink(handler, url, allowHttp = false) }

    fun AnnotatedString.Builder.part(text: String, url: String?) {
        if (url != null) withLink(link(url)) { append(text) } else append(text)
    }
    return buildAnnotatedString {
        append(prefix)
        part(credit.authorName, credit.authorUrl)
        append(separator)
        part(credit.source.displayName(), credit.photoUrl)
        if (credit.licenseName.isNotBlank()) {
            append(" · ")
            part(credit.licenseName, credit.licenseUrl)
        }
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

/** Detail screen: the links are buttons with 48 dp touch targets. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullCredit(photo: StockPhotoView) {
    val handler = LocalUriHandler.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val credit = photo.credit
    val unsplash = credit.source == StockPhotoSource.UNSPLASH
    val prefix = stringResource(if (unsplash) R.string.unsplash_credit_prefix else R.string.photo_credit_prefix)
    val separator = if (unsplash) stringResource(R.string.unsplash_credit_separator).trim() else "/"
    FlowRow(Modifier.fillMaxWidth(), itemVerticalAlignment = Alignment.CenterVertically) {
        Text(prefix, color = muted, style = MaterialTheme.typography.bodySmall)
        CreditLink(credit.authorName, credit.authorUrl, handler)
        Text(separator, color = muted, style = MaterialTheme.typography.bodySmall)
        CreditLink(credit.source.displayName(), credit.photoUrl, handler)
        if (credit.licenseName.isNotBlank()) {
            Text("·", color = muted, style = MaterialTheme.typography.bodySmall)
            CreditLink(credit.licenseName, credit.licenseUrl, handler)
        }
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

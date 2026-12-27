package net.isputnik.tv.photos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import net.isputnik.tv.core.TvButton
import net.isputnik.tv.core.TvColors
import net.isputnik.tv.core.requestWhenReady
import net.isputnik.tv.core.R as CoreR

/** Six across: a 1080p screen shows three rows and a bit, each picture big enough to tell. */
private const val COLUMNS = 6

/**
 * An album as small pictures: the other half of the viewer. OK on one shows it full screen
 * from there; Play runs the album as a show from the start. Back leaves the album (the
 * shell's). Focus starts on Play, or, coming back from the viewer, on the photo it was on.
 */
@Composable
internal fun AlbumGrid(
    photos: PhotosApi,
    item: TvPhotoItem,
    assets: List<PhotoAsset>,
    total: Int,
    /** The photo to focus; null focuses Play. */
    focusIndex: Int?,
    onOpen: (Int) -> Unit,
    onPlay: () -> Unit
) {
    // The heading is the grid's first item, so photo i is the grid's i + 1.
    val state = rememberLazyGridState(initialFirstVisibleItemIndex = focusIndex?.let { maxOf(0, it + 1 - COLUMNS) } ?: 0)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestWhenReady() }

    LazyVerticalGrid(
        columns = GridCells.Fixed(COLUMNS),
        state = state,
        contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 28.dp, bottom = 36.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize().background(TvColors.Background)
    ) {
        item(key = "heading", span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(item.name, color = TvColors.Text, fontSize = 30.sp, fontFamily = FontFamily.Serif, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        pluralStringResource(R.plurals.photos_count, maxOf(total, assets.size), maxOf(total, assets.size)),
                        color = TvColors.Muted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Spacer(Modifier.width(24.dp))
                TvButton(
                    stringResource(R.string.photos_play_show),
                    if (focusIndex == null) Modifier.focusRequester(focus) else Modifier,
                    primary = true,
                    icon = CoreR.drawable.ic_play,
                    onClick = onPlay
                )
            }
        }
        itemsIndexed(assets, key = { _, asset -> asset.id }) { index, asset ->
            Tile(
                photos,
                asset,
                if (index == focusIndex) Modifier.focusRequester(focus) else Modifier
            ) { onOpen(index) }
        }
    }
}

@Composable
private fun Tile(photos: PhotosApi, asset: PhotoAsset, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        scale = CardDefaults.scale(focusedScale = 1.08f),
        border = CardDefaults.border(focusedBorder = Border(BorderStroke(3.dp, TvColors.Accent))),
        modifier = modifier.fillMaxWidth().aspectRatio(1f)
    ) {
        Box(Modifier.fillMaxSize().background(TvColors.Surface)) {
            (asset.coverUrl ?: asset.previewUrl)?.let {
                AsyncImage(model = photos.absolute(it), contentDescription = asset.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            if (asset.kind == "video") {
                Text(
                    asset.durationSeconds?.let { clock((it * 1000).toLong()) } ?: "▶",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                        .clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

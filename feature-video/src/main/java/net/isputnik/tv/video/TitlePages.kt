package net.isputnik.tv.video

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import net.isputnik.tv.core.ApiException
import net.isputnik.tv.core.Navigator
import net.isputnik.tv.core.PageMessage
import net.isputnik.tv.core.PosterArt
import net.isputnik.tv.core.PosterCard
import net.isputnik.tv.core.RestoreFocus
import net.isputnik.tv.core.TvButton
import net.isputnik.tv.core.TvColors
import net.isputnik.tv.core.remembersFocus
import net.isputnik.tv.core.R as CoreR

/** The picture behind a title page, faded so the words on it stay readable. */
@Composable
private fun Backdrop(video: VideoApi, backdrop: String?, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        backdrop?.let {
            AsyncImage(model = video.absolute(it), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to TvColors.Background.copy(alpha = 0.96f), 0.6f to TvColors.Background.copy(alpha = 0.7f), 1f to TvColors.Background.copy(alpha = 0.4f))))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to TvColors.Background.copy(alpha = 0f), 1f to TvColors.Background)))
        content()
    }
}

/** 2019 · 1 h 42 min · Drama, Family · ★ 7.4: whichever of them is known. */
@Composable
private fun metaLine(year: Int?, runtimeMinutes: Int?, genres: List<String>, rating: Double?): String = listOfNotNull(
    year?.toString(),
    runtimeMinutes?.let {
        if (it >= 60) stringResource(R.string.video_runtime_hours, it / 60, it % 60) else stringResource(R.string.video_runtime_minutes, it)
    },
    genres.take(3).joinToString(", ").ifEmpty { null },
    rating?.let { "★ %.1f".format(it) }
).joinToString(" · ")

@Composable
private fun TitleHead(title: String, meta: String, plot: String?, plotLines: Int) {
    Text(title, color = TvColors.Text, fontSize = 32.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth(0.7f))
    if (meta.isNotEmpty()) Text(meta, color = TvColors.Muted, fontSize = 14.sp, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
    plot?.let {
        Text(it, color = TvColors.Text, fontSize = 14.sp, lineHeight = 20.sp, maxLines = plotLines, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp).fillMaxWidth(0.62f))
    }
}

@Composable
private fun <T : Any> rememberTitle(id: String, load: suspend (String) -> T): Triple<T?, Boolean, () -> Unit> {
    var value by remember(id) { mutableStateOf<T?>(null) }
    var failed by remember(id) { mutableStateOf(false) }
    var attempt by remember(id) { mutableIntStateOf(0) }
    LaunchedEffect(id, attempt) {
        failed = false
        try {
            value = load(id)
        } catch (_: java.io.IOException) {
            failed = true
        } catch (_: kotlinx.serialization.SerializationException) {
            failed = true
        }
    }
    return Triple(value, failed, { attempt++ })
}

/** Marks by hand (home's issue #101), then reads the title again: what Play starts and every
 *  bar follow from the engine. A mark that didn't get through changes nothing on screen. */
@Composable
private fun rememberMarker(reload: () -> Unit): (suspend () -> Unit) -> Unit {
    val scope = rememberCoroutineScope()
    return { work ->
        scope.launch {
            try {
                work()
            } catch (_: java.io.IOException) {
            } catch (_: ApiException) {
            }
            reload()
        }
    }
}

/** Many episodes at once are asked about first, the remote's way: the button says what it is
 *  about to do, and a second press does it. Looking away from it takes the question back. */
@Composable
private fun ConfirmedButton(label: String, question: String, modifier: Modifier = Modifier, onConfirmed: () -> Unit) {
    var asked by remember(label) { mutableStateOf(false) }
    TvButton(if (asked) question else label, modifier.onFocusChanged { if (!it.hasFocus) asked = false }) {
        if (asked) {
            asked = false
            onConfirmed()
        } else {
            asked = true
        }
    }
}

@Composable
internal fun MoviePage(video: VideoApi, nav: Navigator, id: String) {
    val (movie, failed, retry) = rememberTitle(id) { video.movie(it) }
    val mark = rememberMarker(retry)
    when {
        movie == null && failed -> PageMessage(stringResource(R.string.video_load_failed), stringResource(R.string.video_retry), retry)
        movie == null -> PageMessage(stringResource(R.string.video_loading))
        else -> Backdrop(video, movie.backdrop) {
            TitleList(top = 56.dp, bottom = 28.dp) {
                item(key = "head") {
                    Column(Modifier.padding(horizontal = PageGutter)) {
                        TitleHead(movie.title, metaLine(movie.year, movie.runtimeMinutes, movie.genres, movie.rating), movie.plot, 5)
                        Spacer(Modifier.height(18.dp))
                        val started = (movie.progress?.position ?: 0.0) > 0 && movie.progress?.watched != true
                        Row {
                            TvButton(
                                stringResource(if (started) R.string.video_resume else R.string.video_play),
                                Modifier.remembersFocus("play", isDefault = true),
                                primary = true,
                                icon = CoreR.drawable.ic_play
                            ) { nav.push(VideoRoute.Play(movie.playId ?: movie.id)) }
                            if (started) {
                                Spacer(Modifier.width(12.dp))
                                TvButton(stringResource(R.string.video_start_over), Modifier.remembersFocus("over")) { nav.push(VideoRoute.Play(movie.id, fromStart = true)) }
                            }
                            // Seen at the cinema, or to be watched again: the film with every part of it.
                            Spacer(Modifier.width(12.dp))
                            val watched = movie.progress?.watched == true
                            TvButton(stringResource(if (watched) R.string.video_mark_unwatched else R.string.video_mark_watched), Modifier.remembersFocus("mark")) {
                                mark {
                                    if (movie.marksAll) video.markAll(Kind.MOVIES, movie.id, !watched)
                                    else video.markEach(
                                        if (movie.parts.size > 1) movie.parts.map { MarkTarget(it.id, it.progress?.duration) }
                                        else listOf(MarkTarget(movie.playId ?: movie.id, movie.progress?.duration ?: movie.runtimeMinutes?.let { it * 60.0 })),
                                        !watched
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
                // A film in several files: its parts, like a season's episodes — named and pictured
                // as TMDB's episodes when the film is a miniseries there.
                if (movie.parts.size > 1) {
                    item(key = "parts") {
                        Column(Modifier.padding(bottom = 18.dp)) {
                            Text(stringResource(R.string.video_parts), color = TvColors.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = PageGutter).padding(bottom = 10.dp))
                            LazyRow(state = rememberLazyListState(), contentPadding = PaddingValues(horizontal = PageGutter), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                items(movie.parts, key = { it.id }) { part ->
                                    val number = stringResource(R.string.video_part, part.part)
                                    PosterCard(
                                        title = part.title ?: number,
                                        picture = part.still?.let(video::absolute),
                                        focusKey = "part/${part.id}",
                                        width = 208.dp,
                                        height = 117.dp,
                                        subtitle = (if (part.title != null) number else "") +
                                            if (part.progress?.watched == true) (if (part.title != null) " · " else "") + stringResource(R.string.video_watched) else "",
                                        progress = part.progress.fraction(),
                                        art = PosterArt.MOVIE
                                    ) { nav.push(VideoRoute.Play(part.id)) }
                                }
                            }
                        }
                    }
                }
                item(key = "people") { CastAndCrewRow(video, nav, movie.cast, movie.crew) }
                val set = movie.set
                if (set != null && set.films.size > 1) {
                    item(key = "set") {
                        PosterRow(set.name, set.films.map { film ->
                            RowCard("set/${film.id}", film.title, film.poster?.let(video::absolute), film.year?.toString(), film.progress.fraction()) {
                                nav.push(VideoRoute.MoviePage(film.id))
                            }
                        })
                    }
                }
            }
            RestoreFocus(true)
        }
    }
}

@Composable
internal fun ShowPage(video: VideoApi, nav: Navigator, id: String) {
    val (show, failed, retry) = rememberTitle(id) { video.show(it) }
    var chosen by rememberSaveable(id) { mutableStateOf<Int?>(null) }
    /** The episode the remote was on last: the one its Mark button is about. */
    var pointed by remember(id) { mutableStateOf<String?>(null) }
    val mark = rememberMarker(retry)
    when {
        show == null && failed -> PageMessage(stringResource(R.string.video_load_failed), stringResource(R.string.video_retry), retry)
        show == null -> PageMessage(stringResource(R.string.video_loading))
        else -> Backdrop(video, show.backdrop) {
            val next = show.nextUp
            // Opens on the season you're up to.
            val current = show.seasons.firstOrNull { it.number == (chosen ?: next?.season) } ?: show.seasons.firstOrNull()
            TitleList(top = 34.dp, bottom = 24.dp) {
                item(key = "head") {
                    Column(Modifier.padding(horizontal = PageGutter)) {
                        TitleHead(show.title, metaLine(show.year, null, show.genres, show.rating), show.plot, 3)
                        Spacer(Modifier.height(14.dp))
                        if (next != null) {
                            val code = stringResource(R.string.video_banner_code, next.season, next.episode)
                            TvButton(
                                stringResource(if (next.position > 0) R.string.video_continue else R.string.video_play) + " · " + code,
                                Modifier.remembersFocus("play", isDefault = true),
                                primary = true,
                                icon = CoreR.drawable.ic_play
                            ) { nav.push(VideoRoute.Play(next.id)) }
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
                if (show.seasons.size > 1) {
                    item(key = "seasons") {
                        LazyRow(contentPadding = PaddingValues(horizontal = PageGutter), horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                            items(show.seasons, key = { it.number }) { season ->
                                TvButton(
                                    stringResource(R.string.video_season, season.number),
                                    Modifier.remembersFocus("season/${season.number}"),
                                    primary = season.number == current?.number
                                ) { chosen = season.number }
                            }
                        }
                    }
                }
                // The season on screen, all of it: watched somewhere else, or to be seen again.
                current?.takeIf { it.episodes.isNotEmpty() }?.let { season ->
                    item(key = "season-mark/${season.number}") {
                        val seen = season.episodes.count { it.progress?.watched == true }
                        val all = seen == season.episodes.size
                        Row(Modifier.padding(horizontal = PageGutter).padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.video_season_seen, seen, season.episodes.size), color = TvColors.Muted, fontSize = 13.sp)
                            Spacer(Modifier.width(14.dp))
                            ConfirmedButton(
                                stringResource(if (all) R.string.video_mark_season_unwatched else R.string.video_mark_season_watched, season.number),
                                pluralStringResource(R.plurals.video_mark_confirm, season.episodes.size, season.episodes.size),
                                Modifier.remembersFocus("season-mark")
                            ) {
                                mark {
                                    if (show.marksAll) video.markAll(Kind.SHOWS, show.id, !all, season.number)
                                    else video.markEach(season.episodes.map { MarkTarget(it.id, it.progress?.duration ?: it.runtimeMinutes?.let { minutes -> minutes * 60.0 }) }, !all)
                                }
                            }
                        }
                    }
                }
                current?.let { season ->
                    item(key = "episodes/${season.number}") {
                        LazyRow(state = rememberLazyListState(), contentPadding = PaddingValues(horizontal = PageGutter), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(season.episodes, key = { it.id }) { episode ->
                                PosterCard(
                                    title = episode.title ?: stringResource(R.string.video_episode_untitled, episode.episode),
                                    picture = episode.still?.let(video::absolute),
                                    focusKey = "episode/${episode.id}",
                                    width = 208.dp,
                                    height = 117.dp,
                                    subtitle = stringResource(R.string.video_banner_code, season.number, episode.episode) +
                                        if (episode.progress?.watched == true) " · " + stringResource(R.string.video_watched) else "",
                                    progress = episode.progress.fraction(),
                                    art = PosterArt.SHOW,
                                    isDefault = next == null && episode === season.episodes.first(),
                                    modifier = Modifier.onFocusChanged { if (it.hasFocus) pointed = episode.id }
                                ) { nav.push(VideoRoute.Play(episode.id)) }
                            }
                        }
                    }
                    // One episode: the one the remote was on last (the next one up, until it has
                    // been on any), named on the button so there is no doubt which.
                    val episode = season.episodes.firstOrNull { it.id == pointed } ?: season.episodes.firstOrNull { it.id == next?.id } ?: season.episodes.firstOrNull()
                    if (episode != null) {
                        item(key = "episode-mark/${season.number}") {
                            val watched = episode.progress?.watched == true
                            Row(Modifier.padding(horizontal = PageGutter).padding(top = 12.dp)) {
                                TvButton(
                                    stringResource(R.string.video_banner_code, season.number, episode.episode) + " · " +
                                        stringResource(if (watched) R.string.video_mark_unwatched else R.string.video_mark_watched),
                                    Modifier.remembersFocus("episode-mark")
                                ) {
                                    mark {
                                        video.markEach(listOf(MarkTarget(episode.id, episode.progress?.duration ?: episode.runtimeMinutes?.let { it * 60.0 })), !watched)
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "people") {
                    Spacer(Modifier.height(22.dp))
                    CastAndCrewRow(video, nav, show.cast, show.crew)
                }
            }
            RestoreFocus(true)
        }
    }
}

/** Scrolls only as far as it must to show what took focus. */
@OptIn(ExperimentalFoundationApi::class)
private val JustEnough = object : BringIntoViewSpec {}

/**
 * A title page's list, scrolling up and down only as far as focus needs. A TV's own lists pull
 * whatever takes focus up to a third of the screen: a set's page, whose films row has focus from
 * the start, and a film with a long plot (Pitch Black), whose Play button sits lower, opened
 * with the title above the screen. Rows inside keep the TV's own way of scrolling sideways.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TitleList(top: Dp, bottom: Dp, content: LazyListScope.() -> Unit) {
    val sideways = LocalBringIntoViewSpec.current
    CompositionLocalProvider(LocalBringIntoViewSpec provides JustEnough) {
        LazyColumn(state = rememberLazyListState(), contentPadding = PaddingValues(top = top, bottom = bottom)) {
            object : LazyListScope by this {
                override fun item(key: Any?, contentType: Any?, content: @Composable LazyItemScope.() -> Unit) =
                    this@LazyColumn.item(key, contentType) { CompositionLocalProvider(LocalBringIntoViewSpec provides sideways) { content() } }
                override fun items(count: Int, key: ((Int) -> Any)?, contentType: (Int) -> Any?, itemContent: @Composable LazyItemScope.(Int) -> Unit) =
                    this@LazyColumn.items(count, key, contentType) { CompositionLocalProvider(LocalBringIntoViewSpec provides sideways) { itemContent(it) } }
            }.content()
        }
    }
}

@Composable
internal fun SetPage(video: VideoApi, nav: Navigator, id: String) {
    val (set, failed, retry) = rememberTitle(id) { video.set(it) }
    when {
        set == null && failed -> PageMessage(stringResource(R.string.video_load_failed), stringResource(R.string.video_retry), retry)
        set == null -> PageMessage(stringResource(R.string.video_loading))
        else -> Backdrop(video, set.backdrop) {
            TitleList(top = 44.dp, bottom = 28.dp) {
                item(key = "head") {
                    Column(Modifier.padding(horizontal = PageGutter).padding(bottom = 22.dp)) {
                        TitleHead(set.name, pluralStringResource(R.plurals.video_set_films, set.films.size, set.films.size), set.overview, 4)
                    }
                }
                item(key = "films") {
                    PosterRow(stringResource(R.string.video_movies), set.films.map { film ->
                        RowCard("film/${film.id}", film.title, film.poster?.let(video::absolute), film.year?.toString(), film.progress.fraction()) {
                            nav.push(VideoRoute.MoviePage(film.id))
                        }
                    }, defaultFocus = true)
                }
            }
            RestoreFocus(true)
        }
    }
}

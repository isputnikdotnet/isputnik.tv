package net.isputnik.tv.video

import kotlinx.serialization.Serializable
import net.isputnik.tv.core.ApiClient
import net.isputnik.tv.core.ApiException
import net.isputnik.tv.player.PlaySource
import net.isputnik.tv.player.SideSubtitle
import java.net.URLEncoder

// What the engine answers (isputnik.video, through home's gateway). Only what the app
// uses: anything else in an answer is ignored, so a newer engine can't break an older TV.

@Serializable data class Status(val enabled: Boolean = false)
@Serializable data class Page<T>(val items: List<T> = emptyList(), val total: Int = 0)
@Serializable data class ShowRef(val id: String, val title: String)
@Serializable data class Progress(val position: Double = 0.0, val duration: Double? = null, val watched: Boolean = false)

/** A film or show in a list of one kind. Where this person is in it rides along from engine
 *  0.32: a film's place, a show's count of episodes seen; an older engine says neither, and
 *  the poster is plain. */
@Serializable
data class Summary(
    val id: String, val title: String, val year: Int? = null, val poster: String? = null,
    val progress: Progress? = null, val episodes: Int = 0, val watchedEpisodes: Int? = null, val started: Boolean = false,
    /** Which library it is in, so the list under the rows can be one per library. */
    val libraryId: String? = null
)

@Serializable
data class ContinueItem(
    val id: String, val type: String, val title: String, val show: ShowRef? = null,
    val season: Int? = null, val episode: Int? = null,
    val position: Double = 0.0, val duration: Double? = null, val resume: Boolean = true
)
@Serializable data class ContinueList(val items: List<ContinueItem> = emptyList())

@Serializable
data class Episode(
    val id: String, val episode: Int, val title: String? = null, val plot: String? = null,
    val runtimeMinutes: Int? = null, val progress: Progress? = null, val still: String? = null
)
@Serializable data class Season(val number: Int, val episodes: List<Episode> = emptyList())
@Serializable data class NextUp(val id: String, val season: Int, val episode: Int, val title: String? = null, val position: Double = 0.0)

/** Someone in a title (engine 0.26+): the character played, or the job — director, writer,
 *  composer, creator. */
@Serializable data class Credit(val id: String, val name: String, val role: String? = null, val photo: String? = null)

@Serializable
data class Show(
    val id: String, val title: String, val year: Int? = null, val plot: String? = null,
    val genres: List<String> = emptyList(), val rating: Double? = null,
    val poster: String? = null, val backdrop: String? = null,
    val seasons: List<Season> = emptyList(), val nextUp: NextUp? = null,
    val cast: List<Credit> = emptyList(), val crew: List<Credit> = emptyList(),
    /** A whole show or season can be marked in one call (engine 0.32+). */
    val marksAll: Boolean = false
)

/** One file of a film in several (engine 0.14+); a miniseries kept as a film names each part as
 *  its TMDB episode (engine 0.24+). The first part's id is the film's own. */
@Serializable
data class Part(
    val id: String, val part: Int, val title: String? = null, val plot: String? = null,
    val still: String? = null, val progress: Progress? = null
)

@Serializable data class SetFilm(val id: String, val title: String, val year: Int? = null, val poster: String? = null, val progress: Progress? = null)
@Serializable data class MovieSet(val id: String, val name: String, val films: List<SetFilm> = emptyList())

@Serializable
data class Movie(
    val id: String, val title: String, val year: Int? = null, val plot: String? = null,
    val genres: List<String> = emptyList(), val runtimeMinutes: Int? = null, val rating: Double? = null,
    val poster: String? = null, val backdrop: String? = null,
    val progress: Progress? = null, val set: MovieSet? = null,
    /** What Play starts: the film, or the part this person has got to (engine 0.14+). */
    val playId: String? = null,
    val parts: List<Part> = emptyList(),
    val cast: List<Credit> = emptyList(), val crew: List<Credit> = emptyList(),
    /** Every part can be marked in one call (engine 0.32+). */
    val marksAll: Boolean = false
)

/** GET /people?q= — someone a search found. */
@Serializable data class PersonSummary(val id: String, val name: String, val photo: String? = null, val titles: Int = 0)
@Serializable data class PeopleList(val people: List<PersonSummary> = emptyList())

/** One of a person's titles, with the parts they played or the jobs they did in it. */
@Serializable
data class PersonTitle(
    val kind: String, val id: String, val title: String, val year: Int? = null, val poster: String? = null,
    val characters: List<String> = emptyList(), val jobs: List<String> = emptyList()
)

/** GET /people/:id — someone, and what of theirs this person may see. */
@Serializable data class Person(val id: String, val name: String, val photo: String? = null, val titles: List<PersonTitle> = emptyList())

@Serializable data class SetSummary(val id: String, val name: String, val films: Int = 0, val poster: String? = null)
@Serializable
data class SetDetail(
    val id: String, val name: String, val overview: String? = null, val backdrop: String? = null,
    val films: List<SetFilm> = emptyList()
)

/** One row of the video page as home keeps it (home 4.63+): a question, never a list of
 *  titles. A type this app doesn't know is skipped, so a newer home can't break an older TV. */
@Serializable
data class HomeRow(
    val id: String, val type: String, val title: String? = null, val hidden: Boolean = false,
    val kind: String = "all", val libraries: List<String> = emptyList(), val genres: List<String> = emptyList(),
    val sort: String = "added", val collectionId: String? = null
)
@Serializable data class HomeLayout(val rows: List<HomeRow> = emptyList())
/** A film or show in a list that holds both: the engine's /titles, My list, a Collection row. */
@Serializable
data class ListedTitle(
    val kind: String, val id: String, val title: String, val year: Int? = null, val poster: String? = null,
    val progress: Progress? = null, val episodes: Int = 0, val watchedEpisodes: Int? = null, val started: Boolean = false
)
@Serializable data class TitleList(val name: String? = null, val items: List<ListedTitle> = emptyList())
@Serializable data class LibraryRef(val id: String, val name: String, val kind: String? = null)
@Serializable data class LibraryList(val libraries: List<LibraryRef> = emptyList())

@Serializable data class Busy(val limit: Int = 0, val reason: String? = null, val title: String? = null)
/** The picture's rung (engine 0.31+): `current` is the height the converted copy is held to,
 *  null for no cap; an older engine says nothing. */
@Serializable data class PlayQuality(val current: Int? = null, val allowed: List<Int?> = emptyList(), val network: String? = null)
@Serializable data class Playback(val mode: String = "none", val url: String? = null, val original: String? = null, val busy: Busy? = null, val quality: PlayQuality? = null)

@Serializable
data class PlayInfo(
    val id: String, val title: String, val show: ShowRef? = null, val season: Int? = null, val episode: Int? = null,
    val available: Boolean = true, val playback: Playback = Playback(), val resumeAt: Double = 0.0,
    val audioTracks: List<AudioTrack> = emptyList(), val subtitleTracks: List<SubtitleTrack> = emptyList(),
    val markers: Markers? = null, val next: NextTitle? = null
) {
    /** The file first, the converted copy as the way out: this app decides per device what it
     *  decodes. An engine older than 0.13 names no original, and its own choice is played.
     *  A busy server has no copy to offer. */
    fun source(absolute: (String) -> String): PlaySource {
        val original = playback.original ?: playback.url.takeIf { playback.mode == "direct" }
        val converted = playback.url.takeIf { it != original && playback.busy == null }
        val subtitles = subtitleTracks.filter { it.kind == "text" && it.url != null }.map { SideSubtitle(it.id, absolute(it.url!!), it.language) }
        return PlaySource(original?.let(absolute), converted?.let(absolute), (resumeAt * 1000).toLong(), subtitles)
    }

    fun heading(): String = show?.title?.let { "$it · $title" } ?: title
}

@Serializable private data class ProgressBody(val position: Double, val duration: Double?, val watched: Boolean? = null)
@Serializable private data class WatchedBody(val watched: Boolean, val season: Int? = null)

/** Something marked watched or not by hand: its id, and how long it is when that is known. */
data class MarkTarget(val id: String, val duration: Double?)

/** The engine's own sort names. */
enum class Sort(val query: String, val label: Int) {
    ADDED("added", R.string.video_sort_added),
    TITLE("title", R.string.video_sort_title),
    YEAR("year", R.string.video_sort_year)
}

enum class Kind(val path: String) { MOVIES("movies"), SHOWS("shows") }

class VideoApi(val api: ApiClient) {
    suspend fun status(): Status = api.get("/api/video/status")
    suspend fun continueWatching(): List<ContinueItem> = api.get<ContinueList>("$BASE/continue").items
    suspend fun show(id: String): Show = api.get("$BASE/shows/$id")
    suspend fun movie(id: String): Movie = api.get("$BASE/movies/$id")
    suspend fun person(id: String): Person = api.get("$BASE/people/${URLEncoder.encode(id, "UTF-8")}")
    /** People whose name has the words; none from an engine before 0.26, which has no people. */
    suspend fun people(text: String): List<PersonSummary> = try {
        api.get<PeopleList>("$BASE/people?q=${URLEncoder.encode(text, "UTF-8")}&limit=20").people
    } catch (_: ApiException) {
        emptyList()
    }
    /** `audio`: the sound track wanted; `subtitle`: an image subtitle to burn in. Both change
     *  only the converted copy `playback.url` names. */
    suspend fun play(id: String, audio: Int? = null, subtitle: String? = null): PlayInfo {
        val query = listOfNotNull(audio?.let { "audio=$it" }, subtitle?.let { "subtitle=$it" }).joinToString("&")
        return api.get("$BASE/play/$id" + if (query.isEmpty()) "" else "?$query")
    }
    suspend fun sets(): List<SetSummary> = api.get<Page<SetSummary>>("$BASE/sets").items

    /** The rows this person's video page shows (their own, else the household's); null from a
     *  home before 4.63, which had no such thing. */
    suspend fun homeLayout(): HomeLayout? = try {
        api.get("/api/video/home")
    } catch (e: ApiException) {
        if (e.code == 404) null else throw e
    }

    /** What a titles row asks for, films and shows together (engine 0.19+). */
    suspend fun titles(row: HomeRow, size: Int = ROW_SIZE): List<ListedTitle> {
        val query = buildList {
            add("pageSize=$size")
            add("sort=${row.sort}")
            if (row.kind != "all") add("kind=${row.kind}")
            if (row.libraries.isNotEmpty()) add("libraries=" + URLEncoder.encode(row.libraries.joinToString(","), "UTF-8"))
            if (row.genres.isNotEmpty()) add("genres=" + URLEncoder.encode(row.genres.joinToString(","), "UTF-8"))
        }.joinToString("&")
        return api.get<Page<ListedTitle>>("$BASE/titles?$query").items
    }

    suspend fun myList(): List<ListedTitle> = api.get<TitleList>("/api/video/my-list").items
    suspend fun collectionRow(id: String): TitleList = api.get("/api/video/home/collections/${URLEncoder.encode(id, "UTF-8")}")
    suspend fun libraries(): List<LibraryRef> = api.get<LibraryList>("$BASE/libraries").libraries
    suspend fun set(id: String): SetDetail = api.get("$BASE/sets/$id")

    suspend fun list(kind: Kind, sort: Sort): List<Summary> {
        val out = mutableListOf<Summary>()
        var page = 1
        while (true) {
            val answer = api.get<Page<Summary>>("$BASE/${kind.path}?sort=${sort.query}&pageSize=200&page=$page")
            out += answer.items
            if (answer.items.isEmpty() || out.size >= answer.total) return out
            page++
        }
    }

    suspend fun search(kind: Kind, text: String): List<Summary> =
        api.get<Page<Summary>>("$BASE/${kind.path}?q=${URLEncoder.encode(text, "UTF-8")}&pageSize=60").items

    suspend fun saveProgress(id: String, position: Double, duration: Double?, watched: Boolean? = null) {
        val body = api.json.encodeToString(ProgressBody.serializer(), ProgressBody(position, duration, watched))
        api.send("PUT", "$BASE/progress/$id", body)
    }

    /** Marks a whole show, one season of it, or a film with every part, watched or never
     *  seen (engine 0.32+, which a title says with `marksAll`). */
    suspend fun markAll(kind: Kind, id: String, watched: Boolean, season: Int? = null) {
        val body = api.json.encodeToString(WatchedBody.serializer(), WatchedBody(watched, season))
        api.send("PUT", "$BASE/watched/${kind.path}/$id", body)
    }

    /** The same one at a time, for a single episode — and for an engine before 0.32. Watched:
     *  each at its end, the last of them last, so what follows is next. Not watched: back at
     *  the start, the first of them last, so it is the one to play. */
    suspend fun markEach(targets: List<MarkTarget>, watched: Boolean) {
        for (target in if (watched) targets else targets.reversed()) {
            saveProgress(target.id, if (watched) target.duration ?: 0.0 else 0.0, target.duration, watched)
        }
    }

    /** Takes the show (asked by any of its episodes) or the film off Continue watching for
     *  this person, keeping the place in it (engine 0.34+). Playing it again brings it back. */
    suspend fun removeFromContinue(id: String) {
        api.send("DELETE", "$BASE/continue/$id")
    }

    /** The engine would stop a conversion nobody reads after a minute; this saves that minute. */
    suspend fun stopConverting(id: String) {
        api.send("DELETE", "$BASE/hls/$id")
    }

    /** A show's poster stands in for its episodes, which have none of their own in this list. */
    fun posterOf(item: ContinueItem): String = api.absolute("$BASE/art/${item.show?.id ?: item.id}/poster")
    /** A film's or show's poster by its id, as the engine serves its art. */
    fun posterOf(id: String): String = api.absolute("$BASE/art/$id/poster")
    fun absolute(path: String): String = api.absolute(path)

    companion object {
        private const val BASE = "/video/api"
        /** About what a row shows before it has to scroll a long way. */
        const val ROW_SIZE = 30
    }
}

/** 1:05:09 or 4:07: a place in a film, as a player shows it. */
fun formatPlayTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = (total % 60).toString().padStart(2, '0')
    return if (hours > 0) "$hours:${minutes.toString().padStart(2, '0')}:$seconds" else "$minutes:$seconds"
}

/** Whole minutes still to watch; at least 1 while anything is left, null when it can't be said. */
fun minutesLeft(position: Double, duration: Double?): Int? {
    if (duration == null || duration <= 0 || position >= duration) return null
    return kotlin.math.ceil((duration - position) / 60).toInt().coerceAtLeast(1)
}

/** How far through, 0–1; null when there's nothing to draw. */
fun fractionOf(position: Double, duration: Double?): Float? =
    if (duration != null && duration > 0 && position > 0) (position / duration).toFloat().coerceIn(0f, 1f) else null

/** Less than this in is a peek, not a place to come back to (the engine's RESUME_MIN_S). */
private const val RESUME_MIN_S = 30.0

/** What a poster says about where this person is in a title, and nothing for one never
 *  started: a bar for a film left part-way or a show part seen, a check for one finished, a
 *  count of episodes still to see on a show that is started. */
data class WatchMark(val fraction: Float? = null, val watched: Boolean = false, val unwatched: Int? = null)

/** `watchedEpisodes` is only ever said of a show; a film has `progress`. */
fun watchMark(progress: Progress?, episodes: Int, watchedEpisodes: Int?, started: Boolean): WatchMark {
    if (watchedEpisodes != null) {
        if (episodes <= 0) return WatchMark()
        if (watchedEpisodes >= episodes) return WatchMark(watched = true)
        val left = if (started || watchedEpisodes > 0) episodes - watchedEpisodes else null
        return WatchMark(fraction = if (watchedEpisodes > 0) watchedEpisodes.toFloat() / episodes else null, unwatched = left)
    }
    if (progress == null) return WatchMark()
    if (progress.watched) return WatchMark(watched = true)
    return WatchMark(fraction = if (progress.position >= RESUME_MIN_S) fractionOf(progress.position, progress.duration) else null)
}

fun Summary.watchMark(): WatchMark = watchMark(progress, episodes, watchedEpisodes, started)
fun ListedTitle.watchMark(): WatchMark = watchMark(progress, episodes, watchedEpisodes, started)

fun Progress?.fraction(): Float? = when {
    this == null -> null
    watched -> 1f
    else -> fractionOf(position, duration)
}

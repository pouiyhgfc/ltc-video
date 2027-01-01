package nl.ltc.video

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore.Video.Media

data class Video(val id: Long, val naam: String, val map: String, val duur: Long, val grootte: Long, val toegevoegd: Long) {
    val uri: Uri get() = ContentUris.withAppendedId(Media.EXTERNAL_CONTENT_URI, id)
}

/** Alle video's die Android kent, nieuwste eerst. Welke je ziet, bepaalt de mappenkeuze. */
fun ContentResolver.leesVideos(): List<Video> {
    val velden = arrayOf(Media._ID, Media.DISPLAY_NAME, Media.RELATIVE_PATH, Media.DURATION, Media.SIZE, Media.DATE_ADDED)
    return query(Media.EXTERNAL_CONTENT_URI, velden, null, null, "${Media.DATE_ADDED} DESC, ${Media._ID} DESC")?.use { c ->
        buildList(c.count) {
            while (c.moveToNext()) add(Video(c.getLong(0), c.getString(1).orEmpty(), c.getString(2).orEmpty(), c.getLong(3), c.getLong(4), c.getLong(5) * 1000))
        }
    }.orEmpty()
}

/** "Film.2024.1080p.mkv" wordt "Film.2024.1080p" */
fun titelVan(naam: String): String = naam.substringBeforeLast('.').ifEmpty { naam }

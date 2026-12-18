package com.lfa.bbplaybook.media

import android.content.ContentUris
import android.content.Context
import android.media.AudioManager
import android.provider.MediaStore
import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.roundToInt

internal class PlayBookAudioController(context: Context) {
    private val audioManager: AudioManager? = runCatching {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }.getOrNull()

    fun readVolumeFraction(): Float {
        return runCatching {
            val am = audioManager ?: return 0.7f
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val current = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
            current.toFloat() / max.toFloat()
        }.getOrDefault(0.7f)
    }

    fun setVolumeFraction(fraction: Float): Float {
        val clamped = fraction.coerceIn(0f, 1f)
        return runCatching {
            val am = audioManager ?: return clamped
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = (clamped * max).roundToInt().coerceIn(0, max)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            target.toFloat() / max.toFloat()
        }.getOrDefault(clamped)
    }

    fun setMuted(muted: Boolean, restoreFraction: Float): Float {
        return if (muted) {
            setVolumeFraction(0f)
        } else {
            val safeRestore = if (restoreFraction < 0.1f) 0.55f else restoreFraction
            setVolumeFraction(safeRestore)
        }
    }
}

internal object MediaStoreAudioScanner {
    private val deviceAccents = listOf(
        Color(0xFF00A8E8),
        Color(0xFF2ECC71),
        Color(0xFFE88B28),
        Color(0xFF38BDF8),
        Color(0xFF60A5FA)
    )

    fun scanDeviceAudioTracks(context: Context, maxTracks: Int = 40): List<MediaTrack> {
        return runCatching {
            val resolver = context.contentResolver ?: return emptyList()
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.YEAR,
                MediaStore.Audio.Media.TRACK
            )
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
            val sortOrder = "${MediaStore.Audio.Media.ALBUM} ASC, ${MediaStore.Audio.Media.TRACK} ASC"

            val found = mutableListOf<MediaTrack>()
            val artKinds = ProceduralArtKind.entries
            resolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
                val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)

                var idx = 0
                while (cursor.moveToNext() && idx < maxTracks) {
                    val mediaId = if (idCol >= 0) cursor.getLong(idCol) else continue
                    val rawTitle = if (titleCol >= 0) cursor.getString(titleCol) else null
                    val title = rawTitle?.takeIf { it.isNotBlank() } ?: continue
                    val rawArtist = if (artistCol >= 0) cursor.getString(artistCol) else null
                    val artist = rawArtist?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Artist"
                    val rawAlbum = if (albumCol >= 0) cursor.getString(albumCol) else null
                    val album = rawAlbum?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Device Library"
                    val durMs = if (durCol >= 0) cursor.getLong(durCol) else 0L
                    val durSec = (durMs / 1000L).toInt().coerceAtLeast(15)
                    val rawYear = if (yearCol >= 0) cursor.getInt(yearCol) else 0
                    val year = if (rawYear > 1900) rawYear.toString() else "Local"
                    val rawTrack = if (trackCol >= 0) cursor.getInt(trackCol) % 1000 else 0
                    val trackNum = if (rawTrack > 0) rawTrack else (idx + 1)

                    val uri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        mediaId
                    ).toString()

                    val hash = abs(album.hashCode())
                    found.add(
                        MediaTrack(
                            id = "device_$mediaId",
                            trackNumber = trackNum,
                            title = title,
                            artist = artist,
                            album = album,
                            durationSec = durSec,
                            bitrate = "Device Audio",
                            year = year,
                            artKind = artKinds[hash % artKinds.size],
                            accentColor = deviceAccents[hash % deviceAccents.size],
                            isDeviceMedia = true,
                            contentUri = uri
                        )
                    )
                    idx += 1
                }
            }
            found
        }.getOrDefault(emptyList())
    }
}

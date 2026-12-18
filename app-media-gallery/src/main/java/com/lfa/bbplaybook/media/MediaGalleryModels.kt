package com.lfa.bbplaybook.media

import androidx.compose.ui.graphics.Color

enum class MediaMode(val label: String) {
    PHOTOS("Photos"),
    MUSIC("Music"),
    VIDEOS("Videos")
}

enum class PhotoAlbum(val label: String) {
    ALL("All"),
    CAMERA_ROLL("Camera Roll"),
    WALLPAPERS("Wallpapers"),
    FAVORITES("Favorites")
}

enum class ProceduralArtKind {
    OBSIDIAN_ARC,
    TORONTO_SKYLINE,
    ALPINE_DUSK,
    STUDIO_CHROME_SPHERE,
    GLASS_ATRIUM,
    COASTAL_HORIZON,
    QNX_NEURAL_WAVE,
    CARBON_PRISM,
    BRIDGE_NOCTURNE,
    AURORA_RIDGE,
    BRUSHED_TITANIUM,
    STUDIO_MONO_GEOMETRY
}

data class MediaPhoto(
    val id: String,
    val title: String,
    val album: PhotoAlbum,
    val isFavorite: Boolean,
    val resolution: String,
    val dateTaken: String,
    val cameraInfo: String,
    val fileSize: String,
    val artKind: ProceduralArtKind
)

data class MediaTrack(
    val id: String,
    val trackNumber: Int,
    val title: String,
    val artist: String,
    val album: String,
    val durationSec: Int,
    val bitrate: String,
    val year: String,
    val artKind: ProceduralArtKind,
    val accentColor: Color,
    val isDeviceMedia: Boolean = false,
    val contentUri: String? = null
)

data class MediaVideo(
    val id: String,
    val title: String,
    val subtitle: String,
    val durationSec: Int,
    val resolutionTag: String,
    val fpsTag: String,
    val fileSize: String,
    val dateLabel: String,
    val artKind: ProceduralArtKind,
    val accentColor: Color
)

object MediaSampleCatalog {
    val initialPhotos: List<MediaPhoto> = listOf(
        MediaPhoto(
            id = "ph_01",
            title = "QNX Horizon Arc",
            album = PhotoAlbum.WALLPAPERS,
            isFavorite = true,
            resolution = "2048 × 1280",
            dateTaken = "Oct 14, 2024",
            cameraInfo = "PlayBook Studio Render",
            fileSize = "2.4 MB",
            artKind = ProceduralArtKind.OBSIDIAN_ARC
        ),
        MediaPhoto(
            id = "ph_02",
            title = "Financial District Dusk",
            album = PhotoAlbum.CAMERA_ROLL,
            isFavorite = true,
            resolution = "2560 × 1600",
            dateTaken = "Oct 11, 2024",
            cameraInfo = "5.0 MP • f/2.4 • ISO 125",
            fileSize = "3.8 MB",
            artKind = ProceduralArtKind.TORONTO_SKYLINE
        ),
        MediaPhoto(
            id = "ph_03",
            title = "Cobalt Alpine Reflection",
            album = PhotoAlbum.CAMERA_ROLL,
            isFavorite = false,
            resolution = "2560 × 1600",
            dateTaken = "Oct 08, 2024",
            cameraInfo = "5.0 MP • f/2.2 • ISO 80",
            fileSize = "4.1 MB",
            artKind = ProceduralArtKind.ALPINE_DUSK
        ),
        MediaPhoto(
            id = "ph_04",
            title = "Chrome Sphere Study",
            album = PhotoAlbum.WALLPAPERS,
            isFavorite = true,
            resolution = "1920 × 1200",
            dateTaken = "Oct 05, 2024",
            cameraInfo = "Studio Key Light 5600K",
            fileSize = "1.9 MB",
            artKind = ProceduralArtKind.STUDIO_CHROME_SPHERE
        ),
        MediaPhoto(
            id = "ph_05",
            title = "Steel Atrium Canopy",
            album = PhotoAlbum.CAMERA_ROLL,
            isFavorite = false,
            resolution = "2560 × 1600",
            dateTaken = "Oct 03, 2024",
            cameraInfo = "5.0 MP • f/2.4 • ISO 100",
            fileSize = "3.2 MB",
            artKind = ProceduralArtKind.GLASS_ATRIUM
        ),
        MediaPhoto(
            id = "ph_06",
            title = "Amber Pacific Swell",
            album = PhotoAlbum.CAMERA_ROLL,
            isFavorite = true,
            resolution = "2560 × 1600",
            dateTaken = "Sep 29, 2024",
            cameraInfo = "5.0 MP • f/2.4 • ISO 64",
            fileSize = "3.6 MB",
            artKind = ProceduralArtKind.COASTAL_HORIZON
        ),
        MediaPhoto(
            id = "ph_07",
            title = "Oscilloscope Ribbon",
            album = PhotoAlbum.WALLPAPERS,
            isFavorite = false,
            resolution = "2048 × 1280",
            dateTaken = "Sep 26, 2024",
            cameraInfo = "QNX Signal Lab",
            fileSize = "1.6 MB",
            artKind = ProceduralArtKind.QNX_NEURAL_WAVE
        ),
        MediaPhoto(
            id = "ph_08",
            title = "Refracted Carbon Prism",
            album = PhotoAlbum.WALLPAPERS,
            isFavorite = true,
            resolution = "2048 × 1280",
            dateTaken = "Sep 22, 2024",
            cameraInfo = "Studio Optical Rig",
            fileSize = "2.1 MB",
            artKind = ProceduralArtKind.CARBON_PRISM
        ),
        MediaPhoto(
            id = "ph_09",
            title = "Cable Bridge Nocturne",
            album = PhotoAlbum.CAMERA_ROLL,
            isFavorite = false,
            resolution = "2560 × 1600",
            dateTaken = "Sep 19, 2024",
            cameraInfo = "5.0 MP • f/2.0 • ISO 400",
            fileSize = "4.4 MB",
            artKind = ProceduralArtKind.BRIDGE_NOCTURNE
        ),
        MediaPhoto(
            id = "ph_10",
            title = "Northern Ridge Aurora",
            album = PhotoAlbum.CAMERA_ROLL,
            isFavorite = true,
            resolution = "2560 × 1600",
            dateTaken = "Sep 14, 2024",
            cameraInfo = "5.0 MP • f/2.0 • ISO 800",
            fileSize = "4.7 MB",
            artKind = ProceduralArtKind.AURORA_RIDGE
        ),
        MediaPhoto(
            id = "ph_11",
            title = "Machined Titanium Dial",
            album = PhotoAlbum.WALLPAPERS,
            isFavorite = false,
            resolution = "1920 × 1200",
            dateTaken = "Sep 10, 2024",
            cameraInfo = "Industrial Design Archive",
            fileSize = "2.0 MB",
            artKind = ProceduralArtKind.BRUSHED_TITANIUM
        ),
        MediaPhoto(
            id = "ph_12",
            title = "Monolith Rim Lighting",
            album = PhotoAlbum.CAMERA_ROLL,
            isFavorite = false,
            resolution = "2560 × 1600",
            dateTaken = "Sep 04, 2024",
            cameraInfo = "Studio Architectural",
            fileSize = "2.9 MB",
            artKind = ProceduralArtKind.STUDIO_MONO_GEOMETRY
        )
    )

    val tracks: List<MediaTrack> = listOf(
        MediaTrack(
            id = "tr_01",
            trackNumber = 1,
            title = "Waterloo Midnight Express",
            artist = "QNX Acoustic Ensemble",
            album = "Titanium Sessions",
            durationSec = 248,
            bitrate = "320 kbps AAC",
            year = "2024",
            artKind = ProceduralArtKind.OBSIDIAN_ARC,
            accentColor = Color(0xFF00A8E8)
        ),
        MediaTrack(
            id = "tr_02",
            trackNumber = 2,
            title = "Glass Corridor",
            artist = "QNX Acoustic Ensemble",
            album = "Titanium Sessions",
            durationSec = 214,
            bitrate = "320 kbps AAC",
            year = "2024",
            artKind = ProceduralArtKind.GLASS_ATRIUM,
            accentColor = Color(0xFF00A8E8)
        ),
        MediaTrack(
            id = "tr_03",
            trackNumber = 3,
            title = "Beveled Horizon",
            artist = "QNX Acoustic Ensemble",
            album = "Titanium Sessions",
            durationSec = 276,
            bitrate = "320 kbps AAC",
            year = "2024",
            artKind = ProceduralArtKind.BRUSHED_TITANIUM,
            accentColor = Color(0xFF00A8E8)
        ),
        MediaTrack(
            id = "tr_04",
            trackNumber = 4,
            title = "Northern Telemetry",
            artist = "Northbound Analog",
            album = "Aurora Broadcast",
            durationSec = 198,
            bitrate = "FLAC Lossless",
            year = "2024",
            artKind = ProceduralArtKind.AURORA_RIDGE,
            accentColor = Color(0xFF2ECC71)
        ),
        MediaTrack(
            id = "tr_05",
            trackNumber = 5,
            title = "Icefield Resonance",
            artist = "Northbound Analog",
            album = "Aurora Broadcast",
            durationSec = 263,
            bitrate = "FLAC Lossless",
            year = "2024",
            artKind = ProceduralArtKind.ALPINE_DUSK,
            accentColor = Color(0xFF2ECC71)
        ),
        MediaTrack(
            id = "tr_06",
            trackNumber = 6,
            title = "Skyline Pulse 1080",
            artist = "Metro Signal Works",
            album = "Night Architecture",
            durationSec = 229,
            bitrate = "256 kbps AAC",
            year = "2023",
            artKind = ProceduralArtKind.TORONTO_SKYLINE,
            accentColor = Color(0xFFE88B28)
        ),
        MediaTrack(
            id = "tr_07",
            trackNumber = 7,
            title = "Suspension Cables",
            artist = "Metro Signal Works",
            album = "Night Architecture",
            durationSec = 242,
            bitrate = "256 kbps AAC",
            year = "2023",
            artKind = ProceduralArtKind.BRIDGE_NOCTURNE,
            accentColor = Color(0xFFE88B28)
        ),
        MediaTrack(
            id = "tr_08",
            trackNumber = 8,
            title = "Prism Overdrive",
            artist = "Studio Cyclorama",
            album = "Optic Chrome",
            durationSec = 185,
            bitrate = "320 kbps AAC",
            year = "2024",
            artKind = ProceduralArtKind.CARBON_PRISM,
            accentColor = Color(0xFF38BDF8)
        ),
        MediaTrack(
            id = "tr_09",
            trackNumber = 9,
            title = "Specular Sphere",
            artist = "Studio Cyclorama",
            album = "Optic Chrome",
            durationSec = 254,
            bitrate = "320 kbps AAC",
            year = "2024",
            artKind = ProceduralArtKind.STUDIO_CHROME_SPHERE,
            accentColor = Color(0xFF38BDF8)
        ),
        MediaTrack(
            id = "tr_10",
            trackNumber = 10,
            title = "Pacific Dusk Reprise",
            artist = "Studio Cyclorama",
            album = "Optic Chrome",
            durationSec = 291,
            bitrate = "320 kbps AAC",
            year = "2024",
            artKind = ProceduralArtKind.COASTAL_HORIZON,
            accentColor = Color(0xFFE88B28)
        )
    )

    val videos: List<MediaVideo> = listOf(
        MediaVideo(
            id = "vid_01",
            title = "PlayBook Industrial Design Reel",
            subtitle = "Machined bezel & QNX motion showcase",
            durationSec = 142,
            resolutionTag = "1080p HD",
            fpsTag = "60 fps",
            fileSize = "128 MB",
            dateLabel = "Oct 14, 2024",
            artKind = ProceduralArtKind.BRUSHED_TITANIUM,
            accentColor = Color(0xFF00A8E8)
        ),
        MediaVideo(
            id = "vid_02",
            title = "Skyline Timelapse — Dusk to Night",
            subtitle = "Downtown architectural lighting study",
            durationSec = 215,
            resolutionTag = "1080p HD",
            fpsTag = "30 fps",
            fileSize = "194 MB",
            dateLabel = "Oct 10, 2024",
            artKind = ProceduralArtKind.TORONTO_SKYLINE,
            accentColor = Color(0xFF38BDF8)
        ),
        MediaVideo(
            id = "vid_03",
            title = "Aurora Over Alpine Ridge",
            subtitle = "High-latitude night sky capture",
            durationSec = 186,
            resolutionTag = "1080p HD",
            fpsTag = "24 fps",
            fileSize = "162 MB",
            dateLabel = "Oct 04, 2024",
            artKind = ProceduralArtKind.AURORA_RIDGE,
            accentColor = Color(0xFF2ECC71)
        ),
        MediaVideo(
            id = "vid_04",
            title = "QNX Signal Oscilloscope Live",
            subtitle = "Real-time audio telemetry visualization",
            durationSec = 98,
            resolutionTag = "720p HD",
            fpsTag = "60 fps",
            fileSize = "74 MB",
            dateLabel = "Sep 27, 2024",
            artKind = ProceduralArtKind.QNX_NEURAL_WAVE,
            accentColor = Color(0xFF00A8E8)
        ),
        MediaVideo(
            id = "vid_05",
            title = "Coastal Sunset Horizon",
            subtitle = "Widescreen ocean calm ambient clip",
            durationSec = 310,
            resolutionTag = "1080p HD",
            fpsTag = "30 fps",
            fileSize = "268 MB",
            dateLabel = "Sep 21, 2024",
            artKind = ProceduralArtKind.COASTAL_HORIZON,
            accentColor = Color(0xFFE88B28)
        ),
        MediaVideo(
            id = "vid_06",
            title = "Studio Prism Refraction Test",
            subtitle = "Optical beam dispersion in darkroom",
            durationSec = 124,
            resolutionTag = "1080p HD",
            fpsTag = "60 fps",
            fileSize = "112 MB",
            dateLabel = "Sep 15, 2024",
            artKind = ProceduralArtKind.CARBON_PRISM,
            accentColor = Color(0xFF60A5FA)
        )
    )
}

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%d:%02d".format(mins, secs)
}

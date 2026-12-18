package com.lfa.bbplaybook.media

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbplaybook.designsystem.PlayBookAppHeader
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookDivider
import com.lfa.bbplaybook.designsystem.PlayBookSplitPane
import com.lfa.bbplaybook.designsystem.PlayBookTypography
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private data class AlbumCoverSummary(
    val albumName: String,
    val artist: String,
    val year: String,
    val trackCount: Int,
    val artKind: ProceduralArtKind,
    val accentColor: Color,
    val isDeviceAlbum: Boolean
)

@Composable
fun PlayBookMediaGalleryScreen(onMinimize: () -> Unit) {
    val context = LocalContext.current
    val audioController = remember(context) { PlayBookAudioController(context) }

    var activeMode by remember { mutableStateOf(MediaMode.PHOTOS) }
    var photos by remember { mutableStateOf(MediaSampleCatalog.initialPhotos) }
    var selectedAlbum by remember { mutableStateOf(PhotoAlbum.ALL) }
    var lightboxPhotoId by remember { mutableStateOf<String?>(null) }

    // Real system volume control (AudioManager.STREAM_MUSIC)
    var systemVolume by remember { mutableFloatStateOf(audioController.readVolumeFraction()) }
    var lastNonZeroVolume by remember { mutableFloatStateOf(systemVolume.coerceAtLeast(0.55f)) }
    var isAudioMuted by remember { mutableStateOf(systemVolume <= 0.001f) }

    fun updateSystemVolume(fraction: Float) {
        val applied = audioController.setVolumeFraction(fraction)
        systemVolume = applied
        if (applied > 0.01f) {
            lastNonZeroVolume = applied
            isAudioMuted = false
        } else {
            isAudioMuted = true
        }
    }

    fun toggleSystemMute() {
        val nextMuted = !isAudioMuted
        if (nextMuted && systemVolume > 0.01f) {
            lastNonZeroVolume = systemVolume
        }
        val applied = audioController.setMuted(nextMuted, lastNonZeroVolume)
        systemVolume = applied
        isAudioMuted = nextMuted || applied <= 0.001f
    }

    // Music player state with real MediaStore audio scan merged with procedural library
    var deviceTracks by remember(context) {
        mutableStateOf(MediaStoreAudioScanner.scanDeviceAudioTracks(context))
    }
    val tracks = remember(deviceTracks) { deviceTracks + MediaSampleCatalog.tracks }
    var currentTrackIndex by remember { mutableIntStateOf(0) }
    var isMusicPlaying by remember { mutableStateOf(true) }
    var musicProgressSec by remember { mutableFloatStateOf(46f) }
    var isShuffle by remember { mutableStateOf(false) }
    var isRepeat by remember { mutableStateOf(false) }
    var selectedMusicAlbum by remember { mutableStateOf("All Albums") }

    // Video player state
    val videos = remember { MediaSampleCatalog.videos }
    var activeVideoId by remember { mutableStateOf<String?>(null) }
    var isVideoPlaying by remember { mutableStateOf(true) }
    var videoPositionSec by remember { mutableFloatStateOf(18f) }

    val safeTrackIndex = currentTrackIndex.coerceIn(0, (tracks.size - 1).coerceAtLeast(0))

    // Advance music scrubber when playing
    LaunchedEffect(isMusicPlaying, safeTrackIndex, isRepeat, isShuffle, tracks.size) {
        if (tracks.isEmpty()) return@LaunchedEffect
        while (isMusicPlaying) {
            delay(250L)
            val duration = tracks[safeTrackIndex].durationSec.toFloat().coerceAtLeast(1f)
            val next = musicProgressSec + 0.25f
            if (next >= duration) {
                if (isRepeat) {
                    musicProgressSec = 0f
                } else {
                    currentTrackIndex = if (isShuffle) {
                        ((safeTrackIndex + 3) % tracks.size)
                    } else {
                        (safeTrackIndex + 1) % tracks.size
                    }
                    musicProgressSec = 0f
                }
            } else {
                musicProgressSec = next
            }
        }
    }

    // Advance video playback when a video is open & playing
    LaunchedEffect(activeVideoId, isVideoPlaying) {
        val current = videos.find { it.id == activeVideoId } ?: return@LaunchedEffect
        while (isVideoPlaying) {
            delay(100L)
            val next = videoPositionSec + 0.1f
            videoPositionSec = if (next >= current.durationSec.toFloat()) 0f else next
        }
    }

    val subtitle = when (activeMode) {
        MediaMode.PHOTOS -> "${photos.size} items • ${selectedAlbum.label}"
        MediaMode.MUSIC -> {
            val tr = tracks[safeTrackIndex]
            if (isMusicPlaying) "Playing: ${tr.title} — ${tr.artist}" else "Paused: ${tr.title}"
        }
        MediaMode.VIDEOS -> {
            val vid = videos.find { it.id == activeVideoId }
            vid?.let { "Now Watching: ${it.title}" } ?: "${videos.size} HD clips"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.ObsidianBase)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PlayBookAppHeader(
                title = "Media",
                subtitle = subtitle,
                actions = {
                    BeveledModeSegmentedSwitch(
                        activeMode = activeMode,
                        onSelect = { mode ->
                            activeMode = mode
                            if (mode != MediaMode.PHOTOS) lightboxPhotoId = null
                        }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    BeveledChromeIconButton(
                        icon = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Minimize Media",
                        onClick = onMinimize
                    )
                }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (activeMode) {
                    MediaMode.PHOTOS -> PhotosGalleryView(
                        photos = photos,
                        selectedAlbum = selectedAlbum,
                        onSelectAlbum = { selectedAlbum = it },
                        onToggleFavorite = { id ->
                            photos = photos.map {
                                if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it
                            }
                        },
                        onOpenPhoto = { id -> lightboxPhotoId = id }
                    )

                    MediaMode.MUSIC -> MusicPlayerView(
                        tracks = tracks,
                        deviceTrackCount = deviceTracks.size,
                        currentTrackIndex = safeTrackIndex,
                        isPlaying = isMusicPlaying,
                        progressSec = musicProgressSec,
                        isShuffle = isShuffle,
                        isRepeat = isRepeat,
                        selectedAlbumFilter = selectedMusicAlbum,
                        volumeFraction = systemVolume,
                        isMuted = isAudioMuted,
                        onVolumeChange = { updateSystemVolume(it) },
                        onToggleMute = { toggleSystemMute() },
                        onRescanDeviceMedia = {
                            deviceTracks = MediaStoreAudioScanner.scanDeviceAudioTracks(context)
                            currentTrackIndex = currentTrackIndex.coerceIn(0, (deviceTracks.size + MediaSampleCatalog.tracks.size - 1).coerceAtLeast(0))
                        },
                        onSelectAlbumFilter = { selectedMusicAlbum = it },
                        onSelectTrack = { index ->
                            currentTrackIndex = index
                            musicProgressSec = 0f
                            isMusicPlaying = true
                        },
                        onTogglePlayPause = { isMusicPlaying = !isMusicPlaying },
                        onPrevious = {
                            if (musicProgressSec > 3f) {
                                musicProgressSec = 0f
                            } else {
                                currentTrackIndex = (safeTrackIndex - 1 + tracks.size) % tracks.size
                                musicProgressSec = 0f
                            }
                        },
                        onNext = {
                            currentTrackIndex = if (isShuffle) {
                                (safeTrackIndex + 3) % tracks.size
                            } else {
                                (safeTrackIndex + 1) % tracks.size
                            }
                            musicProgressSec = 0f
                        },
                        onToggleShuffle = { isShuffle = !isShuffle },
                        onToggleRepeat = { isRepeat = !isRepeat },
                        onSeek = { sec -> musicProgressSec = sec }
                    )

                    MediaMode.VIDEOS -> {
                        val activeVideo = videos.find { it.id == activeVideoId }
                        if (activeVideo == null) {
                            VideosGridView(
                                videos = videos,
                                onSelectVideo = { vid ->
                                    activeVideoId = vid.id
                                    videoPositionSec = 0f
                                    isVideoPlaying = true
                                }
                            )
                        } else {
                            VideoPlayerStageView(
                                activeVideo = activeVideo,
                                playlist = videos,
                                isPlaying = isVideoPlaying,
                                positionSec = videoPositionSec,
                                volumeFraction = systemVolume,
                                isMuted = isAudioMuted,
                                onTogglePlay = { isVideoPlaying = !isVideoPlaying },
                                onSeek = { sec -> videoPositionSec = sec },
                                onVolumeChange = { updateSystemVolume(it) },
                                onToggleMute = { toggleSystemMute() },
                                onSelectVideo = { vid ->
                                    activeVideoId = vid.id
                                    videoPositionSec = 0f
                                    isVideoPlaying = true
                                },
                                onBackToGrid = { activeVideoId = null }
                            )
                        }
                    }
                }
            }
        }

        // Fullscreen / Filmstrip Photo Lightbox Overlay
        val currentLightboxId = lightboxPhotoId
        if (currentLightboxId != null && activeMode == MediaMode.PHOTOS) {
            val filtered = filterPhotos(photos, selectedAlbum)
            val lightboxList = if (filtered.any { it.id == currentLightboxId }) filtered else photos
            PhotoLightboxOverlay(
                photos = lightboxList,
                activePhotoId = currentLightboxId,
                onSelectPhoto = { lightboxPhotoId = it },
                onToggleFavorite = { id ->
                    photos = photos.map {
                        if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it
                    }
                },
                onDismiss = { lightboxPhotoId = null }
            )
        }
    }
}

private fun filterPhotos(photos: List<MediaPhoto>, album: PhotoAlbum): List<MediaPhoto> = when (album) {
    PhotoAlbum.ALL -> photos
    PhotoAlbum.FAVORITES -> photos.filter { it.isFavorite }
    PhotoAlbum.CAMERA_ROLL -> photos.filter { it.album == PhotoAlbum.CAMERA_ROLL }
    PhotoAlbum.WALLPAPERS -> photos.filter { it.album == PhotoAlbum.WALLPAPERS }
}

// =========================================================================
// HEADER CHROME & SHARED PLAYBOOK METALLIC CONTROLS
// =========================================================================

@Composable
private fun BeveledModeSegmentedSwitch(
    activeMode: MediaMode,
    onSelect: (MediaMode) -> Unit
) {
    val trayShape = RoundedCornerShape(5.dp)
    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(trayShape)
            .background(Color(0xFF0C0F14))
            .border(1.dp, PlayBookColors.BevelBorder, trayShape)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        MediaMode.entries.forEach { mode ->
            val selected = mode == activeMode
            val icon = when (mode) {
                MediaMode.PHOTOS -> Icons.Filled.PhotoLibrary
                MediaMode.MUSIC -> Icons.Filled.MusicNote
                MediaMode.VIDEOS -> Icons.Filled.Videocam
            }
            val segShape = RoundedCornerShape(4.dp)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(segShape)
                    .background(
                        if (selected) {
                            Brush.verticalGradient(
                                listOf(Color(0xFF1C9AD6), Color(0xFF006EA6), Color(0xFF00517C))
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(Color(0xFF2B313D), Color(0xFF1A1E26))
                            )
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = if (selected) Color(0xFF6CD5FF).copy(alpha = 0.65f)
                        else Color.White.copy(alpha = 0.08f),
                        shape = segShape
                    )
                    .clickable { onSelect(mode) }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = mode.label,
                        tint = if (selected) Color.White else PlayBookColors.TextSilver,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = mode.label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) Color.White else PlayBookColors.TextSilver,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun BeveledChromeIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    accent: Boolean = false,
    activeTint: Boolean = false
) {
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                if (accent) {
                    Brush.verticalGradient(
                        listOf(Color(0xFF26B8F5), Color(0xFF0087C9), Color(0xFF005E92))
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(Color(0xFF424A59), Color(0xFF2B313D), Color(0xFF1D222B))
                    )
                }
            )
            .border(
                width = 1.dp,
                color = when {
                    accent -> Color(0xFF7AD8FF).copy(alpha = 0.7f)
                    activeTint -> PlayBookColors.PlayBookCyan.copy(alpha = 0.85f)
                    else -> Color.White.copy(alpha = 0.16f)
                },
                shape = shape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = when {
                accent -> Color.White
                activeTint -> PlayBookColors.PlayBookCyan
                else -> PlayBookColors.TextBright
            },
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

@Composable
private fun BeveledFilterTab(
    label: String,
    count: Int? = null,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(shape)
            .background(
                if (selected) {
                    Brush.verticalGradient(listOf(Color(0xFF2C3544), Color(0xFF1A202A)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF1A1E26), Color(0xFF13161C)))
                }
            )
            .border(
                width = 1.dp,
                color = if (selected) PlayBookColors.PlayBookCyan else PlayBookColors.BevelBorder,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) PlayBookColors.TextBright else PlayBookColors.TextSilver,
            maxLines = 1
        )
        if (count != null) {
            Text(
                text = count.toString(),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = if (selected) PlayBookColors.PlayBookCyan else PlayBookColors.TextDim
            )
        }
    }
}

// =========================================================================
// PHOTOS MODE — 4-COLUMN GALLERY + FILMSTRIP LIGHTBOX
// =========================================================================

@Composable
private fun PhotosGalleryView(
    photos: List<MediaPhoto>,
    selectedAlbum: PhotoAlbum,
    onSelectAlbum: (PhotoAlbum) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenPhoto: (String) -> Unit
) {
    val filteredPhotos = remember(photos, selectedAlbum) { filterPhotos(photos, selectedAlbum) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.SlateSurface)
    ) {
        // Recessed album filter ribbon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(Color(0xFF101318))
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PhotoAlbum.entries.forEach { album ->
                    val count = filterPhotos(photos, album).size
                    BeveledFilterTab(
                        label = album.label,
                        count = count,
                        selected = album == selectedAlbum,
                        onClick = { onSelectAlbum(album) }
                    )
                }
            }
            Text(
                text = "Tap any photo for filmstrip viewer",
                style = PlayBookTypography.Caption,
                color = PlayBookColors.TextDim,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
        PlayBookDivider()

        if (filteredPhotos.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No photos in ${selectedAlbum.label}",
                    style = PlayBookTypography.Body,
                    color = PlayBookColors.TextDim
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredPhotos, key = { it.id }) { photo ->
                    PhotoGridCard(
                        photo = photo,
                        onClick = { onOpenPhoto(photo.id) },
                        onToggleFavorite = { onToggleFavorite(photo.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoGridCard(
    photo: MediaPhoto,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val cardShape = RoundedCornerShape(6.dp)
    Column(
        modifier = Modifier
            .clip(cardShape)
            .background(PlayBookColors.PanelElevated)
            .border(1.dp, PlayBookColors.BevelBorder, cardShape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
        ) {
            ProceduralArtworkCanvas(
                artKind = photo.artKind,
                withGlassSheen = true,
                modifier = Modifier.fillMaxSize()
            )
            // Resolution tag top-left
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = photo.album.label.uppercase(),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    color = PlayBookColors.TextSilver
                )
            }
            // Favorite toggle top-right
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(24.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.58f))
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (photo.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (photo.isFavorite) PlayBookColors.PlayBookCyan else PlayBookColors.TextSilver,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        // Metadata caption strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF1F242D), Color(0xFF14181F)))
                )
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = photo.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PlayBookColors.TextBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${photo.dateTaken} • ${photo.fileSize}",
                    fontSize = 10.sp,
                    color = PlayBookColors.TextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PhotoLightboxOverlay(
    photos: List<MediaPhoto>,
    activePhotoId: String,
    onSelectPhoto: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val activeIndex = photos.indexOfFirst { it.id == activePhotoId }.coerceAtLeast(0)
    val activePhoto = photos[activeIndex]
    var showMetadata by remember { mutableStateOf(true) }
    var zoomLevel by remember(activePhotoId) { mutableFloatStateOf(1f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF606080B))
    ) {
        // Top metallic Lightbox HUD bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF252B36), Color(0xFF13171E)))
                )
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activePhoto.title,
                    style = PlayBookTypography.PanelTitle,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${activeIndex + 1} of ${photos.size} • ${activePhoto.resolution} • ${activePhoto.cameraInfo}",
                    style = PlayBookTypography.Caption,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BeveledChromeIconButton(
                    icon = Icons.Filled.ZoomIn,
                    contentDescription = "Cycle Zoom",
                    activeTint = zoomLevel > 1f,
                    onClick = {
                        zoomLevel = when {
                            zoomLevel < 1.5f -> 1.75f
                            zoomLevel < 2.2f -> 2.4f
                            else -> 1f
                        }
                    }
                )
                BeveledChromeIconButton(
                    icon = if (activePhoto.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Toggle Favorite",
                    activeTint = activePhoto.isFavorite,
                    onClick = { onToggleFavorite(activePhoto.id) }
                )
                BeveledChromeIconButton(
                    icon = Icons.Filled.Info,
                    contentDescription = "Toggle EXIF Info",
                    activeTint = showMetadata,
                    onClick = { showMetadata = !showMetadata }
                )
                BeveledChromeIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = "Close Viewer",
                    onClick = onDismiss
                )
            }
        }
        PlayBookDivider()

        // Main center viewer + optional EXIF metadata panel
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Prev button
            BeveledChromeIconButton(
                icon = Icons.Filled.ChevronLeft,
                contentDescription = "Previous Photo",
                size = 42.dp,
                onClick = {
                    val prev = (activeIndex - 1 + photos.size) % photos.size
                    onSelectPhoto(photos[prev].id)
                }
            )
            Spacer(modifier = Modifier.width(12.dp))

            // Framed Canvas Stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0A0D12))
                    .border(1.dp, PlayBookColors.BevelHighlight.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .clickable {
                        zoomLevel = if (zoomLevel > 1f) 1f else 1.75f
                    },
                contentAlignment = Alignment.Center
            ) {
                ProceduralArtworkCanvas(
                    artKind = activePhoto.artKind,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = zoomLevel, scaleY = zoomLevel)
                )
                if (zoomLevel > 1f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .border(1.dp, PlayBookColors.PlayBookCyan, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${zoomLevel}× ZOOM",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = PlayBookColors.PlayBookCyan
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))
            // Next button
            BeveledChromeIconButton(
                icon = Icons.Filled.ChevronRight,
                contentDescription = "Next Photo",
                size = 42.dp,
                onClick = {
                    val next = (activeIndex + 1) % photos.size
                    onSelectPhoto(photos[next].id)
                }
            )

            if (showMetadata) {
                Spacer(modifier = Modifier.width(14.dp))
                Column(
                    modifier = Modifier
                        .width(220.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(PlayBookColors.PanelElevated)
                        .border(1.dp, PlayBookColors.BevelBorder, RoundedCornerShape(6.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("PHOTO DETAILS", style = PlayBookTypography.SectionCap)
                    PlayBookDivider()
                    MetadataRow("Title", activePhoto.title)
                    MetadataRow("Album", activePhoto.album.label)
                    MetadataRow("Resolution", activePhoto.resolution)
                    MetadataRow("Captured", activePhoto.dateTaken)
                    MetadataRow("Optics", activePhoto.cameraInfo)
                    MetadataRow("File Size", activePhoto.fileSize)
                    MetadataRow("Favorite", if (activePhoto.isFavorite) "Yes" else "No")
                }
            }
        }

        // Bottom Filmstrip Thumbnail Rail
        PlayBookDivider()
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .background(Color(0xFF0E1117)),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(photos, key = { it.id }) { thumb ->
                val selected = thumb.id == activePhoto.id
                Box(
                    modifier = Modifier
                        .width(92.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) PlayBookColors.PlayBookCyan else PlayBookColors.BevelBorder,
                            shape = RoundedCornerShape(4.dp)
                        )
                        .clickable { onSelectPhoto(thumb.id) }
                ) {
                    ProceduralArtworkCanvas(
                        artKind = thumb.artKind,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label.uppercase(),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = PlayBookColors.TextDim
        )
        Text(
            text = value,
            fontSize = 12.sp,
            color = PlayBookColors.TextBright,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// =========================================================================
// MUSIC MODE — SPLIT-PANE NOW PLAYING + TRACKLIST
// =========================================================================

@Composable
private fun MusicPlayerView(
    tracks: List<MediaTrack>,
    deviceTrackCount: Int,
    currentTrackIndex: Int,
    isPlaying: Boolean,
    progressSec: Float,
    isShuffle: Boolean,
    isRepeat: Boolean,
    selectedAlbumFilter: String,
    volumeFraction: Float,
    isMuted: Boolean,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onRescanDeviceMedia: () -> Unit,
    onSelectAlbumFilter: (String) -> Unit,
    onSelectTrack: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSeek: (Float) -> Unit
) {
    val activeTrack = tracks[currentTrackIndex]
    val albums = remember(tracks) { listOf("All Albums") + tracks.map { it.album }.distinct() }
    val albumCovers = remember(tracks) {
        tracks.groupBy { it.album }.map { (albumName, group) ->
            val first = group.first()
            AlbumCoverSummary(
                albumName = albumName,
                artist = first.artist,
                year = first.year,
                trackCount = group.size,
                artKind = first.artKind,
                accentColor = first.accentColor,
                isDeviceAlbum = group.any { it.isDeviceMedia }
            )
        }
    }
    val visibleTracks = remember(tracks, selectedAlbumFilter) {
        if (selectedAlbumFilter == "All Albums") tracks else tracks.filter { it.album == selectedAlbumFilter }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "spectrum")
    val spectrumPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spectrumPhase"
    )

    PlayBookSplitPane(
        leftWeight = 0.42f,
        leftContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF1A1F28), Color(0xFF0E1116)))
                    )
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top label row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("NOW PLAYING", style = PlayBookTypography.SectionCap)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF0B0E13))
                            .border(1.dp, PlayBookColors.BevelBorder, RoundedCornerShape(3.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = activeTrack.bitrate,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            color = PlayBookColors.TextSilver
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Large beveled procedural album art (scales gracefully inside landscape height)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    ProceduralAlbumArtwork(
                        artKind = activeTrack.artKind,
                        accentColor = activeTrack.accentColor,
                        cornerRadius = 8.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Track info
                Text(
                    text = activeTrack.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PlayBookColors.TextBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${activeTrack.artist} • ${activeTrack.album} (${activeTrack.year})",
                    fontSize = 12.sp,
                    color = PlayBookColors.TextSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Live animated Stereo Spectrum Bars
                StereoSpectrumVisualizer(
                    isPlaying = isPlaying,
                    phase = spectrumPhase,
                    accentColor = activeTrack.accentColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Interactive Scrubber Groove + Timestamps
                val fraction = (progressSec / activeTrack.durationSec.toFloat()).coerceIn(0f, 1f)
                PlayBookScrubberBar(
                    fraction = fraction,
                    onSeekFraction = { f -> onSeek(f * activeTrack.durationSec.toFloat()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(progressSec.toInt()),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = PlayBookColors.PlayBookCyan
                    )
                    Text(
                        text = formatDuration(activeTrack.durationSec),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = PlayBookColors.TextDim
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Metallic Transport Controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BeveledChromeIconButton(
                        icon = Icons.Filled.Shuffle,
                        contentDescription = "Shuffle",
                        size = 34.dp,
                        activeTint = isShuffle,
                        onClick = onToggleShuffle
                    )
                    BeveledChromeIconButton(
                        icon = Icons.Filled.SkipPrevious,
                        contentDescription = "Previous Track",
                        size = 40.dp,
                        onClick = onPrevious
                    )
                    BeveledChromeIconButton(
                        icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        size = 50.dp,
                        accent = true,
                        onClick = onTogglePlayPause
                    )
                    BeveledChromeIconButton(
                        icon = Icons.Filled.SkipNext,
                        contentDescription = "Next Track",
                        size = 40.dp,
                        onClick = onNext
                    )
                    BeveledChromeIconButton(
                        icon = Icons.Filled.Repeat,
                        contentDescription = "Repeat",
                        size = 34.dp,
                        activeTint = isRepeat,
                        onClick = onToggleRepeat
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Real Android System Volume Deck (AudioManager.STREAM_MUSIC)
                PlayBookVolumeDeckRow(
                    volumeFraction = volumeFraction,
                    isMuted = isMuted,
                    onVolumeChange = onVolumeChange,
                    onToggleMute = onToggleMute,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        rightContent = {
            Column(modifier = Modifier.fillMaxSize()) {
                // Album filter strip + MediaStore rescan pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(Color(0xFF101318))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        albums.forEach { albumName ->
                            BeveledFilterTab(
                                label = albumName,
                                selected = albumName == selectedAlbumFilter,
                                onClick = { onSelectAlbumFilter(albumName) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF171C24))
                            .border(1.dp, PlayBookColors.BevelBorder, RoundedCornerShape(4.dp))
                            .clickable(onClick = onRescanDeviceMedia)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Scan MediaStore",
                            tint = PlayBookColors.PlayBookCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (deviceTrackCount > 0) "$deviceTrackCount Device" else "Scan Device",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PlayBookColors.TextSilver,
                            maxLines = 1
                        )
                    }
                }
                PlayBookDivider()

                // Authentic PlayBook OS 2.1 Music Cover Flow / Album Strip Carousel
                PlayBookAlbumCoverFlowCarousel(
                    albums = albumCovers,
                    selectedAlbumFilter = selectedAlbumFilter,
                    activeTrackAlbum = activeTrack.album,
                    onSelectAlbum = { albumName ->
                        val nextFilter = if (selectedAlbumFilter == albumName) "All Albums" else albumName
                        onSelectAlbumFilter(nextFilter)
                        if (nextFilter != "All Albums") {
                            val firstTrackIdx = tracks.indexOfFirst { it.album == albumName }
                            if (firstTrackIdx >= 0) {
                                onSelectTrack(firstTrackIdx)
                            }
                        }
                    }
                )
                PlayBookDivider()

                // Column header strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF151921))
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#",
                        style = PlayBookTypography.SectionCap,
                        color = PlayBookColors.TextDim,
                        modifier = Modifier.width(28.dp)
                    )
                    Text(
                        text = "TRACK / ARTIST",
                        style = PlayBookTypography.SectionCap,
                        color = PlayBookColors.TextDim,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "ALBUM",
                        style = PlayBookTypography.SectionCap,
                        color = PlayBookColors.TextDim,
                        modifier = Modifier.width(130.dp)
                    )
                    Text(
                        text = "TIME",
                        style = PlayBookTypography.SectionCap,
                        color = PlayBookColors.TextDim,
                        modifier = Modifier.width(46.dp)
                    )
                }
                PlayBookDivider()

                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(visibleTracks, key = { _, item -> item.id }) { _, track ->
                        val masterIndex = tracks.indexOfFirst { it.id == track.id }
                        val isActive = masterIndex == currentTrackIndex
                        MusicTrackRow(
                            track = track,
                            isActive = isActive,
                            isPlaying = isActive && isPlaying,
                            onClick = { if (masterIndex >= 0) onSelectTrack(masterIndex) }
                        )
                        PlayBookDivider(color = PlayBookColors.BevelBorder.copy(alpha = 0.5f))
                    }
                }
            }
        }
    )
}

@Composable
private fun PlayBookVolumeDeckRow(
    volumeFraction: Float,
    isMuted: Boolean,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveVol = if (isMuted) 0f else volumeFraction.coerceIn(0f, 1f)
    val percent = (effectiveVol * 100f).roundToInt()
    Row(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF0C1016))
            .border(1.dp, PlayBookColors.BevelBorder, RoundedCornerShape(5.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (isMuted || effectiveVol <= 0.01f) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = if (isMuted) "Unmute Volume" else "Mute Volume",
            tint = if (isMuted) PlayBookColors.AmberOrangeTop else PlayBookColors.PlayBookCyan,
            modifier = Modifier
                .size(18.dp)
                .clickable(onClick = onToggleMute)
        )
        PlayBookScrubberBar(
            fraction = effectiveVol,
            onSeekFraction = onVolumeChange,
            modifier = Modifier
                .weight(1f)
                .height(20.dp)
        )
        Text(
            text = if (isMuted) "MUTE" else "$percent%",
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = if (isMuted) PlayBookColors.AmberOrangeTop else PlayBookColors.TextSilver,
            textAlign = TextAlign.End,
            modifier = Modifier.width(34.dp)
        )
    }
}

@Composable
private fun PlayBookAlbumCoverFlowCarousel(
    albums: List<AlbumCoverSummary>,
    selectedAlbumFilter: String,
    activeTrackAlbum: String,
    onSelectAlbum: (String) -> Unit
) {
    val density = LocalDensity.current.density
    val activeIdx = remember(albums, selectedAlbumFilter, activeTrackAlbum) {
        val targetName = if (selectedAlbumFilter != "All Albums") selectedAlbumFilter else activeTrackAlbum
        albums.indexOfFirst { it.albumName == targetName }.coerceAtLeast(0)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF141922), Color(0xFF0A0D12), Color(0xFF06080B))
                )
            )
            .padding(top = 8.dp, bottom = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "ALBUM COVER FLOW",
                style = PlayBookTypography.SectionCap,
                fontSize = 10.sp
            )
            Text(
                text = "${albums.size} albums • Tap cover to focus",
                fontSize = 10.sp,
                color = PlayBookColors.TextDim
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .height(114.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(albums, key = { _, item -> item.albumName }) { idx, album ->
                val isSelected = album.albumName == selectedAlbumFilter ||
                    (selectedAlbumFilter == "All Albums" && album.albumName == activeTrackAlbum)
                val delta = (idx - activeIdx).coerceIn(-3, 3)
                val rotY = when {
                    isSelected -> 0f
                    delta < 0 -> 18f
                    else -> -18f
                }
                val scale = if (isSelected) 1.04f else 0.91f

                Column(
                    modifier = Modifier
                        .width(96.dp)
                        .graphicsLayer {
                            rotationY = rotY
                            scaleX = scale
                            scaleY = scale
                            cameraDistance = 12f * density
                        }
                        .clickable { onSelectAlbum(album.albumName) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) PlayBookColors.PlayBookCyan else PlayBookColors.BevelHighlight.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(6.dp)
                            )
                    ) {
                        ProceduralAlbumArtwork(
                            artKind = album.artKind,
                            accentColor = album.accentColor,
                            cornerRadius = 6.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (album.isDeviceAlbum) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "DEV",
                                    fontSize = 7.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = PlayBookColors.PlayBookCyan
                                )
                            }
                        }
                    }
                    // Classic PlayBook glossy cover floor reflection line
                    Box(
                        modifier = Modifier
                            .width(66.dp)
                            .height(4.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        (if (isSelected) PlayBookColors.PlayBookCyan else album.accentColor).copy(alpha = 0.35f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Text(
                        text = album.albumName,
                        fontSize = 10.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) PlayBookColors.PlayBookCyan else PlayBookColors.TextBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${album.trackCount} trk • ${album.year}",
                        fontSize = 9.sp,
                        color = PlayBookColors.TextDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StereoSpectrumVisualizer(
    isPlaying: Boolean,
    phase: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF080A0E))
            .border(1.dp, PlayBookColors.BevelBorder, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val barCount = 24
            val gap = 3.dp.toPx()
            val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
            for (i in 0 until barCount) {
                val norm = i.toFloat() / barCount
                val wave = if (isPlaying) {
                    val v1 = abs(sin((phase * 2f * PI + i * 0.48f).toFloat()))
                    val v2 = abs(sin((phase * 4f * PI - i * 0.31f).toFloat()))
                    (0.18f + 0.52f * v1 + 0.30f * v2).coerceIn(0.12f, 0.98f)
                } else {
                    0.10f + 0.04f * (i % 3)
                }
                val barH = size.height * wave
                val left = i * (barWidth + gap)
                val barColor = when {
                    wave > 0.82f -> PlayBookColors.AmberOrangeTop
                    norm > 0.5f -> PlayBookColors.PlayBookCyan
                    else -> accentColor
                }
                drawRoundRect(
                    color = barColor.copy(alpha = if (isPlaying) 0.90f else 0.32f),
                    topLeft = Offset(left, size.height - barH),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
            }
        }
    }
}

@Composable
private fun PlayBookScrubberBar(
    fraction: Float,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val f = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekFraction(f)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekFraction(f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackH = 6.dp.toPx()
            val cy = size.height / 2f
            val r = trackH / 2f
            // Recessed groove
            drawRoundRect(
                color = Color(0xFF090B0F),
                topLeft = Offset(0f, cy - r),
                size = Size(size.width, trackH),
                cornerRadius = CornerRadius(r, r)
            )
            drawRoundRect(
                color = PlayBookColors.BevelBorder,
                topLeft = Offset(0f, cy - r),
                size = Size(size.width, trackH),
                cornerRadius = CornerRadius(r, r),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
            )
            // Cyan active fill
            val fillW = (size.width * fraction).coerceIn(0f, size.width)
            if (fillW > 1f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(PlayBookColors.PlayBookBlueDeep, PlayBookColors.PlayBookCyan)
                    ),
                    topLeft = Offset(0f, cy - r),
                    size = Size(fillW, trackH),
                    cornerRadius = CornerRadius(r, r)
                )
            }
            // Metallic chrome scrubber thumb
            val thumbX = fillW.coerceIn(7.dp.toPx(), (size.width - 7.dp.toPx()).coerceAtLeast(7.dp.toPx()))
            drawCircle(
                color = Color.Black.copy(alpha = 0.65f),
                radius = 7.5.dp.toPx(),
                center = Offset(thumbX, cy + 1f)
            )
            drawCircle(
                brush = Brush.verticalGradient(listOf(Color(0xFFE7EFF8), Color(0xFF6B7789))),
                radius = 6.5.dp.toPx(),
                center = Offset(thumbX, cy)
            )
            drawCircle(
                color = PlayBookColors.PlayBookCyan,
                radius = 2.6.dp.toPx(),
                center = Offset(thumbX, cy)
            )
        }
    }
}

@Composable
private fun MusicTrackRow(
    track: MediaTrack,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .background(
                if (isActive) {
                    Brush.horizontalGradient(
                        listOf(
                            PlayBookColors.PlayBookCyan.copy(alpha = 0.22f),
                            PlayBookColors.PlayBookCyan.copy(alpha = 0.06f)
                        )
                    )
                } else {
                    Brush.horizontalGradient(listOf(PlayBookColors.PanelDetail, PlayBookColors.PanelDetail))
                }
            )
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Active left cyan indicator strip
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(if (isActive) PlayBookColors.PlayBookCyan else Color.Transparent)
        )
        Spacer(modifier = Modifier.width(12.dp))

        Box(modifier = Modifier.width(24.dp), contentAlignment = Alignment.CenterStart) {
            if (isActive) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.GraphicEq else Icons.Filled.Pause,
                    contentDescription = "Active",
                    tint = PlayBookColors.PlayBookCyan,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Text(
                    text = "%02d".format(track.trackNumber),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = PlayBookColors.TextDim
                )
            }
        }

        ProceduralAlbumArtwork(
            artKind = track.artKind,
            accentColor = track.accentColor,
            cornerRadius = 4.dp,
            modifier = Modifier.size(36.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                fontSize = 13.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isActive) PlayBookColors.PlayBookCyan else PlayBookColors.TextBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                fontSize = 11.sp,
                color = PlayBookColors.TextSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = track.album,
            fontSize = 11.sp,
            color = PlayBookColors.TextDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .width(130.dp)
                .padding(end = 8.dp)
        )

        Text(
            text = formatDuration(track.durationSec),
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = if (isActive) PlayBookColors.TextBright else PlayBookColors.TextSilver,
            modifier = Modifier.width(50.dp)
        )
    }
}

// =========================================================================
// VIDEOS MODE — 3-COLUMN WIDESCREEN GRID + INTERACTIVE VIDEO STAGE
// =========================================================================

@Composable
private fun VideosGridView(
    videos: List<MediaVideo>,
    onSelectVideo: (MediaVideo) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.SlateSurface),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(videos, key = { it.id }) { video ->
            val shape = RoundedCornerShape(6.dp)
            Column(
                modifier = Modifier
                    .clip(shape)
                    .background(PlayBookColors.PanelElevated)
                    .border(1.dp, PlayBookColors.BevelBorder, shape)
                    .clickable { onSelectVideo(video) }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                ) {
                    ProceduralArtworkCanvas(
                        artKind = video.artKind,
                        withGlassSheen = true,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Subtle cinema vignette
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.22f))
                    )
                    // HD badge top-left
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xD90E131B))
                            .border(1.dp, PlayBookColors.PlayBookCyan.copy(alpha = 0.75f), RoundedCornerShape(3.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = video.resolutionTag,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = PlayBookColors.PlayBookCyan
                        )
                    }
                    // Duration badge bottom-right
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.Black.copy(alpha = 0.78f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(3.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = formatDuration(video.durationSec),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = PlayBookColors.TextBright
                        )
                    }
                    // Centered glossy Play medallion
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xD92B3442),
                                        Color(0xD911151D)
                                    )
                                )
                            )
                            .border(1.5.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Play Video",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF1F242D), Color(0xFF14181F)))
                        )
                        .padding(horizontal = 11.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = video.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PlayBookColors.TextBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = video.subtitle,
                        fontSize = 11.sp,
                        color = PlayBookColors.TextSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${video.fpsTag} • ${video.fileSize} • ${video.dateLabel}",
                        fontSize = 10.sp,
                        color = PlayBookColors.TextDim,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoPlayerStageView(
    activeVideo: MediaVideo,
    playlist: List<MediaVideo>,
    isPlaying: Boolean,
    positionSec: Float,
    volumeFraction: Float,
    isMuted: Boolean,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onSelectVideo: (MediaVideo) -> Unit,
    onBackToGrid: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "videoMotion")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "videoPhase"
    )
    val effectivePhase = if (isPlaying) animPhase else (positionSec / activeVideo.durationSec.toFloat())

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090B0E))
    ) {
        // Left Widescreen Cinema Stage (72%)
        Column(
            modifier = Modifier
                .weight(0.72f)
                .fillMaxHeight()
                .padding(14.dp)
        ) {
            // Cinema Viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black)
                    .border(1.dp, PlayBookColors.BevelHighlight.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .clickable(onClick = onTogglePlay)
            ) {
                ProceduralArtworkCanvas(
                    artKind = activeVideo.artKind,
                    animationPhase = effectivePhase,
                    modifier = Modifier.fillMaxSize()
                )
                // Top cinema HUD bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent))
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeVideo.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PlayBookColors.TextBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activeVideo.resolutionTag} • ${activeVideo.fpsTag} • ${activeVideo.subtitle}",
                            fontSize = 11.sp,
                            color = PlayBookColors.TextSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xCC161B23))
                            .border(1.dp, PlayBookColors.PlayBookCyan, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isPlaying) "LIVE PLAYBACK" else "PAUSED",
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = PlayBookColors.PlayBookCyan
                        )
                    }
                }

                // Paused center icon
                if (!isPlaying) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(60.dp)
                            .clip(RoundedCornerShape(30.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .border(2.dp, PlayBookColors.PlayBookCyan, RoundedCornerShape(30.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Resume",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Metallic Cinema Transport Deck
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF232833), Color(0xFF13171E)))
                    )
                    .border(1.dp, PlayBookColors.BevelBorder, RoundedCornerShape(6.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                val fraction = (positionSec / activeVideo.durationSec.toFloat()).coerceIn(0f, 1f)
                PlayBookScrubberBar(
                    fraction = fraction,
                    onSeekFraction = { f -> onSeek(f * activeVideo.durationSec.toFloat()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${formatDuration(positionSec.toInt())} / ${formatDuration(activeVideo.durationSec)}",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = PlayBookColors.PlayBookCyan,
                        modifier = Modifier.width(108.dp)
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BeveledChromeIconButton(
                            icon = Icons.Filled.Replay10,
                            contentDescription = "Rewind 10s",
                            size = 34.dp,
                            onClick = { onSeek((positionSec - 10f).coerceAtLeast(0f)) }
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        BeveledChromeIconButton(
                            icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            size = 40.dp,
                            accent = true,
                            onClick = onTogglePlay
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        BeveledChromeIconButton(
                            icon = Icons.Filled.Forward10,
                            contentDescription = "Forward 10s",
                            size = 34.dp,
                            onClick = {
                                onSeek((positionSec + 10f).coerceAtMost(activeVideo.durationSec.toFloat()))
                            }
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BeveledChromeIconButton(
                            icon = if (isMuted || volumeFraction <= 0.01f) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Mute",
                            size = 34.dp,
                            activeTint = isMuted,
                            onClick = onToggleMute
                        )
                        PlayBookScrubberBar(
                            fraction = if (isMuted) 0f else volumeFraction.coerceIn(0f, 1f),
                            onSeekFraction = onVolumeChange,
                            modifier = Modifier
                                .width(86.dp)
                                .height(20.dp)
                        )
                        BeveledChromeIconButton(
                            icon = Icons.Filled.GridView,
                            contentDescription = "Back to Video Grid",
                            size = 34.dp,
                            onClick = onBackToGrid
                        )
                    }
                }
            }
        }

        // Right Bevel Divider
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(PlayBookColors.BevelHighlight.copy(alpha = 0.4f))
        )

        // Right "Up Next" Playlist Rail (28%)
        Column(
            modifier = Modifier
                .weight(0.28f)
                .fillMaxHeight()
                .background(PlayBookColors.PanelElevated)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(Color(0xFF141820))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("VIDEO LIBRARY", style = PlayBookTypography.SectionCap)
                Text(
                    text = "${playlist.size} CLIPS",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = PlayBookColors.TextDim
                )
            }
            PlayBookDivider()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(playlist, key = { it.id }) { item ->
                    val selected = item.id == activeVideo.id
                    val shape = RoundedCornerShape(5.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(
                                if (selected) PlayBookColors.PlayBookCyan.copy(alpha = 0.16f)
                                else Color(0xFF14181F)
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) PlayBookColors.PlayBookCyan else PlayBookColors.BevelBorder,
                                shape = shape
                            )
                            .clickable { onSelectVideo(item) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(68.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(3.dp))
                        ) {
                            ProceduralArtworkCanvas(
                                artKind = item.artKind,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) PlayBookColors.PlayBookCyan else PlayBookColors.TextBright,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${item.resolutionTag} • ${formatDuration(item.durationSec)}",
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                color = PlayBookColors.TextDim
                            )
                        }
                    }
                }
            }
        }
    }
}

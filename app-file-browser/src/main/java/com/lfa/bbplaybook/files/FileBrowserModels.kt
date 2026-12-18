package com.lfa.bbplaybook.files

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class FileViewMode(val label: String) {
    GRID("Grid"),
    LIST("List")
}

enum class FileSortField(val label: String) {
    NAME("Name"),
    SIZE("Size"),
    MODIFIED("Modified")
}

enum class FileType(val badge: String) {
    FOLDER("DIR"),
    TEXT("TXT"),
    MARKDOWN("MD"),
    CSV("CSV"),
    PDF("PDF"),
    DOCUMENT("DOC"),
    IMAGE("IMG"),
    AUDIO("AUD"),
    VIDEO("VID"),
    ARCHIVE("ZIP"),
    PACKAGE("BAR"),
    BINARY("BIN")
}

enum class StorageLocation(
    val id: String,
    val label: String,
    val path: String
) {
    INTERNAL_STORAGE("internal", "Internal Storage", "/PlayBook"),
    MY_FILES("my_files", "My Files (Writable)", "/PlayBook/App_Local_Data"),
    DOCUMENTS("documents", "Documents", "/PlayBook/Documents"),
    DOWNLOADS("downloads", "Downloads", "/PlayBook/Downloads"),
    PICTURES("pictures", "Pictures", "/PlayBook/Pictures"),
    MUSIC("music", "Music", "/PlayBook/Music"),
    VIDEOS("videos", "Videos", "/PlayBook/Videos"),
    ARCHIVES("archives", "Archives", "/PlayBook/Archives")
}

data class PlayBookFileEntry(
    val id: String,
    val name: String,
    val parentPath: String,
    val isDirectory: Boolean,
    val fileType: FileType,
    val sizeBytes: Long,
    val modifiedTimestamp: String,
    val mimeType: String,
    val textPreview: String? = null,
    val isDeviceLocal: Boolean = false,
    val realFilePath: String? = null
) {
    val fullPath: String
        get() = if (parentPath == "/") "/$name" else "$parentPath/$name"

    val supportsTextPreview: Boolean
        get() = !isDirectory && (
            name.endsWith(".txt", ignoreCase = true) ||
                name.endsWith(".md", ignoreCase = true) ||
                name.endsWith(".csv", ignoreCase = true) ||
                fileType == FileType.TEXT ||
                fileType == FileType.MARKDOWN ||
                fileType == FileType.CSV
            )

    fun formattedSize(): String {
        if (isDirectory) return "Folder"
        return formatByteSize(sizeBytes)
    }
}

fun formatByteSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}

object FileBrowserCatalog {
    const val ROOT_PATH = "/PlayBook"
    const val APP_LOCAL_MOUNT = "/PlayBook/App_Local_Data"

    fun loadEntries(context: Context): List<PlayBookFileEntry> {
        val prePopulated = createPrePopulatedEntries()
        val deviceLocalEntries = readAppInternalFilesSafely(context)
        return prePopulated + deviceLocalEntries
    }

    fun breadcrumbSegments(currentPath: String): List<Pair<String, String>> {
        val clean = currentPath.trim().ifEmpty { ROOT_PATH }
        val parts = clean.split('/').filter { it.isNotBlank() }
        if (parts.isEmpty()) return listOf("PlayBook" to ROOT_PATH)
        val result = mutableListOf<Pair<String, String>>()
        val builder = StringBuilder()
        parts.forEach { part ->
            builder.append('/').append(part)
            result.add(part to builder.toString())
        }
        return result
    }

    fun parentPathOf(currentPath: String): String {
        if (currentPath == ROOT_PATH || currentPath == "/") return ROOT_PATH
        val idx = currentPath.lastIndexOf('/')
        if (idx <= 0) return ROOT_PATH
        val parent = currentPath.substring(0, idx)
        return if (parent.length < ROOT_PATH.length) ROOT_PATH else parent
    }

    fun isWritablePath(path: String): Boolean =
        path == APP_LOCAL_MOUNT || path.startsWith("$APP_LOCAL_MOUNT/")

    fun resolveLocalDirectory(context: Context, virtualPath: String): File? {
        return runCatching {
            val root = context.filesDir ?: return null
            val rootCanonical = root.canonicalPath
            val target = if (!isWritablePath(virtualPath) || virtualPath == APP_LOCAL_MOUNT) {
                root
            } else {
                val relative = virtualPath.removePrefix("$APP_LOCAL_MOUNT/")
                File(root, relative)
            }
            val canonical = target.canonicalPath
            if (canonical == rootCanonical || canonical.startsWith("$rootCanonical${File.separator}")) {
                target
            } else {
                null
            }
        }.getOrNull()
    }

    fun sanitizeFileName(raw: String): String {
        return raw.trim()
            .replace("/", "_")
            .replace("\\", "_")
            .replace("..", "_")
            .trim('.')
            .trim()
    }

    fun createLocalFolder(
        context: Context,
        virtualParentPath: String,
        rawName: String
    ): Result<Pair<String, String>> = runCatching {
        val cleanName = sanitizeFileName(rawName)
        require(cleanName.isNotEmpty()) { "Folder name cannot be empty." }
        val effectiveVirtualParent = if (isWritablePath(virtualParentPath)) virtualParentPath else APP_LOCAL_MOUNT
        val parentDir = resolveLocalDirectory(context, effectiveVirtualParent)
            ?: error("Local storage directory unavailable.")
        if (!parentDir.exists()) parentDir.mkdirs()
        val newDir = File(parentDir, cleanName)
        require(!newDir.exists()) { "\"$cleanName\" already exists." }
        val created = newDir.mkdirs()
        require(created) { "Could not create folder \"$cleanName\"." }
        effectiveVirtualParent to "local-${newDir.absolutePath.hashCode()}"
    }

    fun createLocalNoteFile(
        context: Context,
        virtualParentPath: String,
        rawTitle: String,
        content: String
    ): Result<Pair<String, String>> = runCatching {
        val base = sanitizeFileName(rawTitle)
        require(base.isNotEmpty()) { "File name cannot be empty." }
        val finalName = if (base.contains('.')) base else "$base.txt"
        val effectiveVirtualParent = if (isWritablePath(virtualParentPath)) virtualParentPath else APP_LOCAL_MOUNT
        val parentDir = resolveLocalDirectory(context, effectiveVirtualParent)
            ?: error("Local storage directory unavailable.")
        if (!parentDir.exists()) parentDir.mkdirs()
        val targetFile = File(parentDir, finalName)
        targetFile.writeText(content)
        effectiveVirtualParent to "local-${targetFile.absolutePath.hashCode()}"
    }

    fun renameLocalEntry(
        context: Context,
        entry: PlayBookFileEntry,
        newRawName: String
    ): Result<String> = runCatching {
        val oldPath = entry.realFilePath ?: error("This item is read-only.")
        val rootCanonical = context.filesDir?.canonicalPath ?: error("Storage unavailable.")
        val source = File(oldPath)
        require(source.exists()) { "Item no longer exists on disk." }
        require(source.canonicalPath.startsWith("$rootCanonical${File.separator}")) {
            "Cannot rename outside App Local Storage."
        }
        val cleanName = sanitizeFileName(newRawName)
        require(cleanName.isNotEmpty()) { "New name cannot be empty." }
        val dest = File(source.parentFile ?: context.filesDir, cleanName)
        require(!dest.exists()) { "\"$cleanName\" already exists." }
        val renamed = source.renameTo(dest)
        require(renamed) { "Could not rename to \"$cleanName\"." }
        "local-${dest.absolutePath.hashCode()}"
    }

    fun deleteLocalEntry(
        context: Context,
        entry: PlayBookFileEntry
    ): Result<Unit> = runCatching {
        val oldPath = entry.realFilePath ?: error("This item is read-only.")
        val rootCanonical = context.filesDir?.canonicalPath ?: error("Storage unavailable.")
        val target = File(oldPath)
        require(target.exists()) { "Item no longer exists on disk." }
        require(target.canonicalPath.startsWith("$rootCanonical${File.separator}")) {
            "Cannot delete outside App Local Storage."
        }
        val deleted = target.deleteRecursively()
        require(deleted) { "Failed to delete \"${entry.name}\"." }
    }

    fun buildSharePayload(entry: PlayBookFileEntry): String {
        val diskText = if (!entry.isDirectory && entry.supportsTextPreview && entry.realFilePath != null) {
            runCatching {
                val f = File(entry.realFilePath)
                if (f.exists() && f.isFile) f.readText().take(65_536) else null
            }.getOrNull()
        } else null

        if (!diskText.isNullOrBlank()) {
            return "${entry.name}\n\n$diskText"
        }
        if (!entry.textPreview.isNullOrBlank()) {
            return "${entry.name}\n\n${entry.textPreview}"
        }
        return buildString {
            appendLine("File: ${entry.name}")
            appendLine("Path: ${entry.fullPath}")
            appendLine("Type: ${entry.fileType.badge} (${entry.mimeType})")
            appendLine("Size: ${entry.formattedSize()}")
            append("Modified: ${entry.modifiedTimestamp}")
        }
    }

    private fun readAppInternalFilesSafely(context: Context): List<PlayBookFileEntry> {
        return runCatching {
            val dir = context.filesDir ?: return emptyList()
            val list = mutableListOf<PlayBookFileEntry>()
            val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

            fun walk(folder: File, virtualParent: String, depth: Int) {
                if (depth > 5) return
                val children = folder.listFiles().orEmpty()
                    .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
                    .take(160)
                children.forEach { file ->
                    val isDir = file.isDirectory
                    val type = if (isDir) FileType.FOLDER else inferFileType(file.name)
                    val preview = if (!isDir && (type == FileType.TEXT || type == FileType.MARKDOWN || type == FileType.CSV)) {
                        runCatching {
                            file.bufferedReader().use { reader ->
                                val buf = CharArray(3200)
                                val read = reader.read(buf)
                                if (read > 0) String(buf, 0, read) else "(Empty file)"
                            }
                        }.getOrNull()
                    } else null

                    val entry = PlayBookFileEntry(
                        id = "local-${file.absolutePath.hashCode()}",
                        name = file.name,
                        parentPath = virtualParent,
                        isDirectory = isDir,
                        fileType = type,
                        sizeBytes = if (isDir) 0L else file.length(),
                        modifiedTimestamp = dateFmt.format(Date(file.lastModified())),
                        mimeType = inferMimeType(file.name, isDir),
                        textPreview = preview,
                        isDeviceLocal = true,
                        realFilePath = file.absolutePath
                    )
                    list.add(entry)
                    if (isDir) {
                        walk(file, entry.fullPath, depth + 1)
                    }
                }
            }

            walk(dir, APP_LOCAL_MOUNT, 0)
            list
        }.getOrDefault(emptyList())
    }

    private fun inferFileType(name: String): FileType {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        return when (ext) {
            "txt", "log", "cfg", "ini" -> FileType.TEXT
            "md" -> FileType.MARKDOWN
            "csv" -> FileType.CSV
            "pdf" -> FileType.PDF
            "doc", "docx", "rtf", "odt" -> FileType.DOCUMENT
            "png", "jpg", "jpeg", "webp", "bmp" -> FileType.IMAGE
            "mp3", "flac", "wav", "aac", "ogg" -> FileType.AUDIO
            "mp4", "mkv", "mov", "avi" -> FileType.VIDEO
            "zip", "tar", "gz", "7z", "rar" -> FileType.ARCHIVE
            "bar", "apk" -> FileType.PACKAGE
            else -> FileType.BINARY
        }
    }

    private fun inferMimeType(name: String, isDir: Boolean): String {
        if (isDir) return "inode/directory"
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        return when (ext) {
            "txt", "log" -> "text/plain"
            "md" -> "text/markdown"
            "csv" -> "text/csv"
            "pdf" -> "application/pdf"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "mp3" -> "audio/mpeg"
            "flac" -> "audio/flac"
            "mp4" -> "video/mp4"
            "zip" -> "application/zip"
            "gz", "tar" -> "application/gzip"
            "bar" -> "application/vnd.rim.bar"
            else -> "application/octet-stream"
        }
    }

    private fun createPrePopulatedEntries(): List<PlayBookFileEntry> = listOf(
        // Root folders under /PlayBook
        PlayBookFileEntry("root-docs", "Documents", ROOT_PATH, true, FileType.FOLDER, 0, "2026-12-15 16:40", "inode/directory"),
        PlayBookFileEntry("root-dl", "Downloads", ROOT_PATH, true, FileType.FOLDER, 0, "2026-12-15 14:12", "inode/directory"),
        PlayBookFileEntry("root-pic", "Pictures", ROOT_PATH, true, FileType.FOLDER, 0, "2026-12-14 19:22", "inode/directory"),
        PlayBookFileEntry("root-mus", "Music", ROOT_PATH, true, FileType.FOLDER, 0, "2026-12-11 09:05", "inode/directory"),
        PlayBookFileEntry("root-vid", "Videos", ROOT_PATH, true, FileType.FOLDER, 0, "2026-12-10 21:30", "inode/directory"),
        PlayBookFileEntry("root-arc", "Archives", ROOT_PATH, true, FileType.FOLDER, 0, "2026-12-08 11:45", "inode/directory"),
        PlayBookFileEntry("root-local", "App_Local_Data", ROOT_PATH, true, FileType.FOLDER, 0, "2026-12-16 00:00", "inode/directory", isDeviceLocal = true),
        PlayBookFileEntry(
            id = "root-readme",
            name = "PlayBook_System_Notes.txt",
            parentPath = ROOT_PATH,
            isDirectory = false,
            fileType = FileType.TEXT,
            sizeBytes = 2_480L,
            modifiedTimestamp = "2026-12-15 18:05",
            mimeType = "text/plain",
            textPreview = """
                BLACKBERRY PLAYBOOK TABLET OS 2.1.0.1917
                ========================================
                Storage Volume : /PlayBook (64 GB Internal Flash)
                Filesystem     : QNX6 Power-Safe FS (Encrypted)
                Active Mounts  : Internal Storage, App_Local_Data
                
                Notes:
                - Bluetooth Bridge paired with BlackBerry Z30 (BB10).
                - Bedside Mode display dimming calibrated to 12 nits.
                - Automatic nightly backup archived under /PlayBook/Archives.
            """.trimIndent()
        ),

        // /PlayBook/Documents
        PlayBookFileEntry("doc-sub-1", "Q4_Board_Deck", "/PlayBook/Documents", true, FileType.FOLDER, 0, "2026-12-14 10:18", "inode/directory"),
        PlayBookFileEntry("doc-sub-2", "Engineering_Specs", "/PlayBook/Documents", true, FileType.FOLDER, 0, "2026-12-12 17:44", "inode/directory"),
        PlayBookFileEntry(
            id = "doc-md-1",
            name = "Tablet_OS_2x_Roadmap.md",
            parentPath = "/PlayBook/Documents",
            isDirectory = false,
            fileType = FileType.MARKDOWN,
            sizeBytes = 14_320L,
            modifiedTimestamp = "2026-12-15 16:40",
            mimeType = "text/markdown",
            textPreview = """
                # BlackBerry Tablet OS 2.x — Engineering Roadmap
                
                ## 1. Landscape Split-Pane Productivity
                - **Calendar**: Month / Week / Day widescreen scheduler with live QNX modal composer.
                - **Messages Hub**: Unified Exchange, BBM & Social dual-pane reader.
                - **File Browser**: Multi-pane storage tree with live text preview inspector.
                
                ## 2. Performance Targets
                - Cold launch to Active Frame: < 320ms
                - Sustained 60 FPS bezel-swipe multitasking
                - AES-256 hardware-accelerated storage I/O
            """.trimIndent()
        ),
        PlayBookFileEntry(
            id = "doc-csv-1",
            name = "Q4_Hardware_Metrics.csv",
            parentPath = "/PlayBook/Documents",
            isDirectory = false,
            fileType = FileType.CSV,
            sizeBytes = 8_640L,
            modifiedTimestamp = "2026-12-15 11:25",
            mimeType = "text/csv",
            textPreview = """
                Device_Model,Region,Units_Shipped,Battery_Hrs,Frame_FPS,Status
                PlayBook_64GB,North_America,18420,10.4,60.0,Approved
                PlayBook_64GB,EMEA,14290,10.2,60.0,Approved
                PlayBook_32GB,APAC,9850,10.1,59.8,Approved
                PlayBook_LTE,North_America,12110,9.8,60.0,In_Review
                Z30_BB10_Bridge,Global,26400,14.5,60.0,Certified
            """.trimIndent()
        ),
        PlayBookFileEntry(
            id = "doc-txt-1",
            name = "Meeting_Minutes_Waterloo.txt",
            parentPath = "/PlayBook/Documents",
            isDirectory = false,
            fileType = FileType.TEXT,
            sizeBytes = 5_190L,
            modifiedTimestamp = "2026-12-13 15:10",
            mimeType = "text/plain",
            textPreview = """
                WATERLOO ARCHITECTURE SYNC — MINUTES
                Date: Dec 13, 2026 | Location: Conf Room B
                ------------------------------------------
                1. Confirmed metallic bevel highlight alpha at 0.28 for toolbar controls.
                2. PlayBook Cyan (#00A8E8) reserved strictly for active focus & selected items.
                3. File Inspector must preview .txt, .md, and .csv inline without external viewer.
                4. Next milestone review scheduled with Enterprise Bridge QA team.
            """.trimIndent()
        ),
        PlayBookFileEntry(
            id = "doc-pdf-1",
            name = "Enterprise_Security_Whitepaper.pdf",
            parentPath = "/PlayBook/Documents",
            isDirectory = false,
            fileType = FileType.PDF,
            sizeBytes = 3_420_160L,
            modifiedTimestamp = "2026-12-09 08:50",
            mimeType = "application/pdf"
        ),
        PlayBookFileEntry(
            id = "doc-docx-1",
            name = "Partner_Deployment_Guide.docx",
            parentPath = "/PlayBook/Documents",
            isDirectory = false,
            fileType = FileType.DOCUMENT,
            sizeBytes = 892_416L,
            modifiedTimestamp = "2026-12-06 14:02",
            mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        ),

        // Nested /PlayBook/Documents/Q4_Board_Deck
        PlayBookFileEntry(
            id = "doc-q4-1",
            name = "Executive_Summary.md",
            parentPath = "/PlayBook/Documents/Q4_Board_Deck",
            isDirectory = false,
            fileType = FileType.MARKDOWN,
            sizeBytes = 6_410L,
            modifiedTimestamp = "2026-12-14 10:15",
            mimeType = "text/markdown",
            textPreview = """
                # Q4 Board Summary — Tablet Division
                - Enterprise adoption up 28% QoQ across financial & aviation sectors.
                - Zero critical CVEs reported on QNX Neutrino RTOS layer.
                - Customer satisfaction score: 4.82 / 5.0 for landscape split-pane apps.
            """.trimIndent()
        ),
        PlayBookFileEntry(
            id = "doc-q4-2",
            name = "Revenue_Forecast_2027.csv",
            parentPath = "/PlayBook/Documents/Q4_Board_Deck",
            isDirectory = false,
            fileType = FileType.CSV,
            sizeBytes = 4_120L,
            modifiedTimestamp = "2026-12-14 09:50",
            mimeType = "text/csv",
            textPreview = """
                Quarter,Hardware_M,Enterprise_SW_M,Services_M,Total_M
                Q1_2027,42.5,28.1,11.4,82.0
                Q2_2027,47.8,31.6,12.2,91.6
                Q3_2027,51.2,35.4,13.5,100.1
                Q4_2027,59.0,40.2,14.8,114.0
            """.trimIndent()
        ),
        PlayBookFileEntry(
            id = "doc-q4-3",
            name = "Board_Presentation_Slides.pdf",
            parentPath = "/PlayBook/Documents/Q4_Board_Deck",
            isDirectory = false,
            fileType = FileType.PDF,
            sizeBytes = 6_845_000L,
            modifiedTimestamp = "2026-12-13 20:11",
            mimeType = "application/pdf"
        ),

        // Nested /PlayBook/Documents/Engineering_Specs
        PlayBookFileEntry(
            id = "doc-eng-1",
            name = "QNX_Bevel_Shader_Spec.txt",
            parentPath = "/PlayBook/Documents/Engineering_Specs",
            isDirectory = false,
            fileType = FileType.TEXT,
            sizeBytes = 3_880L,
            modifiedTimestamp = "2026-12-12 17:44",
            mimeType = "text/plain",
            textPreview = """
                QNX SURFACE RENDERING GUIDELINES
                - Primary Canvas : #0A0B0D ObsidianBase
                - Elevated Pane  : #1C2028 PanelElevated
                - Detail Surface : #12151A PanelDetail
                - Top Sheen Line : 1.0dp #FFFFFF @ 24% alpha
                - Selection Glow : #00A8E8 PlayBookCyan
            """.trimIndent()
        ),
        PlayBookFileEntry(
            id = "doc-eng-2",
            name = "IPS_Panel_Calibration.csv",
            parentPath = "/PlayBook/Documents/Engineering_Specs",
            isDirectory = false,
            fileType = FileType.CSV,
            sizeBytes = 2_950L,
            modifiedTimestamp = "2026-12-11 16:08",
            mimeType = "text/csv",
            textPreview = """
                Brightness_Pct,Luminance_Nits,Gamma,DeltaE,Power_mW
                100,412,2.21,1.1,1840
                75,298,2.20,1.0,1320
                50,185,2.19,1.2,910
                25,84,2.22,1.3,540
                5,12,2.25,1.6,240
            """.trimIndent()
        ),

        // /PlayBook/Downloads
        PlayBookFileEntry(
            id = "dl-bar-1",
            name = "PlayBook_SDK_Tools_2.1.bar",
            parentPath = "/PlayBook/Downloads",
            isDirectory = false,
            fileType = FileType.PACKAGE,
            sizeBytes = 48_234_496L,
            modifiedTimestamp = "2026-12-15 14:12",
            mimeType = "application/vnd.rim.bar"
        ),
        PlayBookFileEntry(
            id = "dl-pdf-1",
            name = "QNX_Neutrino_RTOS_Manual.pdf",
            parentPath = "/PlayBook/Downloads",
            isDirectory = false,
            fileType = FileType.PDF,
            sizeBytes = 9_540_220L,
            modifiedTimestamp = "2026-12-14 12:30",
            mimeType = "application/pdf"
        ),
        PlayBookFileEntry(
            id = "dl-txt-1",
            name = "SHA256_Checksums.txt",
            parentPath = "/PlayBook/Downloads",
            isDirectory = false,
            fileType = FileType.TEXT,
            sizeBytes = 1_120L,
            modifiedTimestamp = "2026-12-15 14:13",
            mimeType = "text/plain",
            textPreview = """
                # Verified Package Digests (SHA-256)
                8f4e2a91c0d7b5e3...  PlayBook_SDK_Tools_2.1.bar
                3a9c11d0f28b77e1...  QNX_Neutrino_RTOS_Manual.pdf
                d47b02e619c8a4f9...  BES10_Policy_Bundle.zip
            """.trimIndent()
        ),
        PlayBookFileEntry(
            id = "dl-csv-1",
            name = "Carrier_APN_Table.csv",
            parentPath = "/PlayBook/Downloads",
            isDirectory = false,
            fileType = FileType.CSV,
            sizeBytes = 12_480L,
            modifiedTimestamp = "2026-12-10 18:22",
            mimeType = "text/csv",
            textPreview = """
                Carrier,MCC,MNC,APN,Protocol
                Rogers_CA,302,720,ltemobile.apn,IPv4v6
                ATT_US,310,410,broadband,IPv4v6
                Vodafone_UK,234,15,wap.vodafone.co.uk,IPv4
                Telekom_DE,262,01,internet.telekom,IPv4v6
            """.trimIndent()
        ),

        // /PlayBook/Pictures
        PlayBookFileEntry("pic-sub-1", "Wallpapers", "/PlayBook/Pictures", true, FileType.FOLDER, 0, "2026-12-14 19:22", "inode/directory"),
        PlayBookFileEntry("pic-sub-2", "Screenshots", "/PlayBook/Pictures", true, FileType.FOLDER, 0, "2026-12-15 09:40", "inode/directory"),
        PlayBookFileEntry("pic-1", "Waterloo_Campus_Dusk.jpg", "/PlayBook/Pictures", false, FileType.IMAGE, 4_280_320L, "2026-12-13 18:14", "image/jpeg"),
        PlayBookFileEntry("pic-2", "PlayBook_Industrial_Render.png", "/PlayBook/Pictures", false, FileType.IMAGE, 2_940_112L, "2026-12-11 13:05", "image/png"),
        PlayBookFileEntry("pic-wp-1", "Obsidian_Carbon_Weave.png", "/PlayBook/Pictures/Wallpapers", false, FileType.IMAGE, 1_854_200L, "2026-12-14 19:20", "image/png"),
        PlayBookFileEntry("pic-wp-2", "Cyan_Horizon_1024x600.png", "/PlayBook/Pictures/Wallpapers", false, FileType.IMAGE, 1_420_800L, "2026-12-14 19:22", "image/png"),
        PlayBookFileEntry("pic-ss-1", "Desktop_ActiveFrames_01.png", "/PlayBook/Pictures/Screenshots", false, FileType.IMAGE, 782_400L, "2026-12-15 09:40", "image/png"),

        // /PlayBook/Music
        PlayBookFileEntry("mus-1", "01_Night_Drive_Synth.flac", "/PlayBook/Music", false, FileType.AUDIO, 34_820_100L, "2026-12-11 09:05", "audio/flac"),
        PlayBookFileEntry("mus-2", "02_Waterloo_Rain_Ambient.mp3", "/PlayBook/Music", false, FileType.AUDIO, 8_421_600L, "2026-12-11 09:04", "audio/mpeg"),
        PlayBookFileEntry("mus-3", "03_Midnight_Jazz_Quartet.flac", "/PlayBook/Music", false, FileType.AUDIO, 41_190_400L, "2026-12-08 22:15", "audio/flac"),
        PlayBookFileEntry(
            id = "mus-4",
            name = "Playlist_Focus_Session.txt",
            parentPath = "/PlayBook/Music",
            isDirectory = false,
            fileType = FileType.TEXT,
            sizeBytes = 640L,
            modifiedTimestamp = "2026-12-11 09:06",
            mimeType = "text/plain",
            textPreview = """
                # PlayBook Studio Focus Playlist
                01_Night_Drive_Synth.flac      [04:32]
                02_Waterloo_Rain_Ambient.mp3   [06:18]
                03_Midnight_Jazz_Quartet.flac  [05:45]
            """.trimIndent()
        ),

        // /PlayBook/Videos
        PlayBookFileEntry("vid-1", "PlayBook_OS2_Keynote_1080p.mp4", "/PlayBook/Videos", false, FileType.VIDEO, 412_500_000L, "2026-12-10 21:30", "video/mp4"),
        PlayBookFileEntry("vid-2", "QNX_Dashboard_HMI_Demo.mp4", "/PlayBook/Videos", false, FileType.VIDEO, 186_240_000L, "2026-12-07 15:48", "video/mp4"),
        PlayBookFileEntry("vid-3", "Hardware_CNC_Chassis_Tour.mp4", "/PlayBook/Videos", false, FileType.VIDEO, 264_900_000L, "2026-12-02 10:12", "video/mp4"),

        // /PlayBook/Archives
        PlayBookFileEntry("arc-1", "PlayBook_Backup_2026_12_15.tar.gz", "/PlayBook/Archives", false, FileType.ARCHIVE, 1_420_000_000L, "2026-12-15 03:00", "application/gzip"),
        PlayBookFileEntry("arc-2", "BES10_Policy_Bundle.zip", "/PlayBook/Archives", false, FileType.ARCHIVE, 18_450_200L, "2026-12-08 11:45", "application/zip"),
        PlayBookFileEntry("arc-3", "Q3_Design_Assets_Export.zip", "/PlayBook/Archives", false, FileType.ARCHIVE, 324_800_000L, "2026-11-29 17:19", "application/zip"),
        PlayBookFileEntry(
            id = "arc-4",
            name = "Backup_Manifest.md",
            parentPath = "/PlayBook/Archives",
            isDirectory = false,
            fileType = FileType.MARKDOWN,
            sizeBytes = 1_920L,
            modifiedTimestamp = "2026-12-15 03:01",
            mimeType = "text/markdown",
            textPreview = """
                # Nightly Encrypted Archive Manifest
                - Snapshot: `PlayBook_Backup_2026_12_15.tar.gz`
                - Compression: gzip level 6
                - Integrity Check: PASSED (0 errors)
                - Included: `/PlayBook/Documents`, `/PlayBook/Pictures/Screenshots`, Calendar DB
            """.trimIndent()
        )
    )
}

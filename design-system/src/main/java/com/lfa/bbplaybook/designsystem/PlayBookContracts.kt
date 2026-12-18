package com.lfa.bbplaybook.designsystem

import androidx.compose.ui.graphics.Color

enum class PlayBookTrayCategory(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    MEDIA("Media"),
    GAMES("Games")
}

enum class PlayBookAppId(
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val categories: Set<PlayBookTrayCategory>
) {
    CALCULATOR(
        title = "Calculadora",
        subtitle = "Estándar y Científica",
        accentColor = Color(0xFF00A8E8),
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.FAVORITES)
    ),
    CLOCK(
        title = "Reloj",
        subtitle = "Alarma y Modo Noche",
        accentColor = Color(0xFF00A8E8),
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.FAVORITES)
    ),
    CALENDAR(
        title = "Calendario",
        subtitle = "Agenda Doble Panel",
        accentColor = Color(0xFF2ECC71),
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.FAVORITES)
    ),
    MESSAGES(
        title = "Mensajes",
        subtitle = "Bandeja Unificada",
        accentColor = Color(0xFF0096C7),
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.FAVORITES)
    ),
    CONTACTS(
        title = "Contactos",
        subtitle = "Directorio Doble Columna",
        accentColor = Color(0xFF00B4F0),
        categories = setOf(PlayBookTrayCategory.ALL)
    ),
    NOTES(
        title = "GroovyNotes",
        subtitle = "Cuaderno de Espiral",
        accentColor = Color(0xFFF57C20),
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.FAVORITES)
    ),
    MEDIA(
        title = "Multimedia",
        subtitle = "Fotos, Música y Video",
        accentColor = Color(0xFF8E44AD),
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.MEDIA, PlayBookTrayCategory.FAVORITES)
    ),
    FILES(
        title = "Archivos",
        subtitle = "Explorador Doble Panel",
        accentColor = Color(0xFF3E7C87),
        categories = setOf(PlayBookTrayCategory.ALL)
    ),
    BROWSER(
        title = "Navegador",
        subtitle = "Navegador con Pestañas",
        accentColor = Color(0xFF1F7AE0),
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.FAVORITES, PlayBookTrayCategory.MEDIA)
    )
}

enum class PlayBookOrientationMode(val label: String) {
    AUTO_SENSOR("Automático"),
    LANDSCAPE("Horizontal"),
    PORTRAIT("Vertical"),
    REVERSE_LANDSCAPE("Horizontal Inv."),
    REVERSE_PORTRAIT("Vertical Inv.")
}

data class PlayBookOpenCard(
    val appId: PlayBookAppId? = null,
    val deviceApp: PlayBookDeviceApp? = null,
    val summaryTitle: String,
    val summaryDetail: String
) {
    val cardKey: String
        get() = appId?.let { "bb_${it.name}" }
            ?: "dev_${deviceApp?.packageName.orEmpty()}/${deviceApp?.activityName.orEmpty()}"
}

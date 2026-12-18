package com.lfa.bbplaybook.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object PlayBookColors {
    // Dark & Chrome Shell Tokens (Status Bar, Clock, Media)
    val ObsidianBase = Color(0xFF0A0B0D)
    val SlateSurface = Color(0xFF14171C)
    val PanelElevated = Color(0xFF1C2028)
    val PanelDetail = Color(0xFF12151A)
    val StatusBarTop = Color(0xFF252A33)
    val StatusBarBottom = Color(0xFF0C0E12)
    val BevelHighlight = Color(0xFF5C6472)
    val BevelBorder = Color(0xFF2D323C)
    val MetallicMid = Color(0xFF363C47)
    val PlayBookCyan = Color(0xFF00A8E8)
    val PlayBookBlueDeep = Color(0xFF006EA6)
    val AmberOrangeTop = Color(0xFFFA9C2E)
    val AmberOrangeBottom = Color(0xFFBF5D06)
    val TextBright = Color(0xFFF4F7FA)
    val TextSilver = Color(0xFFB4BDC9)
    val TextDim = Color(0xFF6E7785)
    val AlertCrimson = Color(0xFFD93B3E)
    val StatusGreen = Color(0xFF2ECC71)

    // Authentic PlayBook OS 2.0 Brushed Silver, LCD & Light Productivity Tokens
    val SilverChassisTop = Color(0xFFE7EBF0)
    val SilverChassisMid = Color(0xFFCFD6DF)
    val SilverChassisBottom = Color(0xFFB6C0CB)
    val LcdGreenTop = Color(0xFFDDE7D6)
    val LcdGreenBottom = Color(0xFFC4D4BB)
    val LcdInkDark = Color(0xFF141B16)
    val LcdSubInk = Color(0xFF455549)
    val PaperWhite = Color(0xFFFFFFFF)
    val PaperOffWhite = Color(0xFFF3F6F9)
    val SidebarSilver = Color(0xFFE7ECF2)
    val ChromeToolbarTop = Color(0xFFEEF2F6)
    val ChromeToolbarBottom = Color(0xFFCFD6DF)
    val MemoPaperYellow = Color(0xFFFFFCE6)
    val MemoRuleLine = Color(0xFFD8DFC8)
    val MemoMarginRed = Color(0xFFDC7E7E)
    val InkPrimary = Color(0xFF161B22)
    val InkSecondary = Color(0xFF525D6A)
    val InkMuted = Color(0xFF818D9C)
    val LightBorder = Color(0xFFC5CED9)
    val PlayBookRoyalBlue = Color(0xFF1E7CC8)
    val PlayBookOrange = Color(0xFFEB831C)
    val PlayBookRed = Color(0xFFCC3B31)

    // Authentic Real-Photo PlayBook Calculator Tokens (02_calculadora_playbook.jpg)
    val CalcPetrolTop = Color(0xFF0C72A3)
    val CalcPetrolMid = Color(0xFF066290)
    val CalcPetrolBottom = Color(0xFF00527A)
    val CalcPaperCream = Color(0xFFFFFDF7)
    val CalcPaperWarm = Color(0xFFFAF5E6)
    val CalcPaperRollHeader = Color(0xFFF9FBFC)
    val CalcPaperYellowTop = Color(0xFFF6E8B8)
    val CalcPaperYellowMid = Color(0xFFF1E1AA)
    val CalcPaperYellowBottom = Color(0xFFEAD79C)
    val CalcPaperYellowShadow = Color(0xFFDCC686)
    val CalcGraphiteTop = Color(0xFF4C5057)
    val CalcGraphiteBottom = Color(0xFF383C42)
    val CalcChannelDark = Color(0xFF1E2126)
    val CalcLcdTop = Color(0xFF3B322E)
    val CalcLcdBottom = Color(0xFF2A2320)

    // Authentic Real-Photo GroovyNotes Spiral Notebook Tokens (03_groovynotes_cuaderno.jpg)
    val GroovyTabOrange = Color(0xFFF57C20)
    val GroovyTabLavender = Color(0xFFC9BCE6)
    val GroovyTabPink = Color(0xFFF0468C)
    val GroovyTabPurple = Color(0xFF8A6BC1)
    val GroovyTabGreen = Color(0xFF00D65B)
    val GroovyCreamPage = Color(0xFFF5E5C0)
    val GroovyCreamPageDark = Color(0xFFECD6A6)
    val GroovyMonthOchre = Color(0xFFD9A86C)
    val GroovyMonthOchreDark = Color(0xFFC69255)
    val GroovySelectedRow = Color(0xFFE5BC82)
    val GroovyRuledLine = Color(0xFFD5E6F5)
}

object PlayBookTypography {
    val DisplayLcd = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 46.sp,
        lineHeight = 50.sp,
        color = PlayBookColors.LcdInkDark
    )
    val PanelTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        color = PlayBookColors.TextBright
    )
    val SectionCap = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 1.1.sp,
        color = PlayBookColors.PlayBookRoyalBlue
    )
    val Body = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = PlayBookColors.TextBright
    )
    val Caption = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = PlayBookColors.TextSilver
    )
}

private val PlayBookColorScheme = darkColorScheme(
    primary = PlayBookColors.PlayBookCyan,
    onPrimary = Color.Black,
    secondary = PlayBookColors.PlayBookBlueDeep,
    onSecondary = Color.White,
    background = PlayBookColors.ObsidianBase,
    onBackground = PlayBookColors.TextBright,
    surface = PlayBookColors.SlateSurface,
    onSurface = PlayBookColors.TextBright,
    surfaceVariant = PlayBookColors.PanelElevated,
    onSurfaceVariant = PlayBookColors.TextSilver,
    outline = PlayBookColors.BevelBorder,
    error = PlayBookColors.AlertCrimson,
    onError = Color.White
)

private val PlayBookComposeTypography = Typography(
    displayLarge = PlayBookTypography.DisplayLcd,
    titleLarge = PlayBookTypography.PanelTitle,
    titleSmall = PlayBookTypography.SectionCap,
    bodyLarge = PlayBookTypography.Body,
    bodyMedium = PlayBookTypography.Caption
)

@Composable
fun PlayBookTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PlayBookColorScheme,
        typography = PlayBookComposeTypography,
        content = content
    )
}

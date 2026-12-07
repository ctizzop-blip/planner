package com.planner.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Colors for one visual state of a glossy two-tone control. */
@Immutable
data class GlossColors(
    val top1: Color,
    val top2: Color,
    val bottom1: Color,
    val bottom2: Color,
    val border: Color,
    val innerHighlight: Color,
    val text: Color,
) {
    fun lerpTo(other: GlossColors, fraction: Float): GlossColors = GlossColors(
        top1 = lerp(top1, other.top1, fraction),
        top2 = lerp(top2, other.top2, fraction),
        bottom1 = lerp(bottom1, other.bottom1, fraction),
        bottom2 = lerp(bottom2, other.bottom2, fraction),
        border = lerp(border, other.border, fraction),
        innerHighlight = lerp(innerHighlight, other.innerHighlight, fraction),
        text = lerp(text, other.text, fraction),
    )
}

@Immutable
data class AeroColors(
    val isDark: Boolean,
    // Desktop
    val desktopTop: Color,
    val desktopBottom: Color,
    val desktopStreak: Color,
    // Glass
    val glassTint: Color,
    val glassOuterBorder: Color,
    val glassInnerBorder: Color,
    val titleText: Color,
    val titleGlow: Color,
    val taskbarTint: Color,
    val taskbarGlow: Color,
    // Window body and panes
    val windowBody: Color,
    val contentPane: Color,
    val paneBorder: Color,
    val rule: Color,
    // Accent and hot-tracking
    val accent: Color,
    val hotFill: Color,
    val hotBorder: Color,
    val focusGlow: Color,
    // Text
    val text: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    val heading: Color,
    val link: Color,
    // Buttons
    val buttonNormal: GlossColors,
    val buttonHotBlue: GlossColors,
    val buttonHotOrange: GlossColors,
    val buttonDisabled: GlossColors,
    val closeHot: GlossColors,
    // Explorer list selection
    val hoverTop: Color,
    val hoverBottom: Color,
    val hoverBorder: Color,
    val selectionTop: Color,
    val selectionBottom: Color,
    val selectionBorder: Color,
    val listSolidSelection: Color,
    val listSolidSelectionText: Color,
    // Menus
    val menuBackground: Color,
    val menuGutter: Color,
    val menuGutterLine: Color,
    val menuBorder: Color,
    // Tooltip / balloon / info bar
    val tooltipTop: Color,
    val tooltipBottom: Color,
    val tooltipBorder: Color,
    val balloonTop: Color,
    val balloonBottom: Color,
    val balloonBorder: Color,
    val infoBarBackground: Color,
    val infoBarBorder: Color,
    // Progress
    val progressTrackTop: Color,
    val progressTrackBottom: Color,
    val progressTrackBorder: Color,
    val progressFillTop: Color,
    val progressFillBottom: Color,
    val progressFillBorder: Color,
    // Inputs
    val inputBackground: Color,
    val inputBorder: Color,
    val inputBorderFocused: Color,
    val checkMark: Color,
    // Dialog
    val dialogStrip: Color,
    val dialogStripBorder: Color,
    // Control Panel task pane (left column of Settings)
    val panelPaneTop: Color,
    val panelPaneBottom: Color,
    val panelPaneBorder: Color,
) {
    /**
     * Glass tint for an arbitrary hue (quadrant colors, user presets). Light mode keeps the hue
     * at Aero's translucency; Basic Dark mixes the hue into charcoal so it reads as "tinted smoke".
     */
    fun glassFor(hue: Color): Color =
        if (isDark) lerp(CharcoalGlass, hue, 0.28f).copy(alpha = GlassLayers.DARK_TINT_ALPHA)
        else hue.copy(alpha = GlassLayers.LIGHT_TINT_ALPHA)

    companion object {
        val CharcoalGlass = Color(0xFF2B2B2B)
    }
}

/** Fixed hues for the Eisenhower quadrants. */
object QuadrantHues {
    val Do = Color(0xFFD9534F)
    val Schedule = Color(0xFF4A8FD9)
    val Delegate = Color(0xFFE8A33B)
    val Eliminate = Color(0xFF9A9A9A)
}

/** Alpha constants shared by the glass renderer and the contrast unit test. */
object GlassLayers {
    const val LIGHT_TINT_ALPHA = 0.60f
    const val DARK_TINT_ALPHA = 0.70f
    const val LIGHT_WASH = 0.25f
    const val DARK_WASH = 0.05f
    const val LIGHT_GLOSS_TOP = 0.55f
    const val LIGHT_GLOSS_BOTTOM = 0.12f
    const val DARK_GLOSS_TOP = 0.15f
    const val DARK_GLOSS_BOTTOM = 0.03f
    const val BLUR_RADIUS_DP = 18f
}

private val LightButtonNormal = GlossColors(
    top1 = Color(0xFFF2F2F2), top2 = Color(0xFFEBEBEB),
    bottom1 = Color(0xFFDDDDDD), bottom2 = Color(0xFFCFCFCF),
    border = Color(0xFF707070), innerHighlight = Color(0xCCFFFFFF), text = Color(0xFF1E1E1E),
)

fun aeroLightColors(tintHue: Color): AeroColors = AeroColors(
    isDark = false,
    desktopTop = Color(0xFF1C5A8C),
    desktopBottom = Color(0xFF5FA2D8),
    desktopStreak = Color(0x1FFFFFFF),
    glassTint = tintHue.copy(alpha = GlassLayers.LIGHT_TINT_ALPHA),
    glassOuterBorder = Color(0xB3203040),
    glassInnerBorder = Color(0x99FFFFFF),
    titleText = Color(0xFF1E1E1E),
    titleGlow = Color(0xF2FFFFFF),
    taskbarTint = Color(0xC70A1828),
    taskbarGlow = Color(0xFF9FD8FF),
    windowBody = Color(0xFFF0F0F0),
    contentPane = Color(0xFFFFFFFF),
    paneBorder = Color(0xFFABADB3),
    rule = Color(0xFFC5D2E6),
    accent = Color(0xFF3C7FB1),
    hotFill = Color(0xFFCDE8FF),
    hotBorder = Color(0xFF7DA2CE),
    focusGlow = Color(0xFF5AB4F0),
    text = Color(0xFF1E1E1E),
    textSecondary = Color(0xFF5A5A5A),
    textDisabled = Color(0xFF8D8D8D),
    heading = Color(0xFF1E3287),
    link = Color(0xFF0066CC),
    buttonNormal = LightButtonNormal,
    buttonHotBlue = GlossColors(
        top1 = Color(0xFFE5F4FC), top2 = Color(0xFFC4E5F6),
        bottom1 = Color(0xFF98D1EF), bottom2 = Color(0xFF68B3DB),
        border = Color(0xFF2C628B), innerHighlight = Color(0x99FFFFFF), text = Color(0xFF1E1E1E),
    ),
    buttonHotOrange = GlossColors(
        top1 = Color(0xFFFFF4DC), top2 = Color(0xFFFFE2A6),
        bottom1 = Color(0xFFFFC85C), bottom2 = Color(0xFFF5A83A),
        border = Color(0xFFB37A22), innerHighlight = Color(0x99FFFFFF), text = Color(0xFF1E1E1E),
    ),
    buttonDisabled = GlossColors(
        top1 = Color(0xFFF4F4F4), top2 = Color(0xFFF4F4F4),
        bottom1 = Color(0xFFF4F4F4), bottom2 = Color(0xFFF4F4F4),
        border = Color(0xFFADB2B5), innerHighlight = Color(0x00FFFFFF), text = Color(0xFF7A7A7A),
    ),
    closeHot = GlossColors(
        top1 = Color(0xFFF2A896), top2 = Color(0xFFE5705A),
        bottom1 = Color(0xFFCB3B26), bottom2 = Color(0xFFD8553C),
        border = Color(0xFF6B1A10), innerHighlight = Color(0x66FFFFFF), text = Color.White,
    ),
    hoverTop = Color(0xFFFAFBFD), hoverBottom = Color(0xFFEBF3FD), hoverBorder = Color(0xFFB8D6FB),
    selectionTop = Color(0xFFDCEBFC), selectionBottom = Color(0xFFC1DBFC), selectionBorder = Color(0xFF7DA2CE),
    listSolidSelection = Color(0xFF3399FF), listSolidSelectionText = Color.White,
    menuBackground = Color(0xFFF0F0F0), menuGutter = Color(0xFFF1F1F1),
    menuGutterLine = Color(0xFFE2E3E3), menuBorder = Color(0xFF979797),
    tooltipTop = Color(0xFFFFFFFF), tooltipBottom = Color(0xFFE4E5F0), tooltipBorder = Color(0xFF767676),
    balloonTop = Color(0xFFFFFFFF), balloonBottom = Color(0xFFE6EAF2), balloonBorder = Color(0xFF6E7A88),
    infoBarBackground = Color(0xFFFFFFE1), infoBarBorder = Color(0xFFD9C47A),
    progressTrackTop = Color(0xFFF3F3F3), progressTrackBottom = Color(0xFFDADADA),
    progressTrackBorder = Color(0xFFBCBCBC),
    progressFillTop = Color(0xFFCDF2B6), progressFillBottom = Color(0xFF3FB521),
    progressFillBorder = Color(0xFF2E8C17),
    inputBackground = Color.White, inputBorder = Color(0xFFABADB3), inputBorderFocused = Color(0xFF3D7BAD),
    checkMark = Color(0xFF2B4B83),
    dialogStrip = Color(0xFFF0F0F0), dialogStripBorder = Color(0xFFDFDFDF),
    panelPaneTop = Color(0xFFF1F7FD), panelPaneBottom = Color(0xFFE2EEFA), panelPaneBorder = Color(0xFFB9D1EA),
)

fun aeroBasicDarkColors(tintHue: Color): AeroColors = AeroColors(
    isDark = true,
    desktopTop = Color(0xFF0E1E2E),
    desktopBottom = Color(0xFF28435E),
    desktopStreak = Color(0x0FFFFFFF),
    glassTint = androidx.compose.ui.graphics.lerp(AeroColors.CharcoalGlass, tintHue, 0.18f)
        .copy(alpha = GlassLayers.DARK_TINT_ALPHA),
    glassOuterBorder = Color(0xE6000000),
    glassInnerBorder = Color(0x40FFFFFF),
    titleText = Color(0xFFF2F2F2),
    titleGlow = Color(0xCC000000),
    taskbarTint = Color(0xCC101010),
    taskbarGlow = Color(0xFF6FB6E8),
    windowBody = Color(0xFF2E2E2E),
    contentPane = Color(0xFF232323),
    paneBorder = Color(0xFF5A5A5A),
    rule = Color(0xFF4A5568),
    accent = Color(0xFF5DA0D6),
    hotFill = Color(0xFF29425A),
    hotBorder = Color(0xFF5D86B5),
    focusGlow = Color(0xFF5AB4F0),
    text = Color(0xFFEAEAEA),
    textSecondary = Color(0xFFB4B4B4),
    textDisabled = Color(0xFF7D7D7D),
    heading = Color(0xFF9CC3F5),
    link = Color(0xFF79B8FF),
    buttonNormal = GlossColors(
        top1 = Color(0xFF555555), top2 = Color(0xFF494949),
        bottom1 = Color(0xFF3B3B3B), bottom2 = Color(0xFF323232),
        border = Color(0xFF141414), innerHighlight = Color(0x40FFFFFF), text = Color(0xFFF0F0F0),
    ),
    buttonHotBlue = GlossColors(
        top1 = Color(0xFF5C8DB4), top2 = Color(0xFF3F739D),
        bottom1 = Color(0xFF2A5D87), bottom2 = Color(0xFF346C99),
        border = Color(0xFF0D2236), innerHighlight = Color(0x40FFFFFF), text = Color.White,
    ),
    buttonHotOrange = GlossColors(
        top1 = Color(0xFFB7894A), top2 = Color(0xFF9C6C2C),
        bottom1 = Color(0xFF85561A), bottom2 = Color(0xFF9A6522),
        border = Color(0xFF2E1C05), innerHighlight = Color(0x40FFFFFF), text = Color.White,
    ),
    buttonDisabled = GlossColors(
        top1 = Color(0xFF353535), top2 = Color(0xFF353535),
        bottom1 = Color(0xFF353535), bottom2 = Color(0xFF353535),
        border = Color(0xFF4A4A4A), innerHighlight = Color(0x00FFFFFF), text = Color(0xFF8A8A8A),
    ),
    closeHot = GlossColors(
        top1 = Color(0xFFE08A78), top2 = Color(0xFFCC5A44),
        bottom1 = Color(0xFFB0301C), bottom2 = Color(0xFFC24830),
        border = Color(0xFF3A0B05), innerHighlight = Color(0x40FFFFFF), text = Color.White,
    ),
    hoverTop = Color(0xFF34404C), hoverBottom = Color(0xFF2C3946), hoverBorder = Color(0xFF4F6E92),
    selectionTop = Color(0xFF34506E), selectionBottom = Color(0xFF2A4460), selectionBorder = Color(0xFF6C93C2),
    listSolidSelection = Color(0xFF2F6DB3), listSolidSelectionText = Color.White,
    menuBackground = Color(0xFF2B2B2B), menuGutter = Color(0xFF303030),
    menuGutterLine = Color(0xFF444444), menuBorder = Color(0xFF111111),
    tooltipTop = Color(0xFF3C3C3C), tooltipBottom = Color(0xFF2C2C2C), tooltipBorder = Color(0xFF111111),
    balloonTop = Color(0xFF3A3F46), balloonBottom = Color(0xFF2A2E34), balloonBorder = Color(0xFF0E0E0E),
    infoBarBackground = Color(0xFF4A4526), infoBarBorder = Color(0xFF7C6F33),
    progressTrackTop = Color(0xFF3A3A3A), progressTrackBottom = Color(0xFF2A2A2A),
    progressTrackBorder = Color(0xFF151515),
    progressFillTop = Color(0xFF9EDC85), progressFillBottom = Color(0xFF2E9418),
    progressFillBorder = Color(0xFF155206),
    inputBackground = Color(0xFF1C1C1C), inputBorder = Color(0xFF5A5A5A), inputBorderFocused = Color(0xFF5DA0D6),
    checkMark = Color(0xFFBFD8FF),
    dialogStrip = Color(0xFF2E2E2E), dialogStripBorder = Color(0xFF3E3E3E),
    panelPaneTop = Color(0xFF2C3440), panelPaneBottom = Color(0xFF232A33), panelPaneBorder = Color(0xFF3D4856),
)

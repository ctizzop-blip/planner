package com.planner.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.planner.R
import com.planner.domain.settings.GlassTintPreset
import com.planner.domain.settings.ThemeMode
import com.planner.ui.shell.ScreenWindow
import com.planner.ui.theme.icons.AeroIcons
import com.planner.ui.theme.components.AeroComboBox
import com.planner.ui.theme.components.AeroLink
import com.planner.ui.theme.components.AeroRadioButton
import com.planner.ui.theme.components.FieldLabel
import com.planner.ui.theme.components.GroupBox

/** Phase (a) settings: theme + tint so the design system can be checked. Full Control Panel in phase (f). */
@Composable
fun SettingsScreen(onOpenGallery: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    ScreenWindow(title = stringResource(R.string.tab_settings), icon = AeroIcons.Settings) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            GroupBox(stringResource(R.string.settings_appearance)) {
                FieldLabel(stringResource(R.string.settings_theme))
                ThemeMode.entries.forEach { mode ->
                    AeroRadioButton(
                        selected = settings.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        label = stringResource(mode.labelRes()),
                    )
                }
                Spacer(Modifier.height(8.dp))
                FieldLabel(stringResource(R.string.settings_glass_tint))
                val tintLabels = GlassTintPreset.entries.associateWith { stringResource(it.labelRes()) }
                AeroComboBox(
                    items = GlassTintPreset.entries,
                    selected = settings.glassTint,
                    onSelect = viewModel::setGlassTint,
                    itemLabel = { tintLabels.getValue(it) },
                    contentDescription = stringResource(R.string.settings_glass_tint),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(20.dp))
            GroupBox(stringResource(R.string.settings_developer)) {
                AeroLink(stringResource(R.string.settings_open_gallery), onOpenGallery)
            }
        }
    }
}

fun ThemeMode.labelRes() = when (this) {
    ThemeMode.AERO -> R.string.theme_aero
    ThemeMode.BASIC_DARK -> R.string.theme_basic_dark
    ThemeMode.SYSTEM -> R.string.theme_system
}

fun GlassTintPreset.labelRes() = when (this) {
    GlassTintPreset.SKY -> R.string.tint_sky
    GlassTintPreset.TEAL -> R.string.tint_teal
    GlassTintPreset.VIOLET -> R.string.tint_violet
    GlassTintPreset.ROSE -> R.string.tint_rose
    GlassTintPreset.LEAF -> R.string.tint_leaf
    GlassTintPreset.GRAPHITE -> R.string.tint_graphite
}

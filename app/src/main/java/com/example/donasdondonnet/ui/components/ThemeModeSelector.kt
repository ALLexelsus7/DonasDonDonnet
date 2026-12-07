package com.example.donasdondonnet.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.donasdondonnet.R
import com.example.donasdondonnet.domain.model.ThemeMode
import com.example.donasdondonnet.ui.theme.DonasDonDonnetTheme

/** Selector Claro / Oscuro / Auto (Lux), con el mismo estilo que el perfil del cliente. */
@Composable
fun ThemeModeSelector(
    selectedMode: ThemeMode,
    onModeSelected: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        ThemeMode.LIGHT to stringResource(R.string.profile_theme_light),
        ThemeMode.DARK to stringResource(R.string.profile_theme_dark),
        ThemeMode.AUTO_LUX to stringResource(R.string.profile_theme_auto_lux),
    )
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (mode, label) ->
            val icon = when (mode) {
                ThemeMode.LIGHT -> Icons.Outlined.LightMode
                ThemeMode.DARK -> Icons.Outlined.DarkMode
                ThemeMode.AUTO_LUX -> Icons.Outlined.BrightnessAuto
            }
            SegmentedButton(
                selected = selectedMode == mode,
                onClick = { onModeSelected(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Preview(name = "Light")
@Composable
private fun ThemeModeSelectorLightPreview() {
    DonasDonDonnetTheme(darkTheme = false) {
        Surface { ThemeModeSelector(selectedMode = ThemeMode.AUTO_LUX, onModeSelected = {}) }
    }
}

@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ThemeModeSelectorDarkPreview() {
    DonasDonDonnetTheme(darkTheme = true) {
        Surface { ThemeModeSelector(selectedMode = ThemeMode.DARK, onModeSelected = {}) }
    }
}

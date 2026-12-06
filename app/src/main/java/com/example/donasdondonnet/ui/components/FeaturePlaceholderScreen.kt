package com.example.donasdondonnet.ui.components

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.donasdondonnet.R
import com.example.donasdondonnet.ui.theme.DonasDonDonnetTheme

@Composable
fun FeaturePlaceholderScreen(
    @StringRes titleRes: Int,
    targetPackageHint: String,
    modifier: Modifier = Modifier,
    headerContent: (@Composable () -> Unit)? = null,
    @StringRes primaryActionLabelRes: Int? = null,
    onPrimaryAction: (() -> Unit)? = null,
    @StringRes secondaryActionLabelRes: Int? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
            shape = MaterialTheme.shapes.large,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (headerContent != null) {
                    headerContent()
                    Spacer(modifier = Modifier.height(16.dp))
                }
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.placeholder_subtitle, targetPackageHint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (primaryActionLabelRes != null && onPrimaryAction != null) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onPrimaryAction,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(text = stringResource(primaryActionLabelRes))
                    }
                }
                if (secondaryActionLabelRes != null && onSecondaryAction != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onSecondaryAction,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(text = stringResource(secondaryActionLabelRes))
                    }
                }
            }
        }
    }
}

@Preview(name = "Placeholder - Light")
@Composable
private fun FeaturePlaceholderLightPreview() {
    DonasDonDonnetTheme(darkTheme = false) {
        FeaturePlaceholderScreen(
            titleRes = R.string.screen_login_title,
            targetPackageHint = "ui/screens/auth/",
            primaryActionLabelRes = R.string.action_enter_customer,
            onPrimaryAction = {},
            secondaryActionLabelRes = R.string.action_enter_staff,
            onSecondaryAction = {},
        )
    }
}

@Preview(name = "Placeholder - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FeaturePlaceholderDarkPreview() {
    DonasDonDonnetTheme(darkTheme = true) {
        FeaturePlaceholderScreen(
            titleRes = R.string.screen_login_title,
            targetPackageHint = "ui/screens/auth/",
            primaryActionLabelRes = R.string.action_enter_customer,
            onPrimaryAction = {},
            secondaryActionLabelRes = R.string.action_enter_staff,
            onSecondaryAction = {},
        )
    }
}

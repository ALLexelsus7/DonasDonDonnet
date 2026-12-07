package com.example.donasdondonnet.ui.screens.staff.promotions

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.donasdondonnet.R
import com.example.donasdondonnet.domain.model.FieldError
import com.example.donasdondonnet.domain.model.Promotion
import com.example.donasdondonnet.domain.model.PromotionField
import com.example.donasdondonnet.domain.model.StaffRules
import com.example.donasdondonnet.ui.screens.staff.StaffCard
import com.example.donasdondonnet.ui.screens.staff.StaffEmptyState
import com.example.donasdondonnet.ui.screens.staff.StaffScreenHeader
import com.example.donasdondonnet.ui.screens.staff.StaffSectionTitle
import com.example.donasdondonnet.ui.screens.staff.formatShortDateTime
import com.example.donasdondonnet.ui.screens.staff.resolve
import com.example.donasdondonnet.ui.theme.DonasDonDonnetTheme
import org.koin.androidx.compose.koinViewModel

private data class PromotionTemplate(
    @param:StringRes val titleRes: Int,
    @param:StringRes val bodyRes: Int,
)

private val promotionTemplates = listOf(
    PromotionTemplate(R.string.promotions_template_2x1_title, R.string.promotions_template_2x1_body),
    PromotionTemplate(R.string.promotions_template_combo_title, R.string.promotions_template_combo_body),
    PromotionTemplate(R.string.promotions_template_fresh_title, R.string.promotions_template_fresh_body),
    PromotionTemplate(R.string.promotions_template_season_title, R.string.promotions_template_season_body),
)

@Composable
fun PromotionsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PromotionsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is PromotionsEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message.resolve(context))
            }
        }
    }

    // Android 13+: pedimos permiso de notificaciones para que este teléfono también muestre la promoción.
    // La promoción se envía aunque el permiso se rechace (les llega a los clientes de todos modos).
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { viewModel.onSend() }

    val onSendClick = {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.onSend()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        PromotionsScreen(
            uiState = uiState,
            onBack = onBack,
            onTemplateSelected = viewModel::onTemplateSelected,
            onTitleChange = viewModel::onTitleChange,
            onBodyChange = viewModel::onBodyChange,
            onSend = onSendClick,
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }
}

@Composable
fun PromotionsScreen(
    uiState: PromotionsUiState,
    onBack: () -> Unit,
    onTemplateSelected: (title: String, body: String) -> Unit,
    onTitleChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                StaffScreenHeader(
                    title = stringResource(R.string.screen_staff_promotions_title),
                    subtitle = stringResource(R.string.promotions_subtitle),
                    onBack = onBack,
                )
            }

            item {
                StaffSectionTitle(text = stringResource(R.string.promotions_templates_title))
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(promotionTemplates, key = { it.titleRes }) { template ->
                        AssistChip(
                            onClick = {
                                onTemplateSelected(
                                    context.getString(template.titleRes),
                                    context.getString(template.bodyRes),
                                )
                            },
                            label = { Text(text = stringResource(template.titleRes)) },
                        )
                    }
                }
            }

            item {
                StaffCard {
                    OutlinedTextField(
                        value = uiState.title,
                        onValueChange = onTitleChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(text = stringResource(R.string.promotions_field_title)) },
                        singleLine = true,
                        isError = PromotionField.TITLE in uiState.errors,
                        supportingText = {
                            CounterSupportingText(
                                error = uiState.errors[PromotionField.TITLE]
                                    ?.let { promotionErrorText(it, StaffRules.PROMOTION_TITLE_MAX) },
                                length = uiState.title.length,
                                max = StaffRules.PROMOTION_TITLE_MAX,
                            )
                        },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = uiState.body,
                        onValueChange = onBodyChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(text = stringResource(R.string.promotions_field_body)) },
                        minLines = 3,
                        maxLines = 5,
                        isError = PromotionField.BODY in uiState.errors,
                        supportingText = {
                            CounterSupportingText(
                                error = uiState.errors[PromotionField.BODY]
                                    ?.let { promotionErrorText(it, StaffRules.PROMOTION_BODY_MAX, isBody = true) },
                                length = uiState.body.length,
                                max = StaffRules.PROMOTION_BODY_MAX,
                            )
                        },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                }
            }

            item {
                StaffSectionTitle(text = stringResource(R.string.promotions_preview_title))
                Spacer(modifier = Modifier.height(8.dp))
                NotificationPreview(title = uiState.title, body = uiState.body)
            }

            item {
                Button(
                    onClick = onSend,
                    enabled = !uiState.isSending,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    if (uiState.isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.promotions_send))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.promotions_delivery_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item { StaffSectionTitle(text = stringResource(R.string.promotions_history_title)) }

            when {
                uiState.isHistoryLoading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                uiState.history.isEmpty() -> item {
                    StaffEmptyState(text = stringResource(R.string.promotions_history_empty))
                }

                else -> items(uiState.history, key = { it.id }) { promotion ->
                    PromotionHistoryItem(promotion = promotion)
                }
            }
        }
    }
}

@Composable
private fun NotificationPreview(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_donut),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.promotions_preview_app, stringResource(R.string.app_name)),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title.ifBlank { stringResource(R.string.promotions_preview_placeholder_title) },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = body.ifBlank { stringResource(R.string.promotions_preview_placeholder_body) },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun PromotionHistoryItem(
    promotion: Promotion,
    modifier: Modifier = Modifier,
) {
    StaffCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = promotion.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatShortDateTime(promotion.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = promotion.body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CounterSupportingText(
    error: String?,
    length: Int,
    max: Int,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(text = error.orEmpty(), modifier = Modifier.weight(1f))
        Text(text = stringResource(R.string.editor_char_counter, length, max))
    }
}

@Composable
private fun promotionErrorText(error: FieldError, max: Int, isBody: Boolean = false): String = when (error) {
    FieldError.TOO_LONG -> stringResource(R.string.promotions_error_too_long, max)
    else -> stringResource(
        if (isBody) R.string.promotions_error_body_required else R.string.promotions_error_title_required,
    )
}

// ---------------------------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------------------------

private fun previewState() = PromotionsUiState(
    title = "¡2x1 en glaseadas!",
    body = "¡Hoy 2x1 en donas de glaseado clásico! Solo en mostrador.",
    isHistoryLoading = false,
    history = listOf(
        Promotion("1", "Recién horneadas", "Acaban de salir del horno nuestras donas rellenas.", System.currentTimeMillis()),
    ),
)

@Preview(name = "Light", showBackground = true, heightDp = 1000)
@Composable
private fun PromotionsScreenLightPreview() {
    DonasDonDonnetTheme(darkTheme = false) {
        PromotionsScreen(
            uiState = previewState(),
            onBack = {}, onTemplateSelected = { _, _ -> }, onTitleChange = {}, onBodyChange = {}, onSend = {},
        )
    }
}

@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true, heightDp = 1000)
@Composable
private fun PromotionsScreenDarkPreview() {
    DonasDonDonnetTheme(darkTheme = true) {
        PromotionsScreen(
            uiState = previewState(),
            onBack = {}, onTemplateSelected = { _, _ -> }, onTitleChange = {}, onBodyChange = {}, onSend = {},
        )
    }
}

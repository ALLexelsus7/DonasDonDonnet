package com.example.donasdondonnet.ui.screens.staff.inventory

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BakeryDining
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.donasdondonnet.R
import com.example.donasdondonnet.domain.model.Category
import com.example.donasdondonnet.domain.model.FieldError
import com.example.donasdondonnet.domain.model.ProductField
import com.example.donasdondonnet.domain.model.Season
import com.example.donasdondonnet.domain.model.StaffRules
import com.example.donasdondonnet.ui.components.CameraCaptureDialog
import com.example.donasdondonnet.ui.screens.staff.StaffCard
import com.example.donasdondonnet.ui.screens.staff.StaffEmptyState
import com.example.donasdondonnet.ui.screens.staff.StaffScreenHeader
import com.example.donasdondonnet.ui.screens.staff.resolve
import com.example.donasdondonnet.ui.theme.DonasDonDonnetTheme
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ProductEditorRoute(
    productId: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProductEditorViewModel = koinViewModel(parameters = { parametersOf(productId.orEmpty()) }),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ProductEditorEvent.Saved -> onBack()
                is ProductEditorEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message.resolve(context))
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        ProductEditorScreen(
            uiState = uiState,
            onBack = onBack,
            onTitleChange = viewModel::onTitleChange,
            onDescriptionChange = viewModel::onDescriptionChange,
            onPriceChange = viewModel::onPriceChange,
            onStockChange = viewModel::onStockChange,
            onCategorySelected = viewModel::onCategorySelected,
            onSeasonToggled = viewModel::onSeasonToggled,
            onActiveChange = viewModel::onActiveChange,
            onRewardEligibleChange = viewModel::onRewardEligibleChange,
            onTakePhoto = viewModel::onOpenCamera,
            onSave = viewModel::onSave,
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }

    if (uiState.isCameraOpen) {
        CameraCaptureDialog(
            title = stringResource(R.string.editor_camera_title),
            onPhotoTaken = viewModel::onPhotoTaken,
            onDismiss = viewModel::onDismissCamera,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductEditorScreen(
    uiState: ProductEditorUiState,
    onBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onStockChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onSeasonToggled: (String) -> Unit,
    onActiveChange: (Boolean) -> Unit,
    onRewardEligibleChange: (Boolean) -> Unit,
    onTakePhoto: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                    title = stringResource(if (uiState.isNew) R.string.editor_title_new else R.string.editor_title_edit),
                    onBack = onBack,
                )
            }

            if (uiState.isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
                return@LazyColumn
            }

            if (uiState.notFound) {
                item { StaffEmptyState(text = stringResource(R.string.editor_not_found)) }
                return@LazyColumn
            }

            item {
                PhotoSection(
                    imageUrl = uiState.imageUrl,
                    onTakePhoto = onTakePhoto,
                )
            }

            item {
                StaffCard {
                    OutlinedTextField(
                        value = uiState.title,
                        onValueChange = onTitleChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(text = stringResource(R.string.editor_field_title)) },
                        singleLine = true,
                        isError = ProductField.TITLE in uiState.errors,
                        supportingText = {
                            FieldSupportingText(
                                error = uiState.errors[ProductField.TITLE]?.let { productErrorText(ProductField.TITLE, it) },
                                length = uiState.title.length,
                                max = StaffRules.PRODUCT_TITLE_MAX,
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next,
                        ),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = uiState.description,
                        onValueChange = onDescriptionChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(text = stringResource(R.string.editor_field_description)) },
                        minLines = 2,
                        maxLines = 4,
                        isError = ProductField.DESCRIPTION in uiState.errors,
                        supportingText = {
                            FieldSupportingText(
                                error = uiState.errors[ProductField.DESCRIPTION]
                                    ?.let { productErrorText(ProductField.DESCRIPTION, it) },
                                length = uiState.description.length,
                                max = StaffRules.PRODUCT_DESCRIPTION_MAX,
                            )
                        },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = uiState.priceText,
                            onValueChange = onPriceChange,
                            modifier = Modifier.weight(1f),
                            label = { Text(text = stringResource(R.string.editor_field_price)) },
                            prefix = { Text(text = stringResource(R.string.editor_price_prefix)) },
                            singleLine = true,
                            isError = ProductField.PRICE in uiState.errors,
                            supportingText = uiState.errors[ProductField.PRICE]?.let { error ->
                                { Text(text = productErrorText(ProductField.PRICE, error)) }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                        )
                        OutlinedTextField(
                            value = uiState.stockText,
                            onValueChange = onStockChange,
                            modifier = Modifier.weight(1f),
                            label = { Text(text = stringResource(R.string.editor_field_stock)) },
                            singleLine = true,
                            isError = ProductField.STOCK in uiState.errors,
                            supportingText = uiState.errors[ProductField.STOCK]?.let { error ->
                                { Text(text = productErrorText(ProductField.STOCK, error)) }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                            ),
                        )
                    }
                }
            }

            item {
                StaffCard {
                    Text(
                        text = stringResource(R.string.editor_section_category),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        uiState.categories.forEach { category ->
                            FilterChip(
                                selected = uiState.categoryId == category.id,
                                onClick = { onCategorySelected(category.id) },
                                label = { Text(text = category.name) },
                            )
                        }
                    }
                    uiState.errors[ProductField.CATEGORY]?.let { error ->
                        Text(
                            text = productErrorText(ProductField.CATEGORY, error),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    if (uiState.seasons.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.editor_section_seasons),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.editor_seasons_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            uiState.seasons.forEach { season ->
                                FilterChip(
                                    selected = season.id in uiState.seasonIds,
                                    onClick = { onSeasonToggled(season.id) },
                                    label = { Text(text = season.name) },
                                )
                            }
                        }
                    }
                }
            }

            item {
                StaffCard {
                    SwitchRow(
                        label = stringResource(R.string.editor_switch_active),
                        checked = uiState.isActive,
                        onCheckedChange = onActiveChange,
                    )
                    SwitchRow(
                        label = stringResource(R.string.editor_switch_reward),
                        checked = uiState.isRewardEligible,
                        onCheckedChange = onRewardEligibleChange,
                    )
                }
            }

            item {
                Button(
                    onClick = onSave,
                    enabled = !uiState.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(text = stringResource(R.string.editor_save))
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoSection(
    imageUrl: String?,
    onTakePhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (!imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = stringResource(R.string.editor_photo_cd),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.BakeryDining,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.editor_photo_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        FilledTonalButton(onClick = onTakePhoto) {
            Icon(
                imageVector = Icons.Outlined.PhotoCamera,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(
                    if (imageUrl.isNullOrBlank()) R.string.editor_photo_take else R.string.editor_photo_change,
                ),
            )
        }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun FieldSupportingText(
    error: String?,
    length: Int,
    max: Int,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = error.orEmpty(),
            modifier = Modifier.weight(1f),
        )
        Text(text = stringResource(R.string.editor_char_counter, length, max))
    }
}

@Composable
private fun productErrorText(field: ProductField, error: FieldError): String = when (field) {
    ProductField.TITLE -> when (error) {
        FieldError.DUPLICATE -> stringResource(R.string.editor_error_title_duplicate)
        FieldError.TOO_LONG -> stringResource(R.string.editor_error_too_long, StaffRules.PRODUCT_TITLE_MAX)
        else -> stringResource(R.string.editor_error_title_required)
    }

    ProductField.DESCRIPTION -> stringResource(R.string.editor_error_too_long, StaffRules.PRODUCT_DESCRIPTION_MAX)

    ProductField.PRICE -> when (error) {
        FieldError.REQUIRED -> stringResource(R.string.editor_error_price_required)
        FieldError.NOT_POSITIVE -> stringResource(R.string.editor_error_price_positive)
        FieldError.TOO_LARGE -> stringResource(R.string.editor_error_price_too_large)
        else -> stringResource(R.string.editor_error_price_invalid)
    }

    ProductField.STOCK -> when (error) {
        FieldError.REQUIRED -> stringResource(R.string.editor_error_stock_required)
        FieldError.NEGATIVE -> stringResource(R.string.editor_error_stock_negative)
        FieldError.TOO_LARGE -> stringResource(R.string.editor_error_stock_too_large, StaffRules.PRODUCT_STOCK_MAX)
        else -> stringResource(R.string.editor_error_stock_invalid)
    }

    ProductField.CATEGORY -> stringResource(R.string.editor_error_category_required)
}

// ---------------------------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------------------------

private fun previewState() = ProductEditorUiState(
    isLoading = false,
    isNew = true,
    title = "Dona de cajeta",
    priceText = "",
    stockText = "12",
    categoryId = "1",
    categories = listOf(Category("1", "Glaseadas"), Category("2", "Rellenas"), Category("3", "Bebidas")),
    seasons = listOf(Season("1", "Navidad", 0, 0), Season("2", "Día de Muertos", 0, 0)),
    seasonIds = setOf("1"),
    errors = mapOf(ProductField.PRICE to FieldError.REQUIRED),
)

@Preview(name = "Light", showBackground = true, heightDp = 1100)
@Composable
private fun ProductEditorLightPreview() {
    DonasDonDonnetTheme(darkTheme = false) {
        ProductEditorScreen(
            uiState = previewState(),
            onBack = {}, onTitleChange = {}, onDescriptionChange = {}, onPriceChange = {}, onStockChange = {},
            onCategorySelected = {}, onSeasonToggled = {}, onActiveChange = {}, onRewardEligibleChange = {},
            onTakePhoto = {}, onSave = {},
        )
    }
}

@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true, heightDp = 1100)
@Composable
private fun ProductEditorDarkPreview() {
    DonasDonDonnetTheme(darkTheme = true) {
        ProductEditorScreen(
            uiState = previewState(),
            onBack = {}, onTitleChange = {}, onDescriptionChange = {}, onPriceChange = {}, onStockChange = {},
            onCategorySelected = {}, onSeasonToggled = {}, onActiveChange = {}, onRewardEligibleChange = {},
            onTakePhoto = {}, onSave = {},
        )
    }
}

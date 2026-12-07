package com.example.donasdondonnet.ui.screens.staff.inventory

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.donasdondonnet.R
import com.example.donasdondonnet.domain.model.Category
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.model.isLowStock
import com.example.donasdondonnet.ui.screens.staff.ProductThumbnail
import com.example.donasdondonnet.ui.screens.staff.StaffEmptyState
import com.example.donasdondonnet.ui.screens.staff.StaffScreenHeader
import com.example.donasdondonnet.ui.screens.staff.StaffTag
import com.example.donasdondonnet.ui.screens.staff.formatPrice
import com.example.donasdondonnet.ui.screens.staff.resolve
import com.example.donasdondonnet.ui.theme.DonasDonDonnetTheme
import org.koin.androidx.compose.koinViewModel

@Composable
fun InventoryRoute(
    onAddProduct: () -> Unit,
    onEditProduct: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InventoryViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is InventoryEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message.resolve(context))
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        InventoryScreen(
            uiState = uiState,
            onQueryChange = viewModel::onQueryChange,
            onFilterSelected = viewModel::onFilterSelected,
            onCategorySelected = viewModel::onCategorySelected,
            onStockChange = viewModel::onStockChange,
            onVisibilityChange = viewModel::onVisibilityChange,
            onAddProduct = onAddProduct,
            onEditProduct = { onEditProduct(it.id) },
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = 88.dp),
        )
    }
}

@Composable
fun InventoryScreen(
    uiState: InventoryUiState,
    onQueryChange: (String) -> Unit,
    onFilterSelected: (InventoryFilter) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onStockChange: (Product, Int) -> Unit,
    onVisibilityChange: (Product, Boolean) -> Unit,
    onAddProduct: () -> Unit,
    onEditProduct: (Product) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    StaffScreenHeader(
                        title = stringResource(R.string.screen_staff_inventory_title),
                        subtitle = stringResource(R.string.inventory_subtitle, uiState.totalProducts),
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        InventoryFilter.entries.forEach { filter ->
                            InventoryMetric(
                                label = stringResource(filter.labelRes()),
                                value = uiState.countOf(filter),
                                selected = uiState.selectedFilter == filter,
                                onClick = { onFilterSelected(filter) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = uiState.query,
                        onValueChange = onQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(text = stringResource(R.string.inventory_search_hint)) },
                        leadingIcon = { Icon(imageVector = Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = uiState.selectedCategoryId == null,
                                onClick = { onCategorySelected(null) },
                                label = { Text(text = stringResource(R.string.inventory_category_all)) },
                            )
                        }
                        items(uiState.categories, key = { it.id }) { category ->
                            FilterChip(
                                selected = uiState.selectedCategoryId == category.id,
                                onClick = { onCategorySelected(category.id) },
                                label = { Text(text = category.name) },
                            )
                        }
                    }
                }

                when {
                    uiState.isLoading -> item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    uiState.products.isEmpty() -> item {
                        StaffEmptyState(text = stringResource(R.string.inventory_empty))
                    }

                    else -> items(uiState.products, key = { it.id }) { product ->
                        InventoryProductCard(
                            product = product,
                            categoryName = uiState.categoryName(product.categoryId),
                            isUpdating = product.id in uiState.updatingProductIds,
                            onStockChange = { delta -> onStockChange(product, delta) },
                            onVisibilityChange = { visible -> onVisibilityChange(product, visible) },
                            onClick = { onEditProduct(product) },
                        )
                    }
                }
            }

            ExtendedFloatingActionButton(
                onClick = onAddProduct,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(imageVector = Icons.Outlined.Add, contentDescription = null) },
                text = { Text(text = stringResource(R.string.inventory_add_product)) },
            )
        }
    }
}

@Composable
private fun InventoryMetric(
    label: String,
    value: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val content = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InventoryProductCard(
    product: Product,
    categoryName: String?,
    isUpdating: Boolean,
    onStockChange: (Int) -> Unit,
    onVisibilityChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProductThumbnail(
                    imageUrl = product.imageUrl,
                    contentDescription = product.title,
                    modifier = Modifier.alpha(if (product.isActive) 1f else 0.5f),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(formatPrice(product.price), categoryName).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!product.isActive || product.isLowStock) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!product.isActive) {
                                StaffTag(
                                    text = stringResource(R.string.inventory_badge_hidden),
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (product.isLowStock) {
                                StaffTag(
                                    text = stringResource(R.string.inventory_badge_low_stock),
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(
                    onClick = { onStockChange(-1) },
                    enabled = !isUpdating && product.stock > 0,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Remove,
                        contentDescription = stringResource(R.string.inventory_stock_decrease_cd, product.title),
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(
                    modifier = Modifier.widthIn(min = 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = product.stock.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (product.isLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.inventory_stock_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalIconButton(
                    onClick = { onStockChange(1) },
                    enabled = !isUpdating,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.inventory_stock_increase_cd, product.title),
                        modifier = Modifier.size(18.dp),
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = stringResource(R.string.inventory_visible_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = product.isActive,
                    onCheckedChange = onVisibilityChange,
                    enabled = !isUpdating,
                )
            }
        }
    }
}

private fun InventoryFilter.labelRes(): Int = when (this) {
    InventoryFilter.ALL -> R.string.inventory_metric_all
    InventoryFilter.LOW_STOCK -> R.string.inventory_metric_low_stock
    InventoryFilter.HIDDEN -> R.string.inventory_metric_hidden
}

// ---------------------------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------------------------

private fun previewState(): InventoryUiState {
    val products = listOf(
        Product("1", "1", "Glaseada clásica", "", 32.0, 24),
        Product("2", "2", "Rellena de fresa", "", 45.0, 3),
        Product("3", "3", "Latte de vainilla", "", 40.0, 12, isActive = false),
    )
    return InventoryUiState(
        isLoading = false,
        categories = listOf(Category("1", "Glaseadas"), Category("2", "Rellenas"), Category("3", "Bebidas")),
        products = products,
        totalProducts = products.size,
        counts = mapOf(InventoryFilter.ALL to 3, InventoryFilter.LOW_STOCK to 1, InventoryFilter.HIDDEN to 1),
    )
}

@Preview(name = "Light", showBackground = true)
@Composable
private fun InventoryScreenLightPreview() {
    DonasDonDonnetTheme(darkTheme = false) {
        InventoryScreen(
            uiState = previewState(),
            onQueryChange = {}, onFilterSelected = {}, onCategorySelected = {},
            onStockChange = { _, _ -> }, onVisibilityChange = { _, _ -> },
            onAddProduct = {}, onEditProduct = {},
        )
    }
}

@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun InventoryScreenDarkPreview() {
    DonasDonDonnetTheme(darkTheme = true) {
        InventoryScreen(
            uiState = previewState(),
            onQueryChange = {}, onFilterSelected = {}, onCategorySelected = {},
            onStockChange = { _, _ -> }, onVisibilityChange = { _, _ -> },
            onAddProduct = {}, onEditProduct = {},
        )
    }
}

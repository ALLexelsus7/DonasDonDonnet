package com.example.donasdondonnet.ui.screens.staff.profile

import android.content.res.Configuration
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.donasdondonnet.R
import com.example.donasdondonnet.core.media.OrderJinglePlayer
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.domain.model.ThemeMode
import com.example.donasdondonnet.domain.model.UserRole
import com.example.donasdondonnet.ui.components.ThemeModeSelector
import com.example.donasdondonnet.ui.screens.staff.ProductThumbnail
import com.example.donasdondonnet.ui.screens.staff.StaffCard
import com.example.donasdondonnet.ui.screens.staff.StaffEmptyState
import com.example.donasdondonnet.ui.screens.staff.StaffScreenHeader
import com.example.donasdondonnet.ui.screens.staff.StaffSectionTitle
import com.example.donasdondonnet.ui.screens.staff.StaffTag
import com.example.donasdondonnet.ui.screens.staff.formatShortDate
import com.example.donasdondonnet.ui.screens.staff.formatShortDateTime
import com.example.donasdondonnet.ui.screens.staff.resolve
import com.example.donasdondonnet.ui.theme.DonasDonDonnetTheme
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun StaffProfileRoute(
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StaffProfileViewModel = koinViewModel(),
    jinglePlayer: OrderJinglePlayer = koinInject(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is StaffProfileEvent.ClaimSucceeded -> {
                    jinglePlayer.playConfirmationJingle()
                    snackbarHostState.showSnackbar(event.message.resolve(context))
                }

                is StaffProfileEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message.resolve(context))
                StaffProfileEvent.SignedOut -> onSignedOut()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        StaffProfileScreen(
            uiState = uiState,
            onClaim = viewModel::onClaimClicked,
            onConfirmClaim = viewModel::onConfirmClaim,
            onDismissClaim = viewModel::onDismissClaim,
            onThemeModeSelected = viewModel::onThemeModeSelected,
            onSignOut = viewModel::onSignOut,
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
fun StaffProfileScreen(
    uiState: StaffProfileUiState,
    onClaim: (Product) -> Unit,
    onConfirmClaim: () -> Unit,
    onDismissClaim: () -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    uiState.productPendingClaim?.let { product ->
        AlertDialog(
            onDismissRequest = onDismissClaim,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.CardGiftcard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = { Text(text = stringResource(R.string.staff_claim_dialog_title, product.title)) },
            text = { Text(text = stringResource(R.string.staff_claim_dialog_body)) },
            confirmButton = {
                TextButton(onClick = onConfirmClaim) {
                    Text(text = stringResource(R.string.staff_claim_action))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissClaim) {
                    Text(text = stringResource(R.string.camera_cancel))
                }
            },
        )
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { StaffScreenHeader(title = stringResource(R.string.screen_staff_profile_title)) }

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

            item { EmployeeCard(uiState = uiState) }

            if (uiState.isProfileMissing) {
                item { StaffEmptyState(text = stringResource(R.string.staff_profile_missing)) }
            } else {
                item { BenefitCard(uiState = uiState) }

                item {
                    StaffSectionTitle(text = stringResource(R.string.staff_claim_section_title))
                    Spacer(modifier = Modifier.height(8.dp))
                    if (uiState.claimableProducts.isEmpty()) {
                        StaffEmptyState(text = stringResource(R.string.staff_claim_empty))
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(uiState.claimableProducts, key = { it.id }) { product ->
                                ClaimProductCard(
                                    product = product,
                                    enabled = uiState.canClaim,
                                    onClaim = { onClaim(product) },
                                )
                            }
                        }
                    }
                }

                item {
                    StaffCard {
                        Text(
                            text = stringResource(R.string.staff_claims_history_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (uiState.claimsThisMonth.isEmpty()) {
                            Text(
                                text = stringResource(R.string.staff_claims_history_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            uiState.claimsThisMonth.forEachIndexed { index, claim ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = claim.productTitle
                                            ?: stringResource(R.string.staff_unknown_product, claim.productId),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = formatShortDateTime(claim.claimedAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                StaffCard {
                    Text(
                        text = stringResource(R.string.profile_theme_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.profile_theme_section_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ThemeModeSelector(
                        selectedMode = uiState.themeMode,
                        onModeSelected = onThemeModeSelected,
                    )
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    enabled = !uiState.isSigningOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.profile_sign_out_action))
                }
            }
        }
    }
}

@Composable
private fun EmployeeCard(
    uiState: StaffProfileUiState,
    modifier: Modifier = Modifier,
) {
    StaffCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Badge,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                if (uiState.name.isNotBlank()) {
                    Text(
                        text = uiState.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (uiState.email.isNotBlank()) {
                    Text(
                        text = uiState.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StaffTag(
                        text = stringResource(
                            if (uiState.role == UserRole.ADMIN) R.string.staff_role_admin else R.string.staff_role_staff,
                        ),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    uiState.employeeCode?.let { code ->
                        StaffTag(
                            text = stringResource(R.string.staff_profile_code, code),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
                uiState.hireDate?.let { hireDate ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.staff_profile_since, formatShortDate(hireDate)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun BenefitCard(
    uiState: StaffProfileUiState,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CardGiftcard,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.staff_benefit_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(
                    R.string.staff_benefit_remaining,
                    uiState.remainingThisMonth,
                    uiState.monthlyLimit,
                ),
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = {
                    if (uiState.monthlyLimit == 0) 0f else uiState.usedThisMonth / uiState.monthlyLimit.toFloat()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surface,
                drawStopIndicator = {},
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(
                    when {
                        uiState.remainingThisMonth == 0 -> R.string.staff_benefit_exhausted
                        uiState.hasClaimedToday -> R.string.staff_benefit_claimed_today
                        else -> R.string.staff_benefit_hint
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun ClaimProductCard(
    product: Product,
    enabled: Boolean,
    onClaim: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.width(150.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ProductThumbnail(
                imageUrl = product.imageUrl,
                contentDescription = product.title,
                size = 72.dp,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = product.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.staff_claim_stock, product.stock),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FilledTonalButton(
                onClick = onClaim,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.staff_claim_action))
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------------------------

private fun previewState() = StaffProfileUiState(
    isLoading = false,
    name = "Luis Hernández",
    email = "luis@donas.mx",
    employeeCode = "EMP-001",
    hireDate = 1_704_067_200_000,
    monthlyLimit = 15,
    claimsThisMonth = listOf(
        StaffClaimUi("1", "Glaseada clásica", "1", System.currentTimeMillis() - 86_400_000),
        StaffClaimUi("2", "Latte de vainilla", "5", System.currentTimeMillis() - 3 * 86_400_000),
    ),
    claimableProducts = listOf(
        Product("1", "1", "Glaseada clásica", "", 32.0, 24),
        Product("2", "2", "Rellena de fresa", "", 45.0, 8),
    ),
)

@Preview(name = "Light", showBackground = true, heightDp = 1100)
@Composable
private fun StaffProfileLightPreview() {
    DonasDonDonnetTheme(darkTheme = false) {
        StaffProfileScreen(
            uiState = previewState(),
            onClaim = {}, onConfirmClaim = {}, onDismissClaim = {}, onThemeModeSelected = {}, onSignOut = {},
        )
    }
}

@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true, heightDp = 1100)
@Composable
private fun StaffProfileDarkPreview() {
    DonasDonDonnetTheme(darkTheme = true) {
        StaffProfileScreen(
            uiState = previewState(),
            onClaim = {}, onConfirmClaim = {}, onDismissClaim = {}, onThemeModeSelected = {}, onSignOut = {},
        )
    }
}

package com.example.donasdondonnet.ui.screens.customer.loyalty

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BakeryDining
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.donasdondonnet.R
import com.example.donasdondonnet.domain.model.Coupon
import com.example.donasdondonnet.domain.model.Product
import com.example.donasdondonnet.ui.theme.DonasDonDonnetTheme
import org.koin.androidx.compose.koinViewModel
import java.text.NumberFormat
import java.util.Locale

@Composable
fun LoyaltyRoute(
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LoyaltyViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val message = when (event) {
                is LoyaltyEvent.RewardRedeemed ->
                    context.getString(R.string.loyalty_redeem_success, event.productTitle)

                is LoyaltyEvent.ErrorMessage -> event.message
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LoyaltyScreen(
            uiState = uiState,
            onOpenProfile = onOpenProfile,
            onRedeemReward = viewModel::onRedeemReward,
            onSimulateShake = viewModel::onSimulateShake,
            onDismissShakeDialog = viewModel::onDismissShakeDialog,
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
fun LoyaltyScreen(
    uiState: LoyaltyUiState,
    onOpenProfile: () -> Unit,
    onRedeemReward: (RewardProductUi) -> Unit,
    onSimulateShake: () -> Unit,
    onDismissShakeDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-MX")) }
    val formattedPoints = numberFormat.format(uiState.points)
    val formattedRemaining = numberFormat.format(uiState.pointsRemainingForShake)

    if (uiState.recentShakeCoupon != null) {
        AlertDialog(
            onDismissRequest = onDismissShakeDialog,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
            },
            title = {
                Text(text = stringResource(R.string.loyalty_dialog_shake_title))
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.loyalty_dialog_shake_body,
                        uiState.recentShakeCoupon.discountPercentage,
                        uiState.recentShakeCoupon.qrCode,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = onDismissShakeDialog) {
                    Text(text = stringResource(R.string.action_close))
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
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                LoyaltyHeader(onOpenProfile = onOpenProfile)
            }

            item {
                BalanceHeroCard(
                    formattedPoints = formattedPoints,
                    formattedRemaining = formattedRemaining,
                    progress = uiState.progressToShake,
                    isShakeUnlocked = uiState.isShakeUnlocked,
                )
            }

            item {
                LoyaltyKpiRow(
                    couponsCount = uiState.activeCoupons.size,
                    multiplierLabel = uiState.multiplierLabel,
                    tier = uiState.tier,
                )
            }

            item {
                ShakeSurpriseCard(
                    isUnlocked = uiState.isShakeUnlocked,
                    isProcessing = uiState.isProcessing,
                    onSimulateShake = onSimulateShake,
                )
            }

            item {
                Column {
                    Text(
                        text = stringResource(R.string.loyalty_section_eyebrow),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.loyalty_section_rewards_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            items(
                items = uiState.rewardProducts,
                key = { it.product.id },
            ) { reward ->
                RewardProductCard(
                    reward = reward,
                    formattedCost = numberFormat.format(reward.pointsCost),
                    canAfford = uiState.points >= reward.pointsCost && !uiState.isProcessing,
                    onRedeem = { onRedeemReward(reward) },
                )
            }

            item {
                Text(
                    text = stringResource(R.string.loyalty_section_coupons_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            if (uiState.activeCoupons.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.loyalty_empty_coupons),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(
                    items = uiState.activeCoupons,
                    key = { it.id },
                ) { coupon ->
                    ActiveCouponCard(coupon = coupon)
                }
            }

            item {
                EarnPointsFooterCard()
            }
        }
    }
}

@Composable
private fun LoyaltyHeader(
    onOpenProfile: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = stringResource(R.string.brand_logo_cd),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .border(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                ),
        )

        Text(
            text = stringResource(R.string.screen_customer_loyalty_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )

        IconButton(onClick = onOpenProfile) {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = stringResource(R.string.loyalty_profile_cd),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

@Composable
private fun BalanceHeroCard(
    formattedPoints: String,
    formattedRemaining: String,
    progress: Float,
    isShakeUnlocked: Boolean,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.loyalty_balance_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.loyalty_points_format, formattedPoints),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.ExtraBold,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (isShakeUnlocked) {
                    stringResource(R.string.loyalty_shake_unlocked)
                } else {
                    stringResource(R.string.loyalty_points_remaining, formattedRemaining)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.loyalty_points_format, formattedPoints),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = stringResource(R.string.loyalty_goal_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun LoyaltyKpiRow(
    couponsCount: Int,
    multiplierLabel: String,
    tier: LoyaltyTier,
) {
    val tierLabel = when (tier) {
        LoyaltyTier.BRONZE -> stringResource(R.string.loyalty_tier_bronze)
        LoyaltyTier.SILVER -> stringResource(R.string.loyalty_tier_silver)
        LoyaltyTier.GOLD -> stringResource(R.string.loyalty_tier_gold)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        KpiCard(
            value = couponsCount.toString(),
            label = stringResource(R.string.loyalty_kpi_coupons),
            modifier = Modifier.weight(1f),
        )
        KpiCard(
            value = multiplierLabel,
            label = stringResource(R.string.loyalty_kpi_multiplier),
            modifier = Modifier.weight(1f),
        )
        KpiCard(
            value = tierLabel,
            label = stringResource(R.string.loyalty_kpi_tier),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun KpiCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ShakeSurpriseCard(
    isUnlocked: Boolean,
    isProcessing: Boolean,
    onSimulateShake: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isUnlocked) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isUnlocked) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Vibration,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.loyalty_shake_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isUnlocked) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isUnlocked) {
                            stringResource(R.string.loyalty_shake_card_ready)
                        } else {
                            stringResource(R.string.loyalty_shake_card_locked)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isUnlocked) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            if (isUnlocked) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onSimulateShake,
                    enabled = !isProcessing,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(text = stringResource(R.string.loyalty_shake_test_action))
                }
            }
        }
    }
}

@Composable
private fun RewardProductCard(
    reward: RewardProductUi,
    formattedCost: String,
    canAfford: Boolean,
    onRedeem: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.BakeryDining,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(28.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reward.product.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.loyalty_points_format, formattedCost),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onRedeem,
                enabled = canAfford,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(
                    text = stringResource(R.string.loyalty_redeem_button),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun ActiveCouponCard(
    coupon: Coupon,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.ConfirmationNumber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.loyalty_coupon_discount, coupon.discountPercentage),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.loyalty_coupon_code, coupon.qrCode),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EarnPointsFooterCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.CardGiftcard,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.loyalty_footer_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.loyalty_footer_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private val previewLoyaltyUiState = LoyaltyUiState(
    points = 4_200,
    activeCoupons = listOf(
        Coupon(
            id = "c1",
            customerId = "u1",
            qrCode = "DONCLUB-ORO-20",
            discountPercentage = 20,
            issuedAt = 0L,
            expirationDate = 100L,
        ),
    ),
    rewardProducts = listOf(
        RewardProductUi(
            product = Product(
                id = "p1",
                categoryId = "c1",
                title = "Caramelo Don Don",
                description = "Caramelo y sal de mar",
                price = 52.0,
                stock = 10,
                isRewardEligible = true,
            ),
            pointsCost = 1_600,
        ),
        RewardProductUi(
            product = Product(
                id = "p2",
                categoryId = "c1",
                title = "Fresa Feliz",
                description = "Glaseado de fresa natural",
                price = 48.0,
                stock = 8,
                isRewardEligible = true,
            ),
            pointsCost = 1_500,
        ),
    ),
)

@Preview(name = "Don Club - Light")
@Composable
private fun LoyaltyScreenLightPreview() {
    DonasDonDonnetTheme(darkTheme = false) {
        LoyaltyScreen(
            uiState = previewLoyaltyUiState,
            onOpenProfile = {},
            onRedeemReward = {},
            onSimulateShake = {},
            onDismissShakeDialog = {},
        )
    }
}

@Preview(name = "Don Club - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun LoyaltyScreenDarkPreview() {
    DonasDonDonnetTheme(darkTheme = true) {
        LoyaltyScreen(
            uiState = previewLoyaltyUiState.copy(points = 5_200),
            onOpenProfile = {},
            onRedeemReward = {},
            onSimulateShake = {},
            onDismissShakeDialog = {},
        )
    }
}

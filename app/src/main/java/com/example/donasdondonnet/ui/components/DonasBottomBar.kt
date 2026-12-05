package com.example.donasdondonnet.ui.components

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.donasdondonnet.R
import com.example.donasdondonnet.ui.navigation.AppRoute
import com.example.donasdondonnet.ui.theme.DonasDonDonnetTheme

data class BottomNavDestination(
    val route: AppRoute,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
)

val customerBottomDestinations = listOf(
    BottomNavDestination(
        route = AppRoute.CustomerHome,
        labelRes = R.string.nav_customer_home,
        icon = Icons.Outlined.Home,
    ),
    BottomNavDestination(
        route = AppRoute.CustomerMenu,
        labelRes = R.string.nav_customer_menu,
        icon = Icons.Outlined.RestaurantMenu,
    ),
    BottomNavDestination(
        route = AppRoute.CustomerCart,
        labelRes = R.string.nav_customer_cart,
        icon = Icons.Outlined.ShoppingBag,
    ),
    BottomNavDestination(
        route = AppRoute.CustomerLoyalty,
        labelRes = R.string.nav_customer_loyalty,
        icon = Icons.Outlined.CardGiftcard,
    ),
)

val staffBottomDestinations = listOf(
    BottomNavDestination(
        route = AppRoute.StaffOrders,
        labelRes = R.string.nav_staff_orders,
        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
    ),
    BottomNavDestination(
        route = AppRoute.StaffInventory,
        labelRes = R.string.nav_staff_inventory,
        icon = Icons.Outlined.Inventory2,
    ),
    BottomNavDestination(
        route = AppRoute.StaffProfile,
        labelRes = R.string.nav_staff_profile,
        icon = Icons.Outlined.Person,
    ),
)

@Composable
fun DonasBottomBar(
    destinations: List<BottomNavDestination>,
    currentRoute: AppRoute?,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        destinations.forEach { destination ->
            val selected = currentRoute == destination.route
            val label = stringResource(destination.labelRes)
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(destination.route) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = label,
                    )
                },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

@Preview(name = "Customer BottomBar - Light")
@Composable
private fun CustomerBottomBarLightPreview() {
    DonasDonDonnetTheme(darkTheme = false) {
        DonasBottomBar(
            destinations = customerBottomDestinations,
            currentRoute = AppRoute.CustomerHome,
            onNavigate = {},
        )
    }
}

@Preview(name = "Customer BottomBar - Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CustomerBottomBarDarkPreview() {
    DonasDonDonnetTheme(darkTheme = true) {
        DonasBottomBar(
            destinations = customerBottomDestinations,
            currentRoute = AppRoute.CustomerHome,
            onNavigate = {},
        )
    }
}

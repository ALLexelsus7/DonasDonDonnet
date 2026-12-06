package com.example.donasdondonnet.ui.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.donasdondonnet.R
import com.example.donasdondonnet.ui.components.DonasBottomBar
import com.example.donasdondonnet.ui.components.FeaturePlaceholderScreen
import com.example.donasdondonnet.ui.components.customerBottomDestinations
import com.example.donasdondonnet.ui.components.staffBottomDestinations
import com.example.donasdondonnet.ui.screens.customer.loyalty.LoyaltyRoute
import com.example.donasdondonnet.ui.screens.customer.profile.CustomerProfileRoute
import com.example.donasdondonnet.ui.screens.customer.tracking.OrderTrackingRoute

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val currentCustomerTab = customerBottomDestinations.firstOrNull { destination ->
        currentDestination?.hasRoute(destination.route::class) == true
    }?.route

    val currentStaffTab = staffBottomDestinations.firstOrNull { destination ->
        currentDestination?.hasRoute(destination.route::class) == true
    }?.route

    fun navigateTopLevel(route: AppRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            when {
                currentCustomerTab != null -> DonasBottomBar(
                    destinations = customerBottomDestinations,
                    currentRoute = currentCustomerTab,
                    onNavigate = ::navigateTopLevel,
                )

                currentStaffTab != null -> DonasBottomBar(
                    destinations = staffBottomDestinations,
                    currentRoute = currentStaffTab,
                    onNavigate = ::navigateTopLevel,
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppRoute.Login,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Auth flow
            composable<AppRoute.Login> {
                FeaturePlaceholderScreen(
                    titleRes = R.string.screen_login_title,
                    targetPackageHint = "ui/screens/auth/",
                    headerContent = {
                        Image(
                            painter = painterResource(R.drawable.logo),
                            contentDescription = stringResource(R.string.brand_logo_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape,
                                ),
                        )
                    },
                    primaryActionLabelRes = R.string.action_enter_customer,
                    onPrimaryAction = {
                        navController.navigate(AppRoute.CustomerHome) {
                            popUpTo<AppRoute.Login> { inclusive = true }
                        }
                    },
                    secondaryActionLabelRes = R.string.action_enter_staff,
                    onSecondaryAction = {
                        navController.navigate(AppRoute.StaffOrders) {
                            popUpTo<AppRoute.Login> { inclusive = true }
                        }
                    },
                )
            }

            composable<AppRoute.Register> {
                FeaturePlaceholderScreen(
                    titleRes = R.string.screen_register_title,
                    targetPackageHint = "ui/screens/auth/",
                )
            }

            composable<AppRoute.ForgotPassword> {
                FeaturePlaceholderScreen(
                    titleRes = R.string.screen_forgot_password_title,
                    targetPackageHint = "ui/screens/auth/",
                )
            }

            // Customer flow
            composable<AppRoute.CustomerHome> {
                FeaturePlaceholderScreen(
                    titleRes = R.string.screen_customer_home_title,
                    targetPackageHint = "ui/screens/customer/home/",
                    primaryActionLabelRes = R.string.action_open_tracking,
                    onPrimaryAction = {
                        navController.navigate(AppRoute.OrderTracking(orderId = "DD-284"))
                    },
                    secondaryActionLabelRes = R.string.action_sign_out,
                    onSecondaryAction = {
                        navController.navigate(AppRoute.Login) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                )
            }

            composable<AppRoute.CustomerMenu> {
                FeaturePlaceholderScreen(
                    titleRes = R.string.screen_customer_menu_title,
                    targetPackageHint = "ui/screens/customer/menu/",
                )
            }

            composable<AppRoute.CustomerCart> {
                FeaturePlaceholderScreen(
                    titleRes = R.string.screen_customer_cart_title,
                    targetPackageHint = "ui/screens/customer/cart/",
                )
            }

            composable<AppRoute.CustomerLoyalty> {
                LoyaltyRoute(
                    onOpenProfile = {
                        navController.navigate(AppRoute.CustomerProfile)
                    },
                )
            }

            composable<AppRoute.OrderTracking> { entry ->
                val route = entry.toRoute<AppRoute.OrderTracking>()
                OrderTrackingRoute(
                    orderId = route.orderId,
                    onBack = { navController.popBackStack() },
                )
            }

            composable<AppRoute.CustomerProfile> {
                CustomerProfileRoute(
                    onBack = { navController.popBackStack() },
                    onTrackOrder = { orderId ->
                        navController.navigate(AppRoute.OrderTracking(orderId = orderId))
                    },
                    onSignOut = {
                        navController.navigate(AppRoute.Login) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                )
            }

            // Staff / Admin flow
            composable<AppRoute.StaffOrders> {
                FeaturePlaceholderScreen(
                    titleRes = R.string.screen_staff_orders_title,
                    targetPackageHint = "ui/screens/staff/orders/",
                    primaryActionLabelRes = R.string.action_open_promotions,
                    onPrimaryAction = {
                        navController.navigate(AppRoute.StaffPromotions)
                    },
                    secondaryActionLabelRes = R.string.action_sign_out,
                    onSecondaryAction = {
                        navController.navigate(AppRoute.Login) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                )
            }

            composable<AppRoute.StaffInventory> {
                FeaturePlaceholderScreen(
                    titleRes = R.string.screen_staff_inventory_title,
                    targetPackageHint = "ui/screens/staff/inventory/",
                )
            }

            composable<AppRoute.StaffPromotions> {
                FeaturePlaceholderScreen(
                    titleRes = R.string.screen_staff_promotions_title,
                    targetPackageHint = "ui/screens/staff/promotions/",
                )
            }

            composable<AppRoute.StaffProfile> {
                FeaturePlaceholderScreen(
                    titleRes = R.string.screen_staff_profile_title,
                    targetPackageHint = "ui/screens/staff/profile/",
                    secondaryActionLabelRes = R.string.action_sign_out,
                    onSecondaryAction = {
                        navController.navigate(AppRoute.Login) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                )
            }
        }
    }
}

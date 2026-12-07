package com.example.donasdondonnet.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.donasdondonnet.domain.model.UserRole
import com.example.donasdondonnet.ui.components.DonasBottomBar
import com.example.donasdondonnet.ui.components.customerBottomDestinations
import com.example.donasdondonnet.ui.components.staffBottomDestinations
import com.example.donasdondonnet.ui.screens.auth.ForgotPasswordRoute
import com.example.donasdondonnet.ui.screens.auth.LoginRoute
import com.example.donasdondonnet.ui.screens.auth.RegisterRoute
import com.example.donasdondonnet.ui.screens.customer.cart.CartRoute
import com.example.donasdondonnet.ui.screens.customer.home.HomeRoute
import com.example.donasdondonnet.ui.screens.customer.loyalty.LoyaltyRoute
import com.example.donasdondonnet.ui.screens.customer.menu.MenuRoute
import com.example.donasdondonnet.ui.screens.customer.profile.CustomerProfileRoute
import com.example.donasdondonnet.ui.screens.customer.tracking.OrderTrackingRoute
import com.example.donasdondonnet.ui.screens.staff.inventory.InventoryRoute
import com.example.donasdondonnet.ui.screens.staff.inventory.ProductEditorRoute
import com.example.donasdondonnet.ui.screens.staff.orders.StaffOrdersRoute
import com.example.donasdondonnet.ui.screens.staff.profile.StaffProfileRoute
import com.example.donasdondonnet.ui.screens.staff.promotions.PromotionsRoute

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
                LoginRoute(
                    onNavigateToHome = { role ->
                        val destination = if (role == UserRole.CUSTOMER) {
                            AppRoute.CustomerHome
                        } else {
                            AppRoute.StaffOrders
                        }
                        navController.navigate(destination) {
                            popUpTo<AppRoute.Login> { inclusive = true }
                        }
                    },
                    onNavigateToRegister = {
                        navController.navigate(AppRoute.Register)
                    },
                    onNavigateToForgotPassword = {
                        navController.navigate(AppRoute.ForgotPassword)
                    },
                )
            }

            composable<AppRoute.Register> {
                RegisterRoute(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onRegisterSuccess = {
                        navController.navigate(AppRoute.CustomerHome) {
                            popUpTo<AppRoute.Login> { inclusive = true }
                        }
                    },
                )
            }

            composable<AppRoute.ForgotPassword> {
                ForgotPasswordRoute(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                )
            }

            // Customer flow
            composable<AppRoute.CustomerHome> {
                HomeRoute(
                    onNavigateToMenu = {
                        navController.navigate(AppRoute.CustomerMenu)
                    },
                    onNavigateToCart = {
                        navController.navigate(AppRoute.CustomerCart)
                    },
                )
            }

            composable<AppRoute.CustomerMenu> {
                MenuRoute(
                    onNavigateToCart = {
                        navController.navigate(AppRoute.CustomerCart)
                    },
                )
            }

            composable<AppRoute.CustomerCart> {
                CartRoute(
                    onNavigateToMenu = {
                        navController.navigate(AppRoute.CustomerMenu)
                    },
                    onNavigateToOrderTracking = { orderId ->
                        navController.navigate(AppRoute.OrderTracking(orderId = orderId)) {
                            popUpTo<AppRoute.CustomerHome> { saveState = true }
                        }
                    },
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

            // Staff / Admin flow (Bloque 4)
            composable<AppRoute.StaffOrders> {
                StaffOrdersRoute(
                    onOpenPromotions = {
                        navController.navigate(AppRoute.StaffPromotions)
                    },
                )
            }

            composable<AppRoute.StaffInventory> {
                InventoryRoute(
                    onAddProduct = {
                        navController.navigate(AppRoute.StaffProductEditor())
                    },
                    onEditProduct = { productId ->
                        navController.navigate(AppRoute.StaffProductEditor(productId = productId))
                    },
                )
            }

            composable<AppRoute.StaffProductEditor> { entry ->
                val route = entry.toRoute<AppRoute.StaffProductEditor>()
                ProductEditorRoute(
                    productId = route.productId,
                    onBack = { navController.popBackStack() },
                )
            }

            composable<AppRoute.StaffPromotions> {
                PromotionsRoute(
                    onBack = { navController.popBackStack() },
                )
            }

            composable<AppRoute.StaffProfile> {
                StaffProfileRoute(
                    onSignedOut = {
                        navController.navigate(AppRoute.Login) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                )
            }
        }
    }
}

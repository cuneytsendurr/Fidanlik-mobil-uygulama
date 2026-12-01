package com.fidanlik.app.navigation

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.fidanlik.app.ui.auth.LoginScreen
import com.fidanlik.app.ui.auth.RegisterScreen
import com.fidanlik.app.ui.home.AdminHomeScreen
import com.fidanlik.app.ui.home.UserHomeScreen
import com.fidanlik.app.viewmodel.AuthViewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.fidanlik.app.ui.admin.AdminProductsScreen
import com.fidanlik.app.ui.admin.ProductFormScreen
import com.fidanlik.app.ui.home.ProductDetailScreen
import com.fidanlik.app.ui.cart.CartScreen
import com.fidanlik.app.ui.orders.AdminOrdersScreen
import com.fidanlik.app.ui.orders.MyOrdersScreen
import com.fidanlik.app.ui.profile.ProfileScreen
import com.fidanlik.app.ui.admin.AdminUsersScreen
import com.fidanlik.app.ui.api.CurrencyScreen
import com.fidanlik.app.ui.api.WeatherScreen
import com.fidanlik.app.ui.admin.AdminStatsScreen
import com.fidanlik.app.ui.home.UserDashboardScreen

// Ekran adreslerini tek yerde tutarız, yazım hatası olmasın
object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val USER_HOME = "user_home"
    const val ADMIN_HOME = "admin_home"
    const val ADMIN_PRODUCTS = "admin_products"

    const val PRODUCT_FORM = "product_form"
    // Routes içine ekle:
    const val PRODUCT_DETAIL = "product_detail"
    const val CART = "cart"
    const val MY_ORDERS = "my_orders"
    const val ADMIN_ORDERS = "admin_orders"
    const val PROFILE = "profile"
    const val ADMIN_USERS = "admin_users"
    const val WEATHER = "weather"
    const val CURRENCY = "currency"
    const val ADMIN_STATS = "admin_stats"
    const val STORE = "store"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel()
    val context = LocalContext.current
    val state = authViewModel.uiState

    NavHost(navController = navController, startDestination = Routes.LOGIN) {

        composable(Routes.LOGIN) {
            LoginScreen(
                isLoading = state.isLoading,
                errorMessage = state.error,
                onLoginClick = { email, password ->
                    authViewModel.login(email, password) { role ->
                        // Rol Firestore'dan geldi: admin ise yönetim paneline, değilse mağazaya
                        val target = if (role == "admin") Routes.ADMIN_HOME else Routes.USER_HOME
                        navController.navigate(target) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    }
                },
                onRegisterClick = {
                    authViewModel.clearError()
                    navController.navigate(Routes.REGISTER)
                },
                onForgotPasswordClick = { email ->
                    authViewModel.sendPasswordReset(email) {
                        Toast.makeText(
                            context,
                            "Şifre sıfırlama bağlantısı $email adresine gönderildi.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                isLoading = state.isLoading,
                serverError = state.error,
                onRegisterClick = { name, email, password ->
                    authViewModel.register(name, email, password) {
                        Toast.makeText(context, "Kayıt başarılı, giriş yapabilirsin.", Toast.LENGTH_LONG).show()
                        navController.popBackStack()
                    }
                },
                onBackToLoginClick = {
                    authViewModel.clearError()
                    navController.popBackStack()
                }
            )
        }

        // NavHost içindeki USER_HOME bloğunu güncelle ve PRODUCT_DETAIL ekle:
        composable(Routes.STORE) {
            UserHomeScreen(
                onBackClick = { navController.popBackStack() },
                onProfileClick = { navController.navigate(Routes.PROFILE) },
                onOrdersClick = { navController.navigate(Routes.MY_ORDERS) },
                onCartClick = { navController.navigate(Routes.CART) },
                onProductClick = { productId ->
                    navController.navigate("${Routes.PRODUCT_DETAIL}/$productId")
                },
                onLogoutClick = {
                    authViewModel.logout()
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.USER_HOME) { inclusive = true }
                    }
                }

            )
        }
        composable(Routes.USER_HOME) {
            UserDashboardScreen(
                onStoreClick = { navController.navigate(Routes.STORE) },
                onCartClick = { navController.navigate(Routes.CART) },
                onOrdersClick = { navController.navigate(Routes.MY_ORDERS) },
                onWeatherClick = { navController.navigate(Routes.WEATHER) },
                onCurrencyClick = { navController.navigate(Routes.CURRENCY) },
                onProfileClick = { navController.navigate(Routes.PROFILE) },
                onLogoutClick = {
                    authViewModel.logout()
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.USER_HOME) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = "${Routes.PRODUCT_DETAIL}/{productId}",
            arguments = listOf(navArgument("productId") { type = NavType.StringType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("productId") ?: ""
            ProductDetailScreen(
                productId = id,
                onBackClick = { navController.popBackStack() },
                onCartClick = { navController.navigate(Routes.CART) }
            )
        }

        composable(Routes.ADMIN_HOME) {
            AdminHomeScreen(
                onStatsClick = { navController.navigate(Routes.ADMIN_STATS) },
                onUsersClick = { navController.navigate(Routes.ADMIN_USERS) },
                onProfileClick = { navController.navigate(Routes.PROFILE) },
                onOrdersClick = { navController.navigate(Routes.ADMIN_ORDERS) },
                onProductsClick = { navController.navigate(Routes.ADMIN_PRODUCTS) },
                onLogoutClick = {
                    authViewModel.logout()
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.ADMIN_HOME) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.ADMIN_PRODUCTS) {
            AdminProductsScreen(
                onAddClick = { navController.navigate(Routes.PRODUCT_FORM) },
                onEditClick = { id -> navController.navigate("${Routes.PRODUCT_FORM}?productId=$id") },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = "${Routes.PRODUCT_FORM}?productId={productId}",
            arguments = listOf(
                navArgument("productId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            ProductFormScreen(
                productId = backStackEntry.arguments?.getString("productId"),
                onDone = { navController.popBackStack() }
            )
        }
        composable(Routes.CART) {
            CartScreen(
                onBackClick = { navController.popBackStack() },
                onOrderPlaced = {
                    Toast.makeText(context, "Siparişin alındı, onay bekleniyor.", Toast.LENGTH_LONG).show()
                    navController.navigate(Routes.MY_ORDERS) {
                        popUpTo(Routes.CART) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.MY_ORDERS) {
            MyOrdersScreen(onBackClick = { navController.popBackStack() })
        }

        composable(Routes.ADMIN_ORDERS) {
            AdminOrdersScreen(onBackClick = { navController.popBackStack() })
        }
        composable(Routes.PROFILE) {
            ProfileScreen(
                onBackClick = { navController.popBackStack() },
                onDeactivated = {
                    // Hesap pasifleşti: tüm ekran geçmişini temizleyip girişe dön
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.ADMIN_USERS) {
            AdminUsersScreen(onBackClick = { navController.popBackStack() })
        }
        composable(Routes.WEATHER) {
            WeatherScreen(onBackClick = { navController.popBackStack() })
        }

        composable(Routes.CURRENCY) {
            CurrencyScreen(onBackClick = { navController.popBackStack() })
        }
        composable(Routes.ADMIN_STATS) {
            AdminStatsScreen(onBackClick = { navController.popBackStack() })
        }
    }
}
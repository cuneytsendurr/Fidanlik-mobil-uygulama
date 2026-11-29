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

// Ekran adreslerini tek yerde tutarız, yazım hatası olmasın
object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val USER_HOME = "user_home"
    const val ADMIN_HOME = "admin_home"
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
                onForgotPasswordClick = { /* sonraki adımda */ }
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

        composable(Routes.USER_HOME) {
            UserHomeScreen(onLogoutClick = {
                authViewModel.logout()
                navController.navigate(Routes.LOGIN) {
                    popUpTo(Routes.USER_HOME) { inclusive = true }
                }
            })
        }

        composable(Routes.ADMIN_HOME) {
            AdminHomeScreen(onLogoutClick = {
                authViewModel.logout()
                navController.navigate(Routes.LOGIN) {
                    popUpTo(Routes.ADMIN_HOME) { inclusive = true }
                }
            })
        }
    }
}
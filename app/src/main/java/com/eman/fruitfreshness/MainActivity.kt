package com.eman.fruitfreshness

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eman.fruitfreshness.data.AppContainer
import com.eman.fruitfreshness.logic.auth.AuthViewModel
import com.eman.fruitfreshness.ui.auth.AuthLoadingScreen
import com.eman.fruitfreshness.ui.auth.AuthScreen
import com.eman.fruitfreshness.ui.auth.DisabledAccountScreen
import com.eman.fruitfreshness.ui.auth.EmailVerificationScreen
import com.eman.fruitfreshness.ui.navigation.AppNavigation
import com.eman.fruitfreshness.ui.theme.FruitFreshnessTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as FruitFreshnessApp).container
        val repository = container.authRepository
        setContent {
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.Factory(repository)
            )
            FruitFreshnessTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    AppRoot(viewModel = authViewModel, container = container)
                }
            }
        }
    }
}

/** Switches between the loading screen, login/register, and the signed-in app. */
@Composable
private fun AppRoot(viewModel: AuthViewModel, container: AppContainer) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when {
        state.loading -> AuthLoadingScreen()
        state.user == null -> AuthScreen(state = state, viewModel = viewModel)
        !state.user!!.isActive -> DisabledAccountScreen(onSignOut = viewModel::signOut)
        !state.emailVerified -> EmailVerificationScreen(
            user = state.user!!,
            state = state,
            viewModel = viewModel
        )
        else -> AppNavigation(
            user = state.user!!,
            onSignOut = viewModel::signOut,
            predictor = container.predictor,
            historyRepository = container.historyRepository,
            adminRepository = container.adminRepository,
            catalogRepository = container.catalogRepository,
            modelStore = container.modelStore,
            settingsStore = container.settingsStore
        )
    }
}

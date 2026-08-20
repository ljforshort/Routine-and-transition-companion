package com.rtc.companion.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rtc.companion.domain.usecase.Role
import com.rtc.companion.ui.caregiver.CaregiverScreen
import com.rtc.companion.ui.home.HomeScreen
import com.rtc.companion.ui.role.PinPromptDialog
import com.rtc.companion.ui.role.RoleViewModel
import com.rtc.companion.ui.scripts.SocialScriptLibraryScreen
import com.rtc.companion.ui.setup.SetupWizardScreen

private object Routes {
    const val HOME = "home"
    const val SCRIPTS = "scripts"
    const val CAREGIVER = "caregiver"
}

/**
 * Application root. Gates first-run setup, then hosts User_Mode (Home + scripts) and
 * PIN-protected Caregiver_Mode. [startAtHome] is used by the HOME launcher entry.
 */
@Composable
fun RtcAppRoot(
    startAtHome: Boolean = false,
    appViewModel: AppViewModel = hiltViewModel(),
    roleViewModel: RoleViewModel = hiltViewModel(),
) {
    val gate by appViewModel.gate.collectAsStateWithLifecycle()

    when (gate) {
        SetupGate.LOADING -> Loading()
        SetupGate.NEEDS_SETUP -> SetupWizardScreen(onSetupComplete = appViewModel::onSetupComplete)
        SetupGate.READY -> MainNavigation(roleViewModel)
    }
}

@Composable
private fun Loading() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun MainNavigation(roleViewModel: RoleViewModel) {
    val navController = rememberNavController()
    val roleState by roleViewModel.state.collectAsStateWithLifecycle()

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenScripts = { navController.navigate(Routes.SCRIPTS) },
                onEnterCaregiver = { roleViewModel.requestCaregiverMode() },
            )
        }
        composable(Routes.SCRIPTS) {
            SocialScriptLibraryScreen(canEdit = roleState.role == Role.CAREGIVER)
        }
        composable(Routes.CAREGIVER) {
            CaregiverScreen(
                onExit = {
                    roleViewModel.exitCaregiverMode()
                    navController.popBackStack(Routes.HOME, inclusive = false)
                },
            )
        }
    }

    // PIN prompt; on success navigate into Caregiver_Mode.
    if (roleState.pinPromptVisible) {
        PinPromptDialog(
            error = roleState.pinError,
            onSubmit = { roleViewModel.submitPin(it) },
            onDismiss = { roleViewModel.cancelPinPrompt() },
        )
    }

    // React to a successful unlock.
    if (roleState.role == Role.CAREGIVER) {
        LaunchedNavigateOnce(navController)
    }
}

/** Navigates to the caregiver graph exactly once when the role becomes CAREGIVER. */
@Composable
private fun LaunchedNavigateOnce(navController: androidx.navigation.NavHostController) {
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val current = navController.currentDestination?.route
        if (current != Routes.CAREGIVER) {
            navController.navigate(Routes.CAREGIVER)
        }
    }
}

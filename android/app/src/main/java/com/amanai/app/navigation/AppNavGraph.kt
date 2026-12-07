package com.amanai.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.amanai.data.GlobalSafetyState
import com.amanai.data.SafetyEvent
import com.amanai.data.local.PreferenceManager
import com.amanai.features.alert_cancelled.AlertCancelledScreen
import com.amanai.features.alert_history.AlertHistoryScreen
import com.amanai.features.alert_delay.AlertDelayConfigScreen
import com.amanai.features.alert_countdown.AlertCountdownScreen
import com.amanai.features.alert_detected.AlertDetectedScreen
import com.amanai.features.alert_sent_status.AlertSentStatusScreen
import com.amanai.features.detection_status.DetectionStatusScreen
import com.amanai.features.weather.WeatherForecastScreen
import com.amanai.features.weather.WeatherHomeScreen
import com.amanai.features.onboarding.OnboardingScreen
import com.amanai.features.panic_quick_erase.PanicQuickEraseScreen
import com.amanai.features.permissions.PermissionsSetupScreen
import com.amanai.features.safety_dashboard.SafetyDashboardScreen
import com.amanai.features.safety_settings.SafetySettingsScreen
import com.amanai.features.smartwatch_sync.SmartwatchSyncScreen
import com.amanai.features.iot_sync.IotSyncScreen
import com.amanai.features.secret_access.SecretAccessPinScreen
import com.amanai.features.splash.SplashScreen
import com.amanai.features.trust_contacts.TrustContactsScreen
import com.amanai.features.trust_contacts.PairingIdentityScreen
import com.amanai.features.alert_countdown.AlertViewModel
import com.amanai.features.auth.AuthScreen
import com.amanai.features.safety_settings.AccountDetailScreen
import com.amanai.features.safety_settings.ModifyAccountScreen
import com.amanai.features.safety_settings.AiSensitivityScreen
import com.amanai.features.safety_settings.TrustAccountScreen
import com.amanai.features.emergency_received.EmergencyReceivedScreen
import androidx.navigation.NavGraph.Companion.findStartDestination
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AppNavGraph(
    modifier: Modifier = Modifier,
    startDestination: String = Routes.SPLASH,
    preferenceManager: PreferenceManager
) {
    val navController = rememberNavController()
    fun navigateSingleTop(route: String) {
        if (navController.currentDestination?.route == route) return
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    fun navigateBottomNav(route: String) {
        if (navController.currentDestination?.route == route) return
        navController.navigate(route) {
            val startDest = navController.graph.findStartDestination().route
            val popDestination = if (startDest != null && startDest != Routes.SPLASH) {
                startDest
            } else {
                Routes.WEATHER_HOME
            }
            popUpTo(popDestination) {
                saveState = false
            }
            launchSingleTop = true
            restoreState = false
        }
    }

    LaunchedEffect(Unit) {
        GlobalSafetyState.safetyEvents.collectLatest { event ->
            val nextRoute = when (event) {
                is SafetyEvent.PanicTriggered -> Routes.ALERT_COUNTDOWN + "?panic=true"
                is SafetyEvent.HighRiskDetected -> {
                    if (preferenceManager.autoEscalate) Routes.ALERT_COUNTDOWN else Routes.ALERT_DETECTED
                }
            }
            navController.navigate(nextRoute) {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(startDestination) {
        if (startDestination != Routes.SPLASH && 
            navController.currentDestination?.route != Routes.SPLASH) {
            
            if (startDestination.startsWith(Routes.ALERT_DETECTED) || 
                startDestination.startsWith(Routes.ALERT_COUNTDOWN) || 
                startDestination.startsWith(Routes.ALERT_SENT_STATUS) || 
                startDestination.startsWith(Routes.ALERT_CANCELLED) ||
                startDestination.startsWith(Routes.DETECTION_STATUS)) {
                
                navController.navigate(Routes.SAFETY_DASHBOARD) {
                    launchSingleTop = true
                }
            }
            navController.navigate(startDestination) {
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH,
        modifier = modifier
    ) {

        composable(Routes.SPLASH) {
            SplashScreen(
                onFinished = {
                    if (preferenceManager.isOnboardingComplete) {
                        navController.navigate(Routes.WEATHER_HOME) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                            launchSingleTop = true
                        }
                        if (startDestination != Routes.SPLASH) {
                            if (startDestination.startsWith(Routes.ALERT_DETECTED) || 
                                startDestination.startsWith(Routes.ALERT_COUNTDOWN) || 
                                startDestination.startsWith(Routes.ALERT_SENT_STATUS) || 
                                startDestination.startsWith(Routes.ALERT_CANCELLED) ||
                                startDestination.startsWith(Routes.DETECTION_STATUS)) {
                                
                                navController.navigate(Routes.SAFETY_DASHBOARD) {
                                    launchSingleTop = true
                                }
                            }
                            navController.navigate(startDestination) {
                                launchSingleTop = true
                            }
                        }
                    } else {
                        navController.navigate(Routes.ONBOARDING) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }
        composable(Routes.WEATHER_HOME) {
            WeatherHomeScreen(
                onWeatherClick = { navigateBottomNav(Routes.WEATHER_HOME) },
                onForecastClick = { navigateBottomNav(Routes.WEATHER_FORECAST) },
                onLogoLongClick = { navigateSingleTop(Routes.SECRET_ACCESS_PIN) }
            )
        }
        composable(Routes.WEATHER_FORECAST) {
            WeatherForecastScreen(
                onWeatherClick = { navigateBottomNav(Routes.WEATHER_HOME) },
                onForecastClick = { navigateBottomNav(Routes.WEATHER_FORECAST) },
                onLogoLongClick = { navigateSingleTop(Routes.SECRET_ACCESS_PIN) }
            )
        }
        composable(
            Routes.SECRET_ACCESS_PIN + "?isChanging={isChanging}",
            arguments = listOf(
                androidx.navigation.navArgument("isChanging") {
                    type = androidx.navigation.NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStackEntry ->
            val isChanging = backStackEntry.arguments?.getBoolean("isChanging") ?: false
            SecretAccessPinScreen(
                preferenceManager = preferenceManager,
                isChangingPin = isChanging,
                onPinValidated = {
                    if (isChanging) {
                        navController.popBackStack()
                    } else {
                        val nextRoute = if (preferenceManager.isOnboardingComplete) {
                            Routes.SAFETY_DASHBOARD
                        } else {
                            Routes.ONBOARDING
                        }
                        navController.navigate(nextRoute) {
                            popUpTo(Routes.SECRET_ACCESS_PIN) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                onCancel = { navController.popBackStack() }
            )
        }
        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onContinue = { 
                    navController.navigate(Routes.PERMISSIONS_SETUP) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.PERMISSIONS_SETUP) {
            val isFromSettings = navController.previousBackStackEntry?.destination?.route == Routes.SAFETY_SETTINGS ||
                                 navController.previousBackStackEntry?.destination?.route == Routes.ACCOUNT_DETAIL
            PermissionsSetupScreen(
                onCompleteSetup = { 
                    if (isFromSettings) {
                        navController.popBackStack()
                    } else {
                        navController.navigate(Routes.AUTH) {
                            popUpTo(Routes.PERMISSIONS_SETUP) { inclusive = true }
                        }
                    }
                },
                onBack = if (isFromSettings) { { navController.popBackStack() } } else null,
                onChangePinClick = { navController.navigate(Routes.SECRET_ACCESS_PIN + "?isChanging=true") },
                onWeatherClick = { 
                    if (preferenceManager.isOnboardingComplete) {
                        navigateBottomNav(Routes.WEATHER_HOME) 
                    }
                },
                onForecastClick = { 
                    if (preferenceManager.isOnboardingComplete) {
                        navigateBottomNav(Routes.WEATHER_FORECAST) 
                    }
                },
                onSafetyClick = { /* Already in safety flow */ },
                onSettingsClick = { 
                    if (preferenceManager.isOnboardingComplete) {
                        if (!navController.popBackStack(Routes.SAFETY_SETTINGS, inclusive = false)) {
                            navigateBottomNav(Routes.SAFETY_SETTINGS)
                        }
                    }
                }
            )
        }
        composable(Routes.AUTH) {
            AuthScreen(
                onAuthComplete = {
                    navController.navigate(Routes.TRUST_CONTACTS) {
                        popUpTo(Routes.AUTH) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.TRUST_CONTACTS) {
            TrustContactsScreen(
                preferenceManager = preferenceManager,
                onSaveContinue = { 
                    navController.navigate(Routes.ALERT_DELAY_CONFIG) {
                        popUpTo(Routes.TRUST_CONTACTS) { inclusive = true }
                    }
                },
                onWeatherClick = { navigateBottomNav(Routes.WEATHER_HOME) },
                onForecastClick = { navigateBottomNav(Routes.WEATHER_FORECAST) },
                onSafetyClick = { /* Already in safety flow */ },
                onSettingsClick = { 
                    if (!navController.popBackStack(Routes.SAFETY_SETTINGS, inclusive = false)) {
                        navigateBottomNav(Routes.SAFETY_SETTINGS)
                    }
                },
                onShowMyQr = { navigateSingleTop(Routes.TRUST_ACCOUNT_PAGE) }
            )
        }
        composable(Routes.ALERT_DELAY_CONFIG) {
            val isOnboarding = !preferenceManager.isOnboardingComplete
            AlertDelayConfigScreen(
                preferenceManager = preferenceManager,
                onSaveSettings = {
                    if (isOnboarding) {
                        preferenceManager.isOnboardingComplete = true
                        navController.navigate(Routes.WEATHER_HOME) {
                            popUpTo(Routes.ALERT_DELAY_CONFIG) { inclusive = true }
                            launchSingleTop = true
                        }
                        navController.navigate(Routes.SAFETY_DASHBOARD) {
                            launchSingleTop = true
                        }
                    } else {
                        navController.popBackStack()
                    }
                },
                onBack = if (!isOnboarding) { { navController.popBackStack() } } else null,
                onWeatherClick = { navigateBottomNav(Routes.WEATHER_HOME) },
                onForecastClick = { navigateBottomNav(Routes.WEATHER_FORECAST) },
                onSafetyClick = { 
                    if (!navController.popBackStack(Routes.SAFETY_DASHBOARD, inclusive = false)) {
                        navigateBottomNav(Routes.SAFETY_DASHBOARD)
                    }
                },
                onSettingsClick = { 
                    if (!navController.popBackStack(Routes.SAFETY_SETTINGS, inclusive = false)) {
                        navigateBottomNav(Routes.SAFETY_SETTINGS)
                    }
                }
            )
        }
        composable(Routes.SAFETY_DASHBOARD) {
            SafetyDashboardScreen(
                onSosClick = { navigateSingleTop(Routes.ALERT_DETECTED) },
                onHistoryClick = { navigateSingleTop(Routes.ALERT_HISTORY) },
                onAdvancedSettingsClick = { navigateSingleTop(Routes.SAFETY_SETTINGS) },
                onPanicTriggerClick = { navigateSingleTop(Routes.AI_SENSITIVITY) },
                onWeatherClick = { navigateBottomNav(Routes.WEATHER_HOME) },
                onForecastClick = { navigateBottomNav(Routes.WEATHER_FORECAST) },
                onSafetyClick = { navigateBottomNav(Routes.SAFETY_DASHBOARD) },
                onSettingsClick = { navigateBottomNav(Routes.SAFETY_SETTINGS) },
                onDetectionStatusClick = { navigateSingleTop(Routes.DETECTION_STATUS) }
            )
        }
        composable(Routes.DETECTION_STATUS) {
            DetectionStatusScreen(
                onWeatherClick = { navigateBottomNav(Routes.WEATHER_HOME) },
                onForecastClick = { navigateBottomNav(Routes.WEATHER_FORECAST) },
                onSafetyClick = { 
                    if (!navController.popBackStack(Routes.SAFETY_DASHBOARD, inclusive = false)) {
                        navigateBottomNav(Routes.SAFETY_DASHBOARD)
                    }
                },
                onSettingsClick = { navigateBottomNav(Routes.SAFETY_SETTINGS) }
            )
        }
        composable(Routes.ALERT_DETECTED) {
            val context = androidx.compose.ui.platform.LocalContext.current
            val locationProvider = remember { com.amanai.location.LocationProvider(context) }
            val viewModel: AlertViewModel = viewModel(
                factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return AlertViewModel(
                            context = context,
                            preferenceManager = preferenceManager,
                            locationProvider = locationProvider
                        ) as T
                    }
                }
            )
            
            AlertDetectedScreen(
                onConfirmSos = { 
                    viewModel.confirmAlert()
                    navController.navigate(Routes.ALERT_SENT_STATUS) {
                        popUpTo(Routes.ALERT_DETECTED) { inclusive = true }
                    }
                },
                onCancelAlert = { 
                    viewModel.cancelCountdown()
                    navController.navigate(Routes.ALERT_CANCELLED) {
                        popUpTo(Routes.ALERT_DETECTED) { inclusive = true }
                    }
                }
            )
        }
        composable(
            Routes.ALERT_COUNTDOWN + "?panic={panic}",
            arguments = listOf(
                androidx.navigation.navArgument("panic") { 
                    type = androidx.navigation.NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStackEntry ->
            val isPanic = backStackEntry.arguments?.getBoolean("panic") ?: false
            val context = androidx.compose.ui.platform.LocalContext.current
            val locationProvider = remember { com.amanai.location.LocationProvider(context) }
            val viewModel: AlertViewModel = viewModel(
                factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return AlertViewModel(
                            context = context,
                            preferenceManager = preferenceManager,
                            locationProvider = locationProvider
                        ) as T
                    }
                }
            )
            AlertCountdownScreen(
                onCancelRequest = {
                    viewModel.cancelCountdown()
                    GlobalSafetyState.pauseMonitoring(preferenceManager.monitoringPauseDuration)
                    navigateSingleTop(Routes.ALERT_CANCELLED)
                },
                onCountdownFinished = { navigateSingleTop(Routes.ALERT_SENT_STATUS) },
                viewModel = viewModel,
                isPanic = isPanic
            )
        }
        composable(Routes.ALERT_CANCELLED) {
            AlertCancelledScreen(
                onReturnToDashboard = { 
                    navController.navigate(Routes.SAFETY_DASHBOARD) {
                        popUpTo(Routes.SAFETY_DASHBOARD) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onWeatherClick = { navigateBottomNav(Routes.WEATHER_HOME) },
                onForecastClick = { navigateBottomNav(Routes.WEATHER_FORECAST) },
                onSafetyClick = { 
                    if (!navController.popBackStack(Routes.SAFETY_DASHBOARD, inclusive = false)) {
                        navigateBottomNav(Routes.SAFETY_DASHBOARD)
                    }
                },
                onSettingsClick = { navigateBottomNav(Routes.SAFETY_SETTINGS) }
            )
        }
        composable(Routes.ALERT_SENT_STATUS) {
            AlertSentStatusScreen(
                onEndAlert = { 
                    navController.navigate(Routes.SAFETY_DASHBOARD) {
                        popUpTo(Routes.SAFETY_DASHBOARD) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onWeatherClick = { navigateBottomNav(Routes.WEATHER_HOME) },
                onForecastClick = { navigateBottomNav(Routes.WEATHER_FORECAST) },
                onSafetyClick = { 
                    if (!navController.popBackStack(Routes.SAFETY_DASHBOARD, inclusive = false)) {
                        navigateBottomNav(Routes.SAFETY_DASHBOARD)
                    }
                },
                onSettingsClick = { navigateBottomNav(Routes.SAFETY_SETTINGS) }
            )
        }
        composable(Routes.ALERT_HISTORY) {
            AlertHistoryScreen(
                onWeatherClick = { navigateBottomNav(Routes.WEATHER_HOME) },
                onForecastClick = { navigateBottomNav(Routes.WEATHER_FORECAST) },
                onSafetyClick = { 
                    if (!navController.popBackStack(Routes.SAFETY_DASHBOARD, inclusive = false)) {
                        navigateBottomNav(Routes.SAFETY_DASHBOARD)
                    }
                },
                onSettingsClick = { navigateBottomNav(Routes.SAFETY_SETTINGS) }
            )
        }
        composable(Routes.SAFETY_SETTINGS) {
            SafetySettingsScreen(
                onEmergencyContactsClick = { navigateSingleTop(Routes.TRUST_CONTACTS) },
                onAccountDetailClick = { navigateSingleTop(Routes.ACCOUNT_DETAIL) },
                onAiSensitivityClick = { navigateSingleTop(Routes.AI_SENSITIVITY) },
                onSmartWatchClick = { navigateSingleTop(Routes.SMARTWATCH_SYNC) },
                onVaultSecurityClick = { navigateSingleTop(Routes.PERMISSIONS_SETUP) },
                onAlertDelayClick = { navigateSingleTop(Routes.ALERT_DELAY_CONFIG) },
                onWeatherClick = { navigateBottomNav(Routes.WEATHER_HOME) },
                onForecastClick = { navigateBottomNav(Routes.WEATHER_FORECAST) },
                onSafetyClick = { navigateBottomNav(Routes.SAFETY_DASHBOARD) },
                onSettingsClick = { navigateBottomNav(Routes.SAFETY_SETTINGS) }
            )
        }
        composable(Routes.ACCOUNT_DETAIL) {
            AccountDetailScreen(
                onModifyAccount = { navigateSingleTop(Routes.MODIFY_ACCOUNT) },
                onTrustAccount = { navigateSingleTop(Routes.TRUST_ACCOUNT_PAGE) },
                onPermissionSetup = { navigateSingleTop(Routes.PERMISSIONS_SETUP) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.MODIFY_ACCOUNT) {
            ModifyAccountScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.TRUST_ACCOUNT_PAGE) {
            PairingIdentityScreen(
                preferenceManager = preferenceManager,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.AI_SENSITIVITY) {
            AiSensitivityScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.PANIC_QUICK_ERASE) {
            PanicQuickEraseScreen(
                onClose = { navigateSingleTop(Routes.SAFETY_SETTINGS) }
            )
        }
        composable(Routes.SMARTWATCH_SYNC) {
            SmartwatchSyncScreen(
                onIotHubClick = { navigateSingleTop(Routes.IOT_SYNC) },
                onWeatherClick = { navigateBottomNav(Routes.WEATHER_HOME) },
                onForecastClick = { navigateBottomNav(Routes.WEATHER_FORECAST) },
                onSafetyClick = { 
                    if (!navController.popBackStack(Routes.SAFETY_DASHBOARD, inclusive = false)) {
                        navigateBottomNav(Routes.SAFETY_DASHBOARD)
                    }
                },
                onSettingsClick = { 
                    if (!navController.popBackStack(Routes.SAFETY_SETTINGS, inclusive = false)) {
                        navigateBottomNav(Routes.SAFETY_SETTINGS)
                    }
                }
            )
        }
        composable(Routes.IOT_SYNC) {
            IotSyncScreen(
                onBackClick = { navController.popBackStack() },
                onWeatherClick = { navigateBottomNav(Routes.WEATHER_HOME) },
                onForecastClick = { navigateBottomNav(Routes.WEATHER_FORECAST) },
                onSafetyClick = {
                    if (!navController.popBackStack(Routes.SAFETY_DASHBOARD, inclusive = false)) {
                        navigateBottomNav(Routes.SAFETY_DASHBOARD)
                    }
                },
                onSettingsClick = {
                    if (!navController.popBackStack(Routes.SAFETY_SETTINGS, inclusive = false)) {
                        navigateBottomNav(Routes.SAFETY_SETTINGS)
                    }
                }
            )
        }
        composable(
            route = Routes.EMERGENCY_RECEIVED + "?userId={userId}&senderName={senderName}&riskLevel={riskLevel}&lat={lat}&lon={lon}",
            arguments = listOf(
                androidx.navigation.navArgument("userId") {
                    type = androidx.navigation.NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                androidx.navigation.navArgument("senderName") {
                    type = androidx.navigation.NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                androidx.navigation.navArgument("riskLevel") {
                    type = androidx.navigation.NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                androidx.navigation.navArgument("lat") {
                    type = androidx.navigation.NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                androidx.navigation.navArgument("lon") {
                    type = androidx.navigation.NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getString("userId")
            val senderName = backStackEntry.arguments?.getString("senderName")
            val riskLevel = backStackEntry.arguments?.getString("riskLevel")
            val lat = backStackEntry.arguments?.getString("lat")
            val lon = backStackEntry.arguments?.getString("lon")
            EmergencyReceivedScreen(
                userId = userId,
                senderName = senderName,
                riskLevel = riskLevel,
                lat = lat,
                lon = lon,
                onReturnToDashboard = {
                    navController.navigate(Routes.SAFETY_DASHBOARD) {
                        popUpTo(Routes.SAFETY_DASHBOARD) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}

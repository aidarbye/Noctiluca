package com.noctiluca.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.noctiluca.app.data.local.preferences.AppSettings
import com.noctiluca.app.di.AppContainer
import com.noctiluca.app.ui.screens.auth.AuthScreen
import com.noctiluca.app.ui.screens.auth.AuthViewModel
import com.noctiluca.app.ui.screens.fieldlog.ExpeditionDetailScreen
import com.noctiluca.app.ui.screens.fieldlog.ExpeditionDetailViewModel
import com.noctiluca.app.ui.screens.fieldlog.FieldLogScreen
import com.noctiluca.app.ui.screens.fieldlog.FieldLogViewModel
import com.noctiluca.app.ui.screens.profile.ProfileScreen
import com.noctiluca.app.ui.screens.profile.ProfileViewModel
import com.noctiluca.app.ui.screens.sites.SiteDetailScreen
import com.noctiluca.app.ui.screens.sites.SiteDetailViewModel
import com.noctiluca.app.ui.screens.sites.SitesScreen
import com.noctiluca.app.ui.screens.sites.SitesViewModel
import com.noctiluca.app.ui.screens.sky.SkyScreen
import com.noctiluca.app.ui.screens.sky.SkyViewModel
import com.noctiluca.app.ui.theme.NoctilucaTheme

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val TopLevelTabs = listOf(
    BottomNavTab(NoctilucaRoutes.SKY, "Sky", Icons.Outlined.AutoAwesome),
    BottomNavTab(NoctilucaRoutes.SITES, "Sites", Icons.Outlined.Explore),
    BottomNavTab(NoctilucaRoutes.FIELD_LOG, "Field Log", Icons.AutoMirrored.Outlined.MenuBook),
    BottomNavTab(NoctilucaRoutes.PROFILE, "Profile", Icons.Outlined.PersonOutline)
)

@Composable
fun NoctilucaApp(container: AppContainer) {
    val settings by container.preferencesStore.settingsFlow.collectAsStateWithLifecycle(
        initialValue = AppSettings(4.0, false, "site-assy-turgen", 0L, "")
    )

    LaunchedEffect(Unit) {
        val restored = container.authRepository.initializeSession()
        if (restored.isAuthenticated) {
            container.authRepository.refreshProfile()
        }
    }

    NoctilucaTheme(nightVisionEnabled = settings.nightVisionEnabled) {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        val showBottomBar = TopLevelTabs.any { it.route == currentRoute }
        var preselectedSiteForExpedition by remember { mutableStateOf<String?>(null) }

        fun navigateTopLevel(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        Scaffold(
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TopLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(imageVector = tab.icon, contentDescription = tab.label)
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = NoctilucaRoutes.SKY,
                modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                composable(NoctilucaRoutes.SKY) {
                    val vm: SkyViewModel = viewModel(
                        factory = SkyViewModel.Factory(
                            spaceWeatherRepository = container.spaceWeatherRepository,
                            darkSkySiteRepository = container.darkSkySiteRepository,
                            preferencesStore = container.preferencesStore,
                            workScheduler = container.workScheduler
                        )
                    )
                    SkyScreen(
                        viewModel = vm,
                        onOpenSiteDetail = { siteId ->
                            navController.navigate(NoctilucaRoutes.siteDetail(siteId))
                        },
                        onOpenSitesTab = { navigateTopLevel(NoctilucaRoutes.SITES) }
                    )
                }

                composable(NoctilucaRoutes.SITES) {
                    val vm: SitesViewModel = viewModel(
                        factory = SitesViewModel.Factory(
                            siteRepository = container.darkSkySiteRepository,
                            authRepository = container.authRepository,
                            preferencesStore = container.preferencesStore
                        )
                    )
                    SitesScreen(
                        viewModel = vm,
                        onOpenSiteDetail = { siteId ->
                            navController.navigate(NoctilucaRoutes.siteDetail(siteId))
                        },
                        onNavigateToAuth = { navController.navigate(NoctilucaRoutes.AUTH) }
                    )
                }

                composable(
                    route = NoctilucaRoutes.SITE_DETAIL,
                    arguments = listOf(navArgument("siteId") { type = NavType.StringType })
                ) { entry ->
                    val siteId = entry.arguments?.getString("siteId").orEmpty()
                    val vm: SiteDetailViewModel = viewModel(
                        factory = SiteDetailViewModel.Factory(
                            siteId = siteId,
                            siteRepository = container.darkSkySiteRepository,
                            authRepository = container.authRepository
                        )
                    )
                    SiteDetailScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() },
                        onNavigateToAuth = { navController.navigate(NoctilucaRoutes.AUTH) },
                        onPlanExpedition = {
                            preselectedSiteForExpedition = siteId
                            navigateTopLevel(NoctilucaRoutes.FIELD_LOG)
                        }
                    )
                }

                composable(NoctilucaRoutes.FIELD_LOG) {
                    val vm: FieldLogViewModel = viewModel(
                        factory = FieldLogViewModel.Factory(
                            expeditionRepository = container.expeditionRepository,
                            siteRepository = container.darkSkySiteRepository,
                            authRepository = container.authRepository,
                            workScheduler = container.workScheduler
                        )
                    )
                    FieldLogScreen(
                        viewModel = vm,
                        preselectedSiteId = preselectedSiteForExpedition,
                        onConsumePreselectedSite = { preselectedSiteForExpedition = null },
                        onOpenExpedition = { expId ->
                            navController.navigate(NoctilucaRoutes.expeditionDetail(expId))
                        },
                        onNavigateToAuth = { navController.navigate(NoctilucaRoutes.AUTH) }
                    )
                }

                composable(
                    route = NoctilucaRoutes.EXPEDITION_DETAIL,
                    arguments = listOf(navArgument("expeditionId") { type = NavType.StringType })
                ) { entry ->
                    val expeditionId = entry.arguments?.getString("expeditionId").orEmpty()
                    val vm: ExpeditionDetailViewModel = viewModel(
                        factory = ExpeditionDetailViewModel.Factory(
                            expeditionId = expeditionId,
                            expeditionRepository = container.expeditionRepository,
                            siteRepository = container.darkSkySiteRepository,
                            authRepository = container.authRepository,
                            workScheduler = container.workScheduler
                        )
                    )
                    ExpeditionDetailScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(NoctilucaRoutes.PROFILE) {
                    val vm: ProfileViewModel = viewModel(
                        factory = ProfileViewModel.Factory(
                            authRepository = container.authRepository,
                            expeditionRepository = container.expeditionRepository,
                            preferencesStore = container.preferencesStore,
                            workScheduler = container.workScheduler
                        )
                    )
                    ProfileScreen(
                        viewModel = vm,
                        notificationHelper = container.notificationHelper,
                        onNavigateToAuth = { navController.navigate(NoctilucaRoutes.AUTH) }
                    )
                }

                composable(NoctilucaRoutes.AUTH) {
                    val vm: AuthViewModel = viewModel(
                        factory = AuthViewModel.Factory(
                            authRepository = container.authRepository,
                            expeditionRepository = container.expeditionRepository,
                            workScheduler = container.workScheduler
                        )
                    )
                    AuthScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() },
                        onAuthenticated = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

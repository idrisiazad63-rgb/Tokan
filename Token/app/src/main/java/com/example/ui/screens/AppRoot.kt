package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Queue
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.performSignOut
import com.example.data.AppRole
import com.example.data.AppStrings
import com.example.data.PlatformSettings
import com.example.data.UiState
import com.example.util.VoiceAnnouncer
import com.example.viewmodel.SmartTokenViewModel

private data class NavTab(val label: String, val icon: ImageVector, val badgeCount: Int = 0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartTokenMainShell(
    viewModel: SmartTokenViewModel,
    strings: AppStrings,
    darkMode: Boolean,
    elderlyMode: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleElderlyMode: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val voiceAnnouncer = remember(context) { VoiceAnnouncer(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    DisposableEffect(Unit) {
        onDispose { voiceAnnouncer.shutdown() }
    }

    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val selectedRole by viewModel.selectedRole.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val businessesState by viewModel.approvedBusinesses.collectAsStateWithLifecycle()
    val ownedBusinessesState by viewModel.ownedBusinesses.collectAsStateWithLifecycle()
    val customerTokensState by viewModel.customerTokens.collectAsStateWithLifecycle()
    val ownerTokensState by viewModel.ownerTokens.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
    val platformSettingsState by viewModel.platformSettings.collectAsStateWithLifecycle()
    val allBusinessesAdminState by viewModel.allBusinessesAdmin.collectAsStateWithLifecycle()
    val allTokensAdminState by viewModel.allTokensAdmin.collectAsStateWithLifecycle()
    val allReportsAdminState by viewModel.allReportsAdmin.collectAsStateWithLifecycle()

    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val favoritesOnly by viewModel.favoritesOnly.collectAsStateWithLifecycle()
    val selectedBusinessId by viewModel.selectedBusinessId.collectAsStateWithLifecycle()
    val selectedBizServices by viewModel.selectedBusinessServices.collectAsStateWithLifecycle()
    val selectedBizReviews by viewModel.selectedBusinessReviews.collectAsStateWithLifecycle()
    val ownerActiveBizId by viewModel.ownerActiveBusinessId.collectAsStateWithLifecycle()
    val ownerActiveServices by viewModel.ownerActiveServices.collectAsStateWithLifecycle()
    val ownerActiveStaff by viewModel.ownerActiveStaff.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val profile = (userProfileState as? UiState.Success)?.data
    val platformSettings = (platformSettingsState as? UiState.Success)?.data ?: PlatformSettings()
    val unreadAlerts = (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0
    val activeTokensCount = (customerTokensState as? UiState.Success)?.data?.count { it.isActive } ?: 0

    var customerTab by remember { mutableIntStateOf(0) }
    var ownerTab by remember { mutableIntStateOf(0) }
    var adminTab by remember { mutableIntStateOf(0) }
    var showProfileSheet by remember { mutableStateOf(false) }

    val navTabs = when (selectedRole) {
        AppRole.CUSTOMER -> listOf(
            NavTab(strings.tabExplore, Icons.Rounded.Explore),
            NavTab(strings.tabMyTokens, Icons.Rounded.ConfirmationNumber, activeTokensCount),
            NavTab(strings.tabAlerts, Icons.Rounded.Notifications, unreadAlerts),
        )
        AppRole.BUSINESS_OWNER -> listOf(
            NavTab(strings.tabQueue, Icons.Rounded.Queue),
            NavTab(strings.tabManage, Icons.Rounded.Tune),
            NavTab(strings.tabReports, Icons.Rounded.Analytics),
        )
        AppRole.SUPER_ADMIN -> listOf(
            NavTab(strings.tabAdminOverview, Icons.Rounded.Dashboard),
            NavTab(strings.tabApprovals, Icons.Rounded.PendingActions),
            NavTab(strings.tabComplaints, Icons.Rounded.Flag),
            NavTab(strings.tabSettings, Icons.Rounded.Settings),
        )
    }

    val currentTabIndex = when (selectedRole) {
        AppRole.CUSTOMER -> customerTab
        AppRole.BUSINESS_OWNER -> ownerTab
        AppRole.SUPER_ADMIN -> adminTab
    }

    val onSelectTab: (Int) -> Unit = { idx ->
        when (selectedRole) {
            AppRole.CUSTOMER -> {
                customerTab = idx
                viewModel.openBusinessDetail(null)
            }
            AppRole.BUSINESS_OWNER -> ownerTab = idx
            AppRole.SUPER_ADMIN -> adminTab = idx
        }
    }

    val activeDetailBusiness = selectedBusinessId?.let { id ->
        (businessesState as? UiState.Success)?.data?.firstOrNull { it.id == id }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (activeDetailBusiness == null) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = strings.appName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    onClick = { showProfileSheet = true },
                                    modifier = Modifier.testTag("role_badge_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            when (selectedRole) {
                                                AppRole.CUSTOMER -> Icons.Rounded.ConfirmationNumber
                                                AppRole.BUSINESS_OWNER -> Icons.Rounded.Storefront
                                                AppRole.SUPER_ADMIN -> Icons.Rounded.AdminPanelSettings
                                            },
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            when (selectedRole) {
                                                AppRole.CUSTOMER -> strings.roleCustomer
                                                AppRole.BUSINESS_OWNER -> strings.roleOwner
                                                AppRole.SUPER_ADMIN -> strings.roleAdmin
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = onToggleLanguage,
                                modifier = Modifier.testTag("topbar_language_button"),
                            ) {
                                Icon(Icons.Rounded.Translate, contentDescription = strings.language)
                            }
                            IconButton(
                                onClick = { showProfileSheet = true },
                                modifier = Modifier.testTag("topbar_profile_button"),
                            ) {
                                Icon(Icons.Rounded.AccountCircle, contentDescription = strings.profileTitle)
                            }
                        },
                    )
                }
            },
            bottomBar = {
                if (!useRail && activeDetailBusiness == null) {
                    NavigationBar {
                        navTabs.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = currentTabIndex == idx,
                                onClick = { onSelectTab(idx) },
                                icon = {
                                    if (tab.badgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text("${tab.badgeCount}") } }) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && activeDetailBusiness == null) {
                    NavigationRail {
                        navTabs.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = currentTabIndex == idx,
                                onClick = { onSelectTab(idx) },
                                icon = {
                                    if (tab.badgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text("${tab.badgeCount}") } }) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when {
                        activeDetailBusiness != null -> {
                            BusinessDetailScreen(
                                business = activeDetailBusiness,
                                isFavorite = profile?.favoriteBusinessIds?.contains(activeDetailBusiness.id) == true,
                                servicesState = selectedBizServices,
                                reviewsState = selectedBizReviews,
                                strings = strings,
                                isBusy = isBusy,
                                onBack = { viewModel.openBusinessDetail(null) },
                                onToggleFavorite = { viewModel.toggleFavorite(activeDetailBusiness.id) },
                                onBookToken = { svc, slot, qType, payStatus, notes ->
                                    viewModel.bookToken(
                                        business = activeDetailBusiness,
                                        service = svc,
                                        slotLabel = slot,
                                        queueType = qType,
                                        paymentStatus = payStatus,
                                        notes = notes,
                                        onBooked = {
                                            viewModel.openBusinessDetail(null)
                                            customerTab = 1
                                        },
                                    )
                                },
                                onSubmitReview = { rating, comment ->
                                    viewModel.submitReview(activeDetailBusiness.id, rating, comment)
                                },
                                onSubmitReport = { reason ->
                                    viewModel.submitReport(activeDetailBusiness, reason)
                                },
                            )
                        }
                        selectedRole == AppRole.CUSTOMER -> {
                            when (customerTab) {
                                0 -> CustomerExploreScreen(
                                    strings = strings,
                                    businessesState = businessesState,
                                    tokensState = customerTokensState,
                                    platformSettings = platformSettings,
                                    favoriteIds = profile?.favoriteBusinessIds.orEmpty(),
                                    selectedCategory = selectedCategory,
                                    searchQuery = searchQuery,
                                    favoritesOnly = favoritesOnly,
                                    isAdminAccount = viewModel.isAdminAccount,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onSelectCategory = viewModel::selectCategory,
                                    onToggleFavoritesOnly = viewModel::toggleFavoritesOnly,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onOpenBusiness = { viewModel.openBusinessDetail(it.id) },
                                    onOpenMyTokens = { customerTab = 1 },
                                    onSeedDemo = viewModel::seedDemoData,
                                )
                                1 -> CustomerTokensScreen(
                                    strings = strings,
                                    tokensState = customerTokensState,
                                    businessesState = businessesState,
                                    voiceAnnouncer = voiceAnnouncer,
                                    onCancelToken = viewModel::cancelToken,
                                    onRescheduleToken = viewModel::rescheduleToken,
                                )
                                else -> CustomerAlertsScreen(
                                    strings = strings,
                                    notificationsState = notificationsState,
                                    onMarkRead = viewModel::markNotificationRead,
                                )
                            }
                        }
                        selectedRole == AppRole.BUSINESS_OWNER -> {
                            BusinessOwnerDashboardScreen(
                                tabIndex = ownerTab,
                                strings = strings,
                                ownedBusinessesState = ownedBusinessesState,
                                activeBusinessId = ownerActiveBizId,
                                ownerTokensState = ownerTokensState,
                                servicesState = ownerActiveServices,
                                staffState = ownerActiveStaff,
                                isAdminAccount = viewModel.isAdminAccount,
                                voiceAnnouncer = voiceAnnouncer,
                                onSelectBusiness = viewModel::selectOwnerBusiness,
                                onRegisterBusiness = { name, cat, city, area, addr, phone, hours, desc, branch, limit, avg, counters ->
                                    viewModel.registerBusiness(
                                        name, cat, city, area, addr, phone, hours, desc, branch, limit, avg, counters,
                                    )
                                },
                                onSeedDemo = viewModel::seedDemoData,
                                onCallNext = viewModel::callNextInQueue,
                                onUpdateToken = { bizId, tok, status -> viewModel.ownerUpdateToken(bizId, tok, status) },
                                onAddWalkIn = viewModel::addWalkInToken,
                                onUpdateQueueStatus = viewModel::updateQueueStatus,
                                onUpdateSettings = viewModel::updateBusinessSettings,
                                onAddService = viewModel::addService,
                                onDeleteService = viewModel::deleteService,
                                onAddStaff = viewModel::addStaff,
                            )
                        }
                        else -> {
                            SuperAdminDashboardScreen(
                                tabIndex = adminTab,
                                strings = strings,
                                isAdminAccount = viewModel.isAdminAccount,
                                businessesState = allBusinessesAdminState,
                                tokensState = allTokensAdminState,
                                reportsState = allReportsAdminState,
                                platformSettings = platformSettings,
                                onModerateBusiness = viewModel::moderateBusiness,
                                onResolveReport = viewModel::resolveReport,
                                onSavePlatformSettings = viewModel::savePlatformSettings,
                                onSeedDemo = viewModel::seedDemoData,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showProfileSheet) {
        ProfileSettingsSheet(
            strings = strings,
            userEmail = viewModel.currentUserEmail,
            profile = profile,
            selectedRole = selectedRole,
            isAdminAccount = viewModel.isAdminAccount,
            darkMode = darkMode,
            elderlyMode = elderlyMode,
            onSelectRole = { role ->
                viewModel.selectRole(role)
                viewModel.openBusinessDetail(null)
            },
            onSaveProfile = { name, phone, role ->
                viewModel.updateProfile(name, phone, role)
                showProfileSheet = false
            },
            onToggleLanguage = onToggleLanguage,
            onToggleDarkMode = onToggleDarkMode,
            onToggleElderlyMode = onToggleElderlyMode,
            onSignOut = {
                showProfileSheet = false
                performSignOut(credentialManager, scope)
            },
            onDismiss = { showProfileSheet = false },
        )
    }
}

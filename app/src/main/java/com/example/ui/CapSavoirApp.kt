package com.example.ui

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.remote.CloudSyncStatus
import com.example.domain.CapSavoirConstants
import com.example.ui.auth.signOutWithCleanup
import com.example.ui.components.StatusPill
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.CapSavoirDialogs
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GlobalSearchDialog
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.OperationsScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.ProspectsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.theme.CapBorder
import com.example.ui.theme.CapCanvas
import com.example.ui.theme.CapDanger
import com.example.ui.theme.CapDangerBg
import com.example.ui.theme.CapGreen
import com.example.ui.theme.CapLavender
import com.example.ui.theme.CapLavenderText
import com.example.ui.theme.CapMistBlue
import com.example.ui.theme.CapMuted
import com.example.ui.theme.CapNavActiveBg
import com.example.ui.theme.CapNavy
import com.example.ui.theme.CapOrange
import com.example.ui.theme.CapOrangeBg
import com.example.ui.theme.CapOrangeDarkText
import com.example.ui.theme.CapOrangeText
import com.example.ui.theme.CapSlateBlue
import com.example.ui.theme.CapSuccessBg
import com.example.ui.theme.CapSuccessText
import com.example.ui.theme.CapSurface
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

@Serializable
data object StudentsRoute

@Serializable
data object GroupsRoute

@Serializable
data object AttendanceRoute

@Serializable
data object OperationsRoute

@Serializable
data object ProspectsRoute

@Serializable
data object ReportsRoute

@Serializable
data object SettingsRoute

private data class NavItemSpec(
    val route: AppRoute,
    val dest: Any,
    val label: String,
    val subtitle: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val ALL_NAV_ITEMS = listOf(
    NavItemSpec(AppRoute.DASHBOARD, DashboardRoute, "Accueil", "Vue d'ensemble", Icons.Rounded.Home, Icons.Outlined.Home, "nav_dashboard"),
    NavItemSpec(AppRoute.STUDENTS, StudentsRoute, "Élèves", "Fiches scolaires", Icons.Rounded.People, Icons.Outlined.People, "nav_students"),
    NavItemSpec(AppRoute.GROUPS, GroupsRoute, "Groupes", "Horaires & effectifs", Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_groups"),
    NavItemSpec(AppRoute.ATTENDANCE, AttendanceRoute, "Présences", "Appel des séances", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle, "nav_attendance"),
    NavItemSpec(AppRoute.OPERATIONS, OperationsRoute, "Finances", "Paiements & caisse", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_operations"),
    NavItemSpec(AppRoute.PROSPECTS, ProspectsRoute, "Prospects", "Demandes & rappels", Icons.Rounded.PersonSearch, Icons.Outlined.PersonSearch, "nav_prospects"),
    NavItemSpec(AppRoute.REPORTS, ReportsRoute, "Rapports", "Bilans & exports CSV", Icons.Rounded.Assessment, Icons.Outlined.Assessment, "nav_reports"),
    NavItemSpec(AppRoute.SETTINGS, SettingsRoute, "Paramètres", "Tarifs, sécurité, audit", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
)

private val PHONE_PRIMARY_ROUTES = setOf(
    AppRoute.DASHBOARD,
    AppRoute.STUDENTS,
    AppRoute.ATTENDANCE,
    AppRoute.OPERATIONS
)

private val PHONE_MORE_ROUTES = setOf(
    AppRoute.GROUPS,
    AppRoute.PROSPECTS,
    AppRoute.REPORTS,
    AppRoute.SETTINGS
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapSavoirApp(viewModel: CapSavoirViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val performSignOut: () -> Unit = {
        signOutWithCleanup(
            credentialManager = credentialManager,
            scope = scope,
            beforeFirebaseSignOut = { viewModel.stopCloudSync() }
        )
    }

    var pendingSaveContent by remember { mutableStateOf<UiEffect.SaveDocument?>(null) }
    var showMoreSheet by remember { mutableStateOf(false) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val pending = pendingSaveContent
        pendingSaveContent = null
        if (uri != null && pending != null) {
            val savedOk = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(pending.content.toByteArray(Charsets.UTF_8))
                } ?: error("Flux de sortie indisponible.")
            }.isSuccess
            if (pending.isPreRestoreBackup) {
                viewModel.onPreRestoreSaveFinished(savedOk)
            }
        } else if (pending?.isPreRestoreBackup == true) {
            viewModel.onPreRestoreSaveFinished(false)
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error("Impossible de lire le fichier.")
            }.onSuccess { text ->
                viewModel.startRestoreFromJson(text)
            }.onFailure {
                viewModel.onPreRestoreSaveFinished(false)
            }
        }
    }

    fun navigateToAppRoute(route: AppRoute) {
        val targetDest: Any = when (route) {
            AppRoute.DASHBOARD -> DashboardRoute
            AppRoute.STUDENTS -> StudentsRoute
            AppRoute.GROUPS -> GroupsRoute
            AppRoute.ATTENDANCE -> AttendanceRoute
            AppRoute.OPERATIONS -> OperationsRoute
            AppRoute.PROSPECTS -> ProspectsRoute
            AppRoute.REPORTS -> ReportsRoute
            AppRoute.SETTINGS -> SettingsRoute
        }
        navController.navigate(targetDest) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is UiEffect.NavigateTo -> navigateToAppRoute(effect.route)
                is UiEffect.SaveDocument -> {
                    pendingSaveContent = effect
                    createDocumentLauncher.launch(effect.filename)
                }
                is UiEffect.PrintHtml -> {
                    printHtmlReceipt(context, effect.jobName, effect.html)
                }
            }
        }
    }

    if (uiState.isLocked) {
        PinLockScreen(
            uiState = uiState,
            onUnlock = viewModel::unlockWithPin
        )
        return
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination
    val activeRoute = when {
        currentDest?.hasRoute<StudentsRoute>() == true -> AppRoute.STUDENTS
        currentDest?.hasRoute<GroupsRoute>() == true -> AppRoute.GROUPS
        currentDest?.hasRoute<AttendanceRoute>() == true -> AppRoute.ATTENDANCE
        currentDest?.hasRoute<OperationsRoute>() == true -> AppRoute.OPERATIONS
        currentDest?.hasRoute<ProspectsRoute>() == true -> AppRoute.PROSPECTS
        currentDest?.hasRoute<ReportsRoute>() == true -> AppRoute.REPORTS
        currentDest?.hasRoute<SettingsRoute>() == true -> AppRoute.SETTINGS
        else -> AppRoute.DASHBOARD
    }

    val pageTitle = when (activeRoute) {
        AppRoute.DASHBOARD -> "Tableau de bord"
        AppRoute.STUDENTS -> "Élèves"
        AppRoute.GROUPS -> "Groupes et formations"
        AppRoute.ATTENDANCE -> "Présences"
        AppRoute.OPERATIONS -> "Finances & caisse"
        AppRoute.PROSPECTS -> "Prospects"
        AppRoute.REPORTS -> "Rapports & exports"
        AppRoute.SETTINGS -> "Paramètres"
    }

    val (syncDotColor, syncShortLabel) = when (uiState.cloudSyncStatus) {
        is CloudSyncStatus.Synced -> CapGreen to "Cloud synchronisé"
        is CloudSyncStatus.Syncing -> CapOrange to "Synchronisation…"
        is CloudSyncStatus.Error -> CapDanger to "Hors ligne"
        CloudSyncStatus.Idle -> CapOrange to "Local + Cloud"
    }

    BackHandler(enabled = showMoreSheet) {
        showMoreSheet = false
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CapCanvas)
    ) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            containerColor = CapCanvas,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = CapNavy,
                            titleContentColor = Color.White,
                            actionIconContentColor = Color.White
                        ),
                        title = {
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(syncDotColor)
                                    )
                                    Text(
                                        text = "${uiState.settings.centerName} · ${uiState.settings.centerSubtitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CapMistBlue,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = pageTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.setGlobalSearchOpen(true) },
                                modifier = Modifier.testTag("topbar_global_search_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Recherche globale",
                                    tint = Color.White
                                )
                            }
                            if (uiState.settings.pinEnabled) {
                                IconButton(
                                    onClick = viewModel::lockSession,
                                    modifier = Modifier.testTag("topbar_lock_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Verrouiller la session",
                                        tint = CapMistBlue
                                    )
                                }
                            }
                            if (useRail && uiState.canEditFinances) {
                                Button(
                                    onClick = viewModel::openNewStudentForm,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CapSlateBlue,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .testTag("topbar_new_student_btn")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Nouvel élève", fontWeight = FontWeight.Bold)
                                }
                            }
                            if (uiState.canEditFinances) {
                                Button(
                                    onClick = { viewModel.openOperationsPanel(OperationsPanel.PAYMENT) },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CapOrange,
                                        contentColor = CapOrangeText
                                    ),
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .testTag("topbar_payment_btn")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Paiement", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                }
                            }
                        }
                    )
                    HorizontalDivider(thickness = 2.dp, color = CapOrange.copy(alpha = 0.85f))
                }
            },
            bottomBar = {
                if (!useRail) {
                    Column {
                        HorizontalDivider(thickness = 1.dp, color = CapSlateBlue.copy(alpha = 0.7f))
                        NavigationBar(
                            containerColor = CapNavy,
                            tonalElevation = 0.dp
                        ) {
                            ALL_NAV_ITEMS.filter { it.route in PHONE_PRIMARY_ROUTES }.forEach { item ->
                                val selected = activeRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToAppRoute(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CapOrange,
                                        selectedTextColor = Color.White,
                                        indicatorColor = CapSlateBlue,
                                        unselectedIconColor = CapMistBlue.copy(alpha = 0.78f),
                                        unselectedTextColor = CapMistBlue.copy(alpha = 0.78f)
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                            val moreSelected = activeRoute in PHONE_MORE_ROUTES || showMoreSheet
                            NavigationBarItem(
                                selected = moreSelected,
                                onClick = { showMoreSheet = true },
                                icon = {
                                    Icon(
                                        imageVector = if (moreSelected) Icons.Rounded.Menu else Icons.Outlined.Menu,
                                        contentDescription = "Plus d'options"
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Plus",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (moreSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CapOrange,
                                    selectedTextColor = Color.White,
                                    indicatorColor = CapSlateBlue,
                                    unselectedIconColor = CapMistBlue.copy(alpha = 0.78f),
                                    unselectedTextColor = CapMistBlue.copy(alpha = 0.78f)
                                ),
                                modifier = Modifier.testTag("nav_more")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    Surface(
                        color = CapNavy,
                        modifier = Modifier
                            .width(240.dp)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Surface(
                                    color = CapSurface,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.logo_cap_savoir_horizontal),
                                        contentDescription = uiState.settings.centerName,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = "ESPACE DE GESTION",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CapMistBlue.copy(alpha = 0.72f),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                                NavigationRail(
                                    containerColor = Color.Transparent,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    ALL_NAV_ITEMS.forEach { item ->
                                        val selected = activeRoute == item.route
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateToAppRoute(item.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label
                                                )
                                            },
                                            label = { Text(item.label) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = CapOrange,
                                                selectedTextColor = Color.White,
                                                indicatorColor = CapSlateBlue,
                                                unselectedIconColor = CapMistBlue.copy(alpha = 0.78f),
                                                unselectedTextColor = CapMistBlue.copy(alpha = 0.78f)
                                            ),
                                            modifier = Modifier.testTag("${item.testTag}_rail")
                                        )
                                    }
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider(color = CapSlateBlue)
                                StatusPill(
                                    text = CapSavoirConstants.roleLabel(uiState.settings.activeRole),
                                    bgColor = CapSlateBlue,
                                    textColor = Color.White,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(syncDotColor)
                                    )
                                    Text(
                                        text = syncShortLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CapMistBlue
                                    )
                                }
                                if (uiState.userEmail.isNotBlank()) {
                                    Text(
                                        text = uiState.userEmail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CapMistBlue.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = DashboardRoute,
                        enterTransition = { fadeIn(animationSpec = tween(170)) },
                        exitTransition = { fadeOut(animationSpec = tween(130)) }
                    ) {
                        composable<DashboardRoute> {
                            DashboardScreen(
                                uiState = uiState,
                                onNavigate = ::navigateToAppRoute,
                                onOpenExpenseForm = { viewModel.openOperationsPanel(OperationsPanel.EXPENSE) }
                            )
                        }
                        composable<StudentsRoute> {
                            StudentsScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                onPickRestoreFile = {
                                    openBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                }
                            )
                        }
                        composable<GroupsRoute> {
                            GroupsScreen(
                                uiState = uiState,
                                onSelectStudent = viewModel::openStudentDetails,
                                onOpenAttendanceForGroup = viewModel::navigateToAttendanceForGroup
                            )
                        }
                        composable<AttendanceRoute> {
                            AttendanceScreen(
                                uiState = uiState,
                                viewModel = viewModel
                            )
                        }
                        composable<OperationsRoute> {
                            OperationsScreen(
                                uiState = uiState,
                                viewModel = viewModel
                            )
                        }
                        composable<ProspectsRoute> {
                            ProspectsScreen(
                                uiState = uiState,
                                viewModel = viewModel
                            )
                        }
                        composable<ReportsRoute> {
                            ReportsScreen(
                                uiState = uiState,
                                viewModel = viewModel
                            )
                        }
                        composable<SettingsRoute> {
                            SettingsScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                onPickRestoreFile = {
                                    openBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                onSignOut = performSignOut
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            containerColor = CapSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Autres modules", style = MaterialTheme.typography.titleLarge, color = CapNavy)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(syncDotColor)
                            )
                            Text(
                                text = syncShortLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = CapMuted
                            )
                        }
                    }
                    StatusPill(
                        text = CapSavoirConstants.roleLabel(uiState.settings.activeRole),
                        bgColor = CapMistBlue,
                        textColor = CapNavy
                    )
                }
                HorizontalDivider(color = CapBorder)
                ALL_NAV_ITEMS.filter { it.route in PHONE_MORE_ROUTES }.forEach { item ->
                    val selected = activeRoute == item.route
                    val (badgeBg, badgeTint) = when (item.route) {
                        AppRoute.GROUPS -> CapMistBlue to CapNavy
                        AppRoute.PROSPECTS -> CapOrangeBg to CapOrangeDarkText
                        AppRoute.REPORTS -> CapSuccessBg to CapSuccessText
                        else -> CapLavender to CapLavenderText
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) CapNavActiveBg else CapCanvas,
                        border = BorderStroke(1.dp, if (selected) CapNavy.copy(alpha = 0.25f) else CapBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("more_${item.testTag}")
                            .clickable {
                                showMoreSheet = false
                                navigateToAppRoute(item.route)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) CapNavy else badgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                    tint = if (selected) CapOrange else badgeTint
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.label, style = MaterialTheme.typography.titleSmall, color = CapNavy, fontWeight = FontWeight.Bold)
                                Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = CapMuted)
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = CapMuted
                            )
                        }
                    }
                }
                HorizontalDivider(color = CapBorder)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CapDangerBg.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, CapDanger.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("more_sign_out_btn")
                        .clickable {
                            showMoreSheet = false
                            performSignOut()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CapDangerBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Se déconnecter",
                                tint = CapDanger
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Se déconnecter",
                                style = MaterialTheme.typography.titleSmall,
                                color = CapNavy,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = uiState.userEmail.ifBlank { "Compte Google" },
                                style = MaterialTheme.typography.bodySmall,
                                color = CapMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (uiState.globalSearchOpen) {
        GlobalSearchDialog(
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { viewModel.setGlobalSearchOpen(false) }
        )
    }

    CapSavoirDialogs(uiState = uiState, viewModel = viewModel)
}

private fun printHtmlReceipt(context: Context, jobName: String, html: String) {
    val webView = WebView(context)
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            if (printManager != null && view != null) {
                val adapter = view.createPrintDocumentAdapter(jobName)
                printManager.print(jobName, adapter, PrintAttributes.Builder().build())
            }
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
}

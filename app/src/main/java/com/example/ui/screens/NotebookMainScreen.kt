package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutUser
import com.example.data.NotebookRepository
import com.example.data.PhotoStorage
import com.example.model.NotebookPage
import com.example.model.SnowIntensity
import com.example.model.UiState
import com.example.pdf.PdfExporter
import com.example.ui.components.CoverEditDialog
import com.example.ui.components.ExportPdfBottomSheet
import com.example.ui.components.NewSheetBottomSheet
import com.example.ui.components.SnowfallOverlay
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CranberryVelvet
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotebookMainScreen(
    currentUserId: String,
    userDisplayName: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val vm: NotebookViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NotebookViewModel(
                    repository = NotebookRepository(db),
                    currentUserId = currentUserId,
                    photoStorage = PhotoStorage(app),
                )
            }
        },
    )

    val pagesState by vm.pagesState.collectAsStateWithLifecycle()
    val cover by vm.coverState.collectAsStateWithLifecycle()
    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val activeFilter by vm.activeFilter.collectAsStateWithLifecycle()
    val snowIntensity by vm.snowIntensity.collectAsStateWithLifecycle()
    val selectedPageId by vm.selectedPageId.collectAsStateWithLifecycle()
    val isSaving by vm.isSaving.collectAsStateWithLifecycle()
    val pdfState by vm.pdfExportState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showNewSheetDialog by remember { mutableStateOf(false) }
    var showCoverDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var activePageForExport by remember { mutableStateOf<NotebookPage?>(null) }

    // Back handler returns from Book Editor to Overview grid
    BackHandler(enabled = selectedTab == MainTab.BOOK) {
        vm.selectTab(MainTab.OVERVIEW)
    }

    LaunchedEffect(Unit) {
        vm.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val allPages = (pagesState as? UiState.Success)?.data.orEmpty()
    val filteredPages = vm.filterPages(allPages, activeFilter)
    val darkTheme = isSystemInDarkTheme()
    val snowColor = if (darkTheme) Color(0xFFFFFFFF) else Color(0xFF9EB9CE)

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 680.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground,
                        ),
                        title = {
                            Column {
                                Text(
                                    text = cover.notebookTitle,
                                    style = MaterialTheme.typography.headlineMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (isSaving) {
                                    Text(
                                        text = "Сохраняем…",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGold,
                                    )
                                } else if (!userDisplayName.isNullOrBlank()) {
                                    Text(
                                        text = userDisplayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        },
                        actions = {
                            // Snowflake animation toggle button
                            IconButton(
                                onClick = { vm.cycleSnowIntensity() },
                                modifier = Modifier.testTag("toggle_snow_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AcUnit,
                                    contentDescription = "Переключить снегопад",
                                    tint = when (snowIntensity) {
                                        SnowIntensity.OFF -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                        SnowIntensity.GENTLE -> MaterialTheme.colorScheme.primary
                                        SnowIntensity.MAGIC -> ChampagneGold
                                    },
                                )
                            }

                            // PDF Export shortcut button
                            IconButton(
                                onClick = {
                                    activePageForExport = allPages.firstOrNull { it.id == selectedPageId }
                                        ?: allPages.firstOrNull()
                                    showExportDialog = true
                                },
                                modifier = Modifier.testTag("top_export_pdf_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureAsPdf,
                                    contentDescription = "Экспорт в PDF",
                                    tint = CranberryVelvet,
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = { showOverflowMenu = true },
                                    modifier = Modifier.testTag("overflow_menu_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Меню",
                                    )
                                }
                                DropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Изменить обложку") },
                                        onClick = {
                                            showOverflowMenu = false
                                            showCoverDialog = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Снежинки: ${snowIntensity.labelRu}") },
                                        leadingIcon = { Icon(Icons.Rounded.AcUnit, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            vm.cycleSnowIntensity()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Выйти из аккаунта") },
                                        leadingIcon = {
                                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            signOutUser(credentialManager, scope)
                                        },
                                    )
                                }
                            }
                        },
                    )
                },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = { showNewSheetDialog = true },
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.testTag("add_new_sheet_fab"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Новый листок",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!isExpanded) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        ) {
                            NavigationBarItem(
                                selected = selectedTab == MainTab.OVERVIEW,
                                onClick = { vm.selectTab(MainTab.OVERVIEW) },
                                icon = { Icon(Icons.Rounded.GridView, contentDescription = null) },
                                label = { Text("Листки") },
                                modifier = Modifier.testTag("nav_tab_overview"),
                            )
                            NavigationBarItem(
                                selected = selectedTab == MainTab.BOOK,
                                onClick = { vm.selectTab(MainTab.BOOK) },
                                icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null) },
                                label = { Text("Блокнот") },
                                modifier = Modifier.testTag("nav_tab_book"),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (isExpanded) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            Spacer(modifier = Modifier.padding(top = 12.dp))
                            NavigationRailItem(
                                selected = selectedTab == MainTab.OVERVIEW,
                                onClick = { vm.selectTab(MainTab.OVERVIEW) },
                                icon = { Icon(Icons.Rounded.GridView, contentDescription = null) },
                                label = { Text("Листки") },
                            )
                            NavigationRailItem(
                                selected = selectedTab == MainTab.BOOK,
                                onClick = { vm.selectTab(MainTab.BOOK) },
                                icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null) },
                                label = { Text("Блокнот") },
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 920.dp),
                        ) {
                            when (val state = pagesState) {
                                is UiState.Loading -> {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                                    ) {
                                        CircularProgressIndicator(
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(40.dp),
                                        )
                                        Spacer(modifier = Modifier.padding(top = 12.dp))
                                        Text(
                                            text = "Раскрываем праздничный блокнот…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                is UiState.Error -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                                    ) {
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = CranberryVelvet,
                                        )
                                    }
                                }

                                is UiState.Success -> {
                                    when (selectedTab) {
                                        MainTab.OVERVIEW -> {
                                            NotebookOverviewTab(
                                                cover = cover,
                                                allPages = state.data,
                                                filteredPages = filteredPages,
                                                activeFilter = activeFilter,
                                                onSelectFilter = vm::setFilter,
                                                onOpenPage = vm::openPage,
                                                onToggleFavorite = vm::toggleFavorite,
                                                onEditCover = { showCoverDialog = true },
                                            )
                                        }

                                        MainTab.BOOK -> {
                                            NotebookPageEditor(
                                                pages = state.data,
                                                initialPageId = selectedPageId,
                                                photoStorage = vm.photoStorage,
                                                onActivePageChanged = { activePageForExport = it },
                                                onSavePage = vm::savePage,
                                                onToggleFavorite = vm::toggleFavorite,
                                                onChangeTheme = vm::changeTheme,
                                                onToggleChecklist = vm::toggleChecklistItem,
                                                onAddChecklist = vm::addChecklistItem,
                                                onRemoveChecklist = vm::removeChecklistItem,
                                                onAttachPhoto = vm::attachPhoto,
                                                onUpdateCaption = vm::updatePhotoCaption,
                                                onRemovePhoto = vm::removePhoto,
                                                onDeletePage = vm::deletePage,
                                                onExportSingleSheet = { sheet ->
                                                    activePageForExport = sheet
                                                    showExportDialog = true
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Gentle falling snowflakes across the entire notebook UI (non-interactive Canvas)
        SnowfallOverlay(
            intensity = snowIntensity,
            tintColor = snowColor,
            modifier = Modifier.fillMaxSize(),
        )
    }

    if (showNewSheetDialog) {
        NewSheetBottomSheet(
            onDismiss = { showNewSheetDialog = false },
            onCreate = { title, subtitle, theme, kind, dateLabel ->
                showNewSheetDialog = false
                vm.createNewSheet(
                    title = title,
                    subtitle = subtitle,
                    theme = theme,
                    kind = kind,
                    dateLabel = dateLabel,
                    currentCount = allPages.size,
                )
            },
        )
    }

    if (showCoverDialog) {
        CoverEditDialog(
            cover = cover,
            onDismiss = { showCoverDialog = false },
            onSave = { title, subtitle, yearLabel ->
                showCoverDialog = false
                vm.updateCover(title, subtitle, yearLabel)
            },
        )
    }

    if (showExportDialog) {
        ExportPdfBottomSheet(
            exportState = pdfState,
            totalSheets = allPages.size,
            hasCurrentSheet = activePageForExport != null,
            onExportAll = {
                vm.exportPdf(context = context, pages = allPages, includeCover = true)
            },
            onExportCurrent = {
                val single = activePageForExport
                if (single != null) {
                    vm.exportPdf(context = context, pages = listOf(single), includeCover = false)
                }
            },
            onShare = { file -> PdfExporter.sharePdf(context, file) },
            onOpen = { file ->
                val opened = PdfExporter.openPdf(context, file)
                if (!opened) {
                    PdfExporter.sharePdf(context, file)
                }
            },
            onReset = vm::resetPdfExportState,
            onDismiss = { showExportDialog = false },
        )
    }
}

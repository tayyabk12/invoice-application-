package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.InvoiceRepository
import com.example.firebase.AuthScreen
import com.example.firebase.FirestoreCloudRepository
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.ui.components.GeminiAiBottomSheet
import com.example.ui.screens.BusinessProfileScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.ClientsScreen
import com.example.ui.screens.InvoiceEditorScreen
import com.example.ui.screens.InvoicePreviewScreen
import com.example.ui.screens.InvoicesDashboardScreen
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.ActiveScreen
import com.example.viewmodel.AppTab
import com.example.viewmodel.InvoiceAppViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must be the first call before setContent or any Firebase SDK usage
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        val database = AppDatabase.getInstance(applicationContext)
        val repository = InvoiceRepository(database)
        val cloudRepository = FirestoreCloudRepository(applicationContext)

        setContent {
            MyApplicationTheme {
                var currentUser by remember {
                    mutableStateOf(FirebaseAuth.getInstance().currentUser)
                }

                DisposableEffect(Unit) {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    FirebaseAuth.getInstance().addAuthStateListener(listener)
                    onDispose {
                        FirebaseAuth.getInstance().removeAuthStateListener(listener)
                    }
                }

                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        onSignInSuccess = {
                            currentUser = FirebaseAuth.getInstance().currentUser
                        }
                    )
                } else {
                    key(user.uid) {
                        val appViewModel: InvoiceAppViewModel = viewModel(
                            key = user.uid,
                            factory = InvoiceAppViewModel.provideFactory(
                                repository = repository,
                                cloudRepository = cloudRepository,
                                currentUserId = user.uid
                            )
                        )
                        SentinelVisionApp(
                            viewModel = appViewModel,
                            userEmail = user.email ?: user.displayName ?: "Signed In"
                        )
                    }
                }
            }
        }
    }
}

private data class NavTabInfo(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navTabs = listOf(
    NavTabInfo(
        tab = AppTab.INVOICES,
        label = "Invoices",
        selectedIcon = Icons.Filled.ReceiptLong,
        unselectedIcon = Icons.Outlined.ReceiptLong,
        testTag = "nav_tab_invoices"
    ),
    NavTabInfo(
        tab = AppTab.CLIENTS,
        label = "Clients",
        selectedIcon = Icons.Filled.Group,
        unselectedIcon = Icons.Outlined.Group,
        testTag = "nav_tab_clients"
    ),
    NavTabInfo(
        tab = AppTab.CATALOG,
        label = "Catalog",
        selectedIcon = Icons.Filled.Inventory2,
        unselectedIcon = Icons.Outlined.Inventory2,
        testTag = "nav_tab_catalog"
    ),
    NavTabInfo(
        tab = AppTab.PROFILE,
        label = "Profile",
        selectedIcon = Icons.Filled.Business,
        unselectedIcon = Icons.Outlined.Business,
        testTag = "nav_tab_profile"
    )
)

@Composable
fun SentinelVisionApp(
    viewModel: InvoiceAppViewModel,
    userEmail: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val activeScreen by viewModel.activeScreen.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val profile by viewModel.businessProfile.collectAsStateWithLifecycle()
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val filteredInvoices by viewModel.filteredInvoices.collectAsStateWithLifecycle()
    val allInvoices by viewModel.allInvoices.collectAsStateWithLifecycle()
    val allClients by viewModel.allClients.collectAsStateWithLifecycle()
    val allCatalogItems by viewModel.allCatalogItems.collectAsStateWithLifecycle()
    val draftState by viewModel.draftState.collectAsStateWithLifecycle()
    val isExportingPdf by viewModel.isExportingPdf.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val cloudInvoices by viewModel.cloudInvoices.collectAsStateWithLifecycle()
    val isSyncingCloud by viewModel.isSyncingCloud.collectAsStateWithLifecycle()
    val showGeminiSheet by viewModel.showGeminiSheet.collectAsStateWithLifecycle()
    val geminiQuoteState by viewModel.geminiQuoteState.collectAsStateWithLifecycle()
    val geminiAdvisorState by viewModel.geminiAdvisorState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    when (val screen = activeScreen) {
        is ActiveScreen.InvoicePreview -> {
            val invoiceWithItems = remember(allInvoices, screen.invoiceId) {
                allInvoices.firstOrNull { it.invoice.id == screen.invoiceId }
            }
            InvoicePreviewScreen(
                invoiceWithItems = invoiceWithItems,
                profile = profile,
                isExportingPdf = isExportingPdf,
                onBack = { viewModel.navigateBackToMain() },
                onEdit = { id -> viewModel.startEditInvoice(id) },
                onDuplicate = { id -> viewModel.duplicateInvoice(id) },
                onDelete = { id -> viewModel.deleteInvoice(id) },
                onRecordPayment = { id, newReceived ->
                    viewModel.recordInvoicePayment(id, newReceived)
                },
                onSharePdf = { inv ->
                    viewModel.exportAndShareInvoicePdf(context, inv)
                },
                modifier = modifier
            )
        }

        is ActiveScreen.InvoiceEditor -> {
            Box(modifier = modifier.fillMaxSize()) {
                InvoiceEditorScreen(
                    draft = draftState,
                    clients = allClients,
                    catalogItems = allCatalogItems,
                    onBack = { viewModel.navigateBackToMain() },
                    onUpdateHeader = { num, date, time, po, clientName, addr, phone, gstin, gstOn, gstRate, received, notes ->
                        viewModel.updateDraftHeader(
                            invoiceNumber = num,
                            invoiceDate = date,
                            invoiceTime = time,
                            poDate = po,
                            clientName = clientName,
                            clientAddress = addr,
                            clientPhone = phone,
                            clientGstin = gstin,
                            gstEnabled = gstOn,
                            gstRateText = gstRate,
                            receivedAmountText = received,
                            notes = notes
                        )
                    },
                    onSelectClient = { client -> viewModel.selectClientForDraft(client) },
                    onSaveClientToDirectory = { viewModel.saveDraftClientToDirectory() },
                    onAddEmptyItem = { viewModel.addEmptyLineItem() },
                    onAddCatalogItem = { catItem -> viewModel.addCatalogItemToDraft(catItem) },
                    onUpdateLineItem = { uid, desc, warranty, hsn, qty, price ->
                        viewModel.updateDraftLineItem(uid, desc, warranty, hsn, qty, price)
                    },
                    onStepQuantity = { uid, delta -> viewModel.stepLineItemQuantity(uid, delta) },
                    onRemoveLineItem = { uid -> viewModel.removeDraftLineItem(uid) },
                    onSaveInvoice = { viewModel.saveDraftInvoice() }
                )

                FloatingActionButton(
                    onClick = { viewModel.openGeminiSheet() },
                    containerColor = IndigoPrimary,
                    contentColor = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 20.dp, bottom = 84.dp)
                        .testTag("editor_gemini_ai_fab")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Gemini AI CCTV Quote Builder"
                    )
                }
            }
        }

        ActiveScreen.MainTabs -> {
            BoxWithConstraints(modifier = modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        CloudAndGeminiTopBar(
                            userEmail = userEmail,
                            cloudCount = cloudInvoices.size,
                            isSyncingCloud = isSyncingCloud,
                            onOpenGeminiAi = { viewModel.openGeminiSheet() },
                            onSyncCloud = { viewModel.syncAllToCloudNow() },
                            onSignOut = {
                                coroutineScope.launch {
                                    signOutUser(context) {
                                        viewModel.stopActiveCloudListeners()
                                    }
                                }
                            }
                        )
                    },
                    floatingActionButton = {
                        if (selectedTab == AppTab.INVOICES) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ExtendedFloatingActionButton(
                                    onClick = { viewModel.openGeminiSheet() },
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = "Gemini AI Quote"
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = "AI CCTV Quote",
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    modifier = Modifier.testTag("fab_gemini_ai_quote")
                                )
                                ExtendedFloatingActionButton(
                                    onClick = { viewModel.startNewInvoice() },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "New Invoice"
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = "New Invoice",
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    modifier = Modifier.testTag("fab_new_invoice")
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (!isWideScreen) {
                            NavigationBar {
                                navTabs.forEach { item ->
                                    val selected = selectedTab == item.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(item.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = item.label,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        modifier = Modifier.testTag(item.testTag)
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
                        if (isWideScreen) {
                            NavigationRail {
                                navTabs.forEach { item ->
                                    val selected = selectedTab == item.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(item.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = { Text(item.label) },
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        when (selectedTab) {
                            AppTab.INVOICES -> {
                                InvoicesDashboardScreen(
                                    profile = profile,
                                    stats = stats,
                                    filterState = filterState,
                                    invoices = filteredInvoices,
                                    onSearchQueryChange = { viewModel.setSearchQuery(it) },
                                    onStatusFilterChange = { viewModel.setStatusFilter(it) },
                                    onOpenInvoice = { id -> viewModel.openInvoicePreview(id) },
                                    onCreateInvoice = { viewModel.startNewInvoice() },
                                    onEditInvoice = { id -> viewModel.startEditInvoice(id) },
                                    onDuplicateInvoice = { id -> viewModel.duplicateInvoice(id) },
                                    onSharePdf = { inv ->
                                        viewModel.exportAndShareInvoicePdf(context, inv)
                                    },
                                    onRecordPayment = { updatedInv ->
                                        viewModel.recordInvoicePayment(
                                            updatedInv.invoice.id,
                                            updatedInv.invoice.receivedAmount
                                        )
                                    },
                                    onOpenGeminiAi = { viewModel.openGeminiSheet() },
                                    onOpenCatalog = { viewModel.selectTab(AppTab.CATALOG) },
                                    onOpenClients = { viewModel.selectTab(AppTab.CLIENTS) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            AppTab.CLIENTS -> {
                                ClientsScreen(
                                    clients = allClients,
                                    invoices = allInvoices,
                                    onSaveClient = { viewModel.saveClient(it) },
                                    onDeleteClient = { viewModel.deleteClient(it) },
                                    onStartInvoiceForClient = { client ->
                                        viewModel.startNewInvoice(preselectedClient = client)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            AppTab.CATALOG -> {
                                CatalogScreen(
                                    catalogItems = allCatalogItems,
                                    onSaveCatalogItem = { viewModel.saveCatalogItem(it) },
                                    onDeleteCatalogItem = { viewModel.deleteCatalogItem(it) },
                                    onCreateInvoiceFromSelection = { selectedWithQty ->
                                        viewModel.startNewInvoiceWithCatalogItems(selectedWithQty)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            AppTab.PROFILE -> {
                                BusinessProfileScreen(
                                    profile = profile,
                                    onSaveProfile = { viewModel.saveBusinessProfile(it) },
                                    onPickBrandingImage = { uri, isLogo ->
                                        viewModel.saveBrandingImageFromUri(context, uri, isLogo)
                                    },
                                    onClearBrandingImage = { isLogo ->
                                        viewModel.clearBrandingImage(isLogo)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGeminiSheet) {
        GeminiAiBottomSheet(
            quoteState = geminiQuoteState,
            advisorState = geminiAdvisorState,
            isInsideEditor = activeScreen is ActiveScreen.InvoiceEditor,
            onDismiss = { viewModel.closeGeminiSheet() },
            onGenerateQuote = { sitePrompt ->
                viewModel.generateAiCctvQuote(sitePrompt)
            },
            onApplyQuoteToInvoice = { quote, replaceExisting ->
                viewModel.applyAiQuoteToDraft(quote, replaceExisting)
            },
            onAskAdvisor = { question ->
                viewModel.askAiCctvAdvisor(question)
            }
        )
    }
}

@Composable
private fun CloudAndGeminiTopBar(
    userEmail: String,
    cloudCount: Int,
    isSyncingCloud: Boolean,
    onOpenGeminiAi: () -> Unit,
    onSyncCloud: () -> Unit,
    onSignOut: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = IndigoPrimary.copy(alpha = 0.14f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = "Firebase Cloud Connected",
                            tint = IndigoPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = userEmail.ifBlank { "Firebase Cloud Active" },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$cloudCount cloud invoice(s) synced",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onOpenGeminiAi,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IndigoPrimary,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("top_bar_gemini_ai_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Gemini AI",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Gemini AI",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onSyncCloud,
                    enabled = !isSyncingCloud,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("top_bar_cloud_sync_button")
                ) {
                    if (isSyncingCloud) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.CloudSync,
                            contentDescription = "Sync Cloud",
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Sync",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("top_bar_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign Out",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

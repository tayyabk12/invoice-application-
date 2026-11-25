package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BusinessProfileEntity
import com.example.data.CatalogItemEntity
import com.example.data.ClientEntity
import com.example.data.InvoiceEntity
import com.example.data.InvoiceLineItemEntity
import com.example.data.InvoiceRepository
import com.example.data.InvoiceWithItems
import com.example.data.PaymentStatus
import com.example.firebase.AiGeneratedCctvQuote
import com.example.firebase.CloudInvoiceDocument
import com.example.firebase.FirestoreCloudRepository
import com.example.firebase.GeminiAdvisorUiState
import com.example.firebase.GeminiCctvAssistant
import com.example.firebase.GeminiQuoteUiState
import com.example.util.InvoicePdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

enum class AppTab {
    INVOICES,
    CLIENTS,
    CATALOG,
    PROFILE
}

sealed interface ActiveScreen {
    data object MainTabs : ActiveScreen
    data class InvoicePreview(val invoiceId: Long) : ActiveScreen
    data class InvoiceEditor(val editingInvoiceId: Long? = null) : ActiveScreen
}

data class DraftLineItem(
    val uid: Long = System.nanoTime(),
    val description: String = "",
    val warrantyNote: String = "",
    val hsnSac: String = "",
    val quantityText: String = "1",
    val unitPriceText: String = "0"
) {
    val quantity: Int
        get() = quantityText.toIntOrNull()?.coerceAtLeast(1) ?: 1

    val unitPrice: Double
        get() = unitPriceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val amount: Double
        get() = roundTwoDecimals(quantity * unitPrice)
}

data class InvoiceDraftState(
    val id: Long = 0L,
    val invoiceNumber: String = "642",
    val invoiceDate: String = currentDateFormatted(),
    val invoiceTime: String = currentTimeFormatted(),
    val poDate: String = currentDateFormatted(),
    val clientId: Long? = null,
    val clientName: String = "",
    val clientAddress: String = "",
    val clientPhone: String = "",
    val clientGstin: String = "",
    val gstEnabled: Boolean = false,
    val gstRateText: String = "18",
    val receivedAmountText: String = "0",
    val notes: String = "",
    val items: List<DraftLineItem> = emptyList(),
    val validationError: String? = null
) {
    val gstRate: Double
        get() = gstRateText.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: 18.0

    val subTotal: Double
        get() = roundTwoDecimals(items.sumOf { it.amount })

    val cgstAmount: Double
        get() = if (gstEnabled) roundTwoDecimals(subTotal * (gstRate / 200.0)) else 0.0

    val sgstAmount: Double
        get() = if (gstEnabled) roundTwoDecimals(subTotal * (gstRate / 200.0)) else 0.0

    val totalAmount: Double
        get() = roundTwoDecimals(subTotal + cgstAmount + sgstAmount)

    val receivedAmount: Double
        get() = receivedAmountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val balanceAmount: Double
        get() = roundTwoDecimals((totalAmount - receivedAmount).coerceAtLeast(0.0))

    val totalQuantity: Int
        get() = items.sumOf { it.quantity }
}

data class DashboardFilterState(
    val searchQuery: String = "",
    val statusFilter: PaymentStatus? = null
)

data class DashboardStats(
    val totalBilled: Double = 0.0,
    val totalCollected: Double = 0.0,
    val totalPending: Double = 0.0,
    val invoiceCount: Int = 0
)

private fun roundTwoDecimals(value: Double): Double {
    return (value * 100.0).roundToLong() / 100.0
}

private fun currentDateFormatted(): String {
    return SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date())
}

private fun currentTimeFormatted(): String {
    return SimpleDateFormat("hh:mm a", Locale.US).format(Date())
}

class InvoiceAppViewModel(
    private val repository: InvoiceRepository,
    private val cloudRepository: FirestoreCloudRepository? = null,
    private val currentUserId: String = "",
    private val geminiAssistant: GeminiCctvAssistant = GeminiCctvAssistant()
) : ViewModel() {

    private var cloudSyncListenerJob: Job? = null

    private val _selectedTab = MutableStateFlow(AppTab.INVOICES)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _activeScreen = MutableStateFlow<ActiveScreen>(ActiveScreen.MainTabs)
    val activeScreen: StateFlow<ActiveScreen> = _activeScreen.asStateFlow()

    private val _filterState = MutableStateFlow(DashboardFilterState())
    val filterState: StateFlow<DashboardFilterState> = _filterState.asStateFlow()

    private val _draftState = MutableStateFlow(InvoiceDraftState())
    val draftState: StateFlow<InvoiceDraftState> = _draftState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isExportingPdf = MutableStateFlow(false)
    val isExportingPdf: StateFlow<Boolean> = _isExportingPdf.asStateFlow()

    private val _cloudInvoices = MutableStateFlow<List<CloudInvoiceDocument>>(emptyList())
    val cloudInvoices: StateFlow<List<CloudInvoiceDocument>> = _cloudInvoices.asStateFlow()

    private val _isSyncingCloud = MutableStateFlow(false)
    val isSyncingCloud: StateFlow<Boolean> = _isSyncingCloud.asStateFlow()

    private val _showGeminiSheet = MutableStateFlow(false)
    val showGeminiSheet: StateFlow<Boolean> = _showGeminiSheet.asStateFlow()

    private val _geminiQuoteState = MutableStateFlow<GeminiQuoteUiState>(GeminiQuoteUiState.Idle)
    val geminiQuoteState: StateFlow<GeminiQuoteUiState> = _geminiQuoteState.asStateFlow()

    private val _geminiAdvisorState = MutableStateFlow<GeminiAdvisorUiState>(GeminiAdvisorUiState.Idle)
    val geminiAdvisorState: StateFlow<GeminiAdvisorUiState> = _geminiAdvisorState.asStateFlow()

    val businessProfile: StateFlow<BusinessProfileEntity> = repository.businessProfile
        .combine(MutableStateFlow(Unit)) { profile, _ ->
            profile ?: BusinessProfileEntity()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = BusinessProfileEntity()
        )

    val allClients: StateFlow<List<ClientEntity>> = repository.allClients
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allCatalogItems: StateFlow<List<CatalogItemEntity>> = repository.allCatalogItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allInvoices: StateFlow<List<InvoiceWithItems>> = repository.allInvoices
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val filteredInvoices: StateFlow<List<InvoiceWithItems>> = combine(
        allInvoices,
        _filterState
    ) { invoices, filter ->
        invoices.filter { item ->
            val matchesStatus = filter.statusFilter == null ||
                item.invoice.paymentStatus == filter.statusFilter
            val query = filter.searchQuery.trim().lowercase()
            val matchesQuery = query.isEmpty() ||
                item.invoice.clientName.lowercase().contains(query) ||
                item.invoice.invoiceNumber.lowercase().contains(query) ||
                item.items.any { it.description.lowercase().contains(query) }
            matchesStatus && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val dashboardStats: StateFlow<DashboardStats> = allInvoices
        .combine(MutableStateFlow(Unit)) { invoices, _ ->
            DashboardStats(
                totalBilled = invoices.sumOf { it.invoice.totalAmount },
                totalCollected = invoices.sumOf { it.invoice.receivedAmount },
                totalPending = invoices.sumOf { it.invoice.balanceAmount },
                invoiceCount = invoices.size
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DashboardStats()
        )

    init {
        viewModelScope.launch {
            repository.ensureSeedData()
            startCloudListenersAndInitialSync()
        }
    }

    private fun startCloudListenersAndInitialSync() {
        val cloudRepo = cloudRepository ?: return
        if (currentUserId.isBlank()) return
        cloudSyncListenerJob?.cancel()
        cloudSyncListenerJob = viewModelScope.launch {
            cloudRepo.observeCloudInvoices(currentUserId).collect { docs ->
                _cloudInvoices.value = docs
            }
        }
    }

    fun stopActiveCloudListeners() {
        cloudSyncListenerJob?.cancel()
        cloudSyncListenerJob = null
    }

    fun syncAllToCloudNow() {
        val cloudRepo = cloudRepository ?: return
        if (currentUserId.isBlank() || _isSyncingCloud.value) return
        viewModelScope.launch {
            _isSyncingCloud.value = true
            val result = cloudRepo.syncAllLocalDataToCloud(
                userId = currentUserId,
                profile = businessProfile.value,
                clients = allClients.value,
                catalogItems = allCatalogItems.value,
                invoices = allInvoices.value
            )
            _isSyncingCloud.value = false
            result.onSuccess { count ->
                showMessage("Synced $count records to Firebase Cloud")
            }.onFailure { err ->
                showMessage("Cloud sync failed: ${err.localizedMessage ?: "Permission or network error"}")
            }
        }
    }

    fun openGeminiSheet() {
        _showGeminiSheet.value = true
    }

    fun closeGeminiSheet() {
        _showGeminiSheet.value = false
    }

    fun generateAiCctvQuote(siteRequirement: String) {
        if (siteRequirement.isBlank()) return
        viewModelScope.launch {
            _geminiQuoteState.value = GeminiQuoteUiState.Loading
            val catalogSummary = allCatalogItems.value.joinToString("\n") { item ->
                "- ${item.name} | Warranty: ${item.warrantyNote} | HSN: ${item.hsnSac} | ₹${formatCleanNumber(item.unitPrice)}"
            }
            val result = geminiAssistant.generateStructuredCctvQuote(
                siteRequirement = siteRequirement,
                catalogContext = catalogSummary
            )
            result.onSuccess { quote ->
                _geminiQuoteState.value = GeminiQuoteUiState.Success(quote)
            }.onFailure { err ->
                _geminiQuoteState.value = GeminiQuoteUiState.Error(
                    err.localizedMessage ?: "Gemini could not generate the CCTV quote."
                )
            }
        }
    }

    fun applyAiQuoteToDraft(quote: AiGeneratedCctvQuote, replaceExisting: Boolean) {
        viewModelScope.launch {
            val isCurrentlyEditing = _activeScreen.value is ActiveScreen.InvoiceEditor
            if (!isCurrentlyEditing) {
                val profile = repository.getProfileOnce()
                val today = currentDateFormatted()
                _draftState.value = InvoiceDraftState(
                    id = 0L,
                    invoiceNumber = profile.nextInvoiceNumber.toString(),
                    invoiceDate = today,
                    invoiceTime = currentTimeFormatted(),
                    poDate = today,
                    gstEnabled = false,
                    gstRateText = formatCleanNumber(profile.defaultGstRate),
                    receivedAmountText = "0",
                    notes = quote.recommendedNotes,
                    items = quote.items,
                    validationError = null
                )
                _activeScreen.value = ActiveScreen.InvoiceEditor(editingInvoiceId = null)
                showMessage("Loaded ${quote.items.size} Gemini AI CCTV items into Invoice #${profile.nextInvoiceNumber}")
            } else {
                _draftState.update { current ->
                    val mergedItems = if (replaceExisting) {
                        quote.items
                    } else {
                        val nonBlank = current.items.filter { it.description.isNotBlank() }
                        nonBlank + quote.items
                    }
                    current.copy(
                        items = mergedItems,
                        notes = if (current.notes.isBlank()) quote.recommendedNotes else current.notes,
                        validationError = null
                    )
                }
                showMessage(
                    if (replaceExisting) {
                        "Replaced draft with ${quote.items.size} Gemini AI CCTV items"
                    } else {
                        "Appended ${quote.items.size} Gemini AI CCTV items"
                    }
                )
            }
        }
    }

    fun askAiCctvAdvisor(question: String) {
        if (question.isBlank()) return
        viewModelScope.launch {
            _geminiAdvisorState.value = GeminiAdvisorUiState.Loading
            val result = geminiAssistant.streamTechnicalAdvice(
                question = question,
                onPartialUpdate = { partial ->
                    _geminiAdvisorState.value = GeminiAdvisorUiState.Streaming(partial)
                }
            )
            result.onSuccess { fullText ->
                _geminiAdvisorState.value = GeminiAdvisorUiState.Success(fullText)
            }.onFailure { err ->
                _geminiAdvisorState.value = GeminiAdvisorUiState.Error(
                    err.localizedMessage ?: "Gemini Advisor request failed."
                )
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
        _activeScreen.value = ActiveScreen.MainTabs
    }

    fun navigateBackToMain() {
        _activeScreen.value = ActiveScreen.MainTabs
    }

    fun openInvoicePreview(invoiceId: Long) {
        _activeScreen.value = ActiveScreen.InvoicePreview(invoiceId)
    }

    fun setSearchQuery(query: String) {
        _filterState.update { it.copy(searchQuery = query) }
    }

    fun setStatusFilter(status: PaymentStatus?) {
        _filterState.update { it.copy(statusFilter = status) }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    // --- Invoice Draft Builder Operations ---

    fun startNewInvoice(preselectedClient: ClientEntity? = null) {
        viewModelScope.launch {
            val profile = repository.getProfileOnce()
            val catalog = allCatalogItems.value
            val defaultFirstItem = catalog.firstOrNull()?.let {
                DraftLineItem(
                    description = it.name,
                    warrantyNote = it.warrantyNote,
                    hsnSac = it.hsnSac,
                    quantityText = "1",
                    unitPriceText = formatCleanNumber(it.unitPrice)
                )
            } ?: DraftLineItem(
                description = "SA VISION 5MP IP DOM",
                warrantyNote = "(2 YEAR GUARANTEE ONLY INTERNAL ISSUE)",
                hsnSac = "",
                quantityText = "1",
                unitPriceText = "2200"
            )

            val today = currentDateFormatted()
            _draftState.value = InvoiceDraftState(
                id = 0L,
                invoiceNumber = profile.nextInvoiceNumber.toString(),
                invoiceDate = today,
                invoiceTime = currentTimeFormatted(),
                poDate = today,
                clientId = preselectedClient?.id,
                clientName = preselectedClient?.name ?: "",
                clientAddress = preselectedClient?.address ?: "",
                clientPhone = preselectedClient?.phone ?: "",
                clientGstin = preselectedClient?.gstin ?: "",
                gstEnabled = false,
                gstRateText = formatCleanNumber(profile.defaultGstRate),
                receivedAmountText = "0",
                items = listOf(defaultFirstItem),
                validationError = null
            )
            _activeScreen.value = ActiveScreen.InvoiceEditor(editingInvoiceId = null)
        }
    }

    fun startNewInvoiceWithCatalogItems(
        selectedItemsWithQty: List<Pair<CatalogItemEntity, Int>>
    ) {
        if (selectedItemsWithQty.isEmpty()) {
            startNewInvoice()
            return
        }
        viewModelScope.launch {
            val profile = repository.getProfileOnce()
            val today = currentDateFormatted()
            val draftLines = selectedItemsWithQty.mapIndexed { idx, (catItem, qty) ->
                DraftLineItem(
                    uid = System.nanoTime() + idx,
                    description = catItem.name,
                    warrantyNote = catItem.warrantyNote,
                    hsnSac = catItem.hsnSac,
                    quantityText = qty.coerceAtLeast(1).toString(),
                    unitPriceText = formatCleanNumber(catItem.unitPrice)
                )
            }
            _draftState.value = InvoiceDraftState(
                id = 0L,
                invoiceNumber = profile.nextInvoiceNumber.toString(),
                invoiceDate = today,
                invoiceTime = currentTimeFormatted(),
                poDate = today,
                gstEnabled = false,
                gstRateText = formatCleanNumber(profile.defaultGstRate),
                receivedAmountText = "0",
                items = draftLines,
                validationError = null
            )
            _activeScreen.value = ActiveScreen.InvoiceEditor(editingInvoiceId = null)
            showMessage("Added ${draftLines.size} CCTV item(s) to Invoice #${profile.nextInvoiceNumber}")
        }
    }

    fun startEditInvoice(invoiceId: Long) {
        viewModelScope.launch {
            val existing = repository.getInvoiceOnce(invoiceId) ?: return@launch
            val inv = existing.invoice
            _draftState.value = InvoiceDraftState(
                id = inv.id,
                invoiceNumber = inv.invoiceNumber,
                invoiceDate = inv.invoiceDate,
                invoiceTime = inv.invoiceTime,
                poDate = inv.poDate,
                clientId = inv.clientId,
                clientName = inv.clientName,
                clientAddress = inv.clientAddress,
                clientPhone = inv.clientPhone,
                clientGstin = inv.clientGstin,
                gstEnabled = inv.gstEnabled,
                gstRateText = formatCleanNumber(inv.gstRate),
                receivedAmountText = formatCleanNumber(inv.receivedAmount),
                notes = inv.notes,
                items = existing.sortedItems.mapIndexed { idx, line ->
                    DraftLineItem(
                        uid = System.nanoTime() + idx,
                        description = line.description,
                        warrantyNote = line.warrantyNote,
                        hsnSac = line.hsnSac,
                        quantityText = line.quantity.toString(),
                        unitPriceText = formatCleanNumber(line.unitPrice)
                    )
                },
                validationError = null
            )
            _activeScreen.value = ActiveScreen.InvoiceEditor(editingInvoiceId = invoiceId)
        }
    }

    fun duplicateInvoice(invoiceId: Long) {
        viewModelScope.launch {
            val existing = repository.getInvoiceOnce(invoiceId) ?: return@launch
            val profile = repository.getProfileOnce()
            val inv = existing.invoice
            val today = currentDateFormatted()
            _draftState.value = InvoiceDraftState(
                id = 0L,
                invoiceNumber = profile.nextInvoiceNumber.toString(),
                invoiceDate = today,
                invoiceTime = currentTimeFormatted(),
                poDate = today,
                clientId = inv.clientId,
                clientName = inv.clientName,
                clientAddress = inv.clientAddress,
                clientPhone = inv.clientPhone,
                clientGstin = inv.clientGstin,
                gstEnabled = inv.gstEnabled,
                gstRateText = formatCleanNumber(inv.gstRate),
                receivedAmountText = "0",
                notes = inv.notes,
                items = existing.sortedItems.mapIndexed { idx, line ->
                    DraftLineItem(
                        uid = System.nanoTime() + idx,
                        description = line.description,
                        warrantyNote = line.warrantyNote,
                        hsnSac = line.hsnSac,
                        quantityText = line.quantity.toString(),
                        unitPriceText = formatCleanNumber(line.unitPrice)
                    )
                },
                validationError = null
            )
            _activeScreen.value = ActiveScreen.InvoiceEditor(editingInvoiceId = null)
            showMessage("Duplicated as Invoice #${profile.nextInvoiceNumber}")
        }
    }

    fun updateDraftHeader(
        invoiceNumber: String? = null,
        invoiceDate: String? = null,
        invoiceTime: String? = null,
        poDate: String? = null,
        clientName: String? = null,
        clientAddress: String? = null,
        clientPhone: String? = null,
        clientGstin: String? = null,
        gstEnabled: Boolean? = null,
        gstRateText: String? = null,
        receivedAmountText: String? = null,
        notes: String? = null
    ) {
        _draftState.update { current ->
            current.copy(
                invoiceNumber = invoiceNumber ?: current.invoiceNumber,
                invoiceDate = invoiceDate ?: current.invoiceDate,
                invoiceTime = invoiceTime ?: current.invoiceTime,
                poDate = poDate ?: current.poDate,
                clientName = clientName ?: current.clientName,
                clientAddress = clientAddress ?: current.clientAddress,
                clientPhone = clientPhone ?: current.clientPhone,
                clientGstin = clientGstin ?: current.clientGstin,
                gstEnabled = gstEnabled ?: current.gstEnabled,
                gstRateText = gstRateText ?: current.gstRateText,
                receivedAmountText = receivedAmountText ?: current.receivedAmountText,
                notes = notes ?: current.notes,
                validationError = null
            )
        }
    }

    fun selectClientForDraft(client: ClientEntity) {
        _draftState.update { current ->
            current.copy(
                clientId = client.id,
                clientName = client.name,
                clientAddress = client.address,
                clientPhone = client.phone,
                clientGstin = client.gstin,
                validationError = null
            )
        }
        viewModelScope.launch {
            if (client.id != 0L) {
                repository.markClientUsed(client.id)
            }
        }
    }

    fun saveDraftClientToDirectory() {
        val draft = _draftState.value
        if (draft.clientName.isBlank()) {
            showMessage("Enter a client name first to save to directory")
            return
        }
        viewModelScope.launch {
            val savedId = repository.saveClient(
                ClientEntity(
                    id = draft.clientId ?: 0L,
                    name = draft.clientName.trim().uppercase(),
                    phone = draft.clientPhone.trim(),
                    address = draft.clientAddress.trim(),
                    gstin = draft.clientGstin.trim().uppercase()
                )
            )
            _draftState.update { it.copy(clientId = savedId) }
            showMessage("Saved ${draft.clientName.trim().uppercase()} to Client Directory")
        }
    }

    fun addEmptyLineItem() {
        _draftState.update { current ->
            current.copy(
                items = current.items + DraftLineItem(
                    description = "",
                    warrantyNote = "(2 YEAR GUARANTEE ONLY INTERNAL ISSUE)",
                    hsnSac = "",
                    quantityText = "1",
                    unitPriceText = "0"
                ),
                validationError = null
            )
        }
    }

    fun addCatalogItemToDraft(catalogItem: CatalogItemEntity) {
        _draftState.update { current ->
            val existingIndex = current.items.indexOfFirst {
                it.description.equals(catalogItem.name, ignoreCase = true) &&
                    it.unitPrice == catalogItem.unitPrice
            }
            val updatedList = if (existingIndex >= 0) {
                current.items.mapIndexed { idx, line ->
                    if (idx == existingIndex) {
                        val nextQty = line.quantity + 1
                        line.copy(quantityText = nextQty.toString())
                    } else {
                        line
                    }
                }
            } else {
                // If there's only 1 blank item, replace it
                val baseItems = if (current.items.size == 1 && current.items.first().description.isBlank()) {
                    emptyList()
                } else {
                    current.items
                }
                baseItems + DraftLineItem(
                    description = catalogItem.name,
                    warrantyNote = catalogItem.warrantyNote,
                    hsnSac = catalogItem.hsnSac,
                    quantityText = "1",
                    unitPriceText = formatCleanNumber(catalogItem.unitPrice)
                )
            }
            current.copy(items = updatedList, validationError = null)
        }
    }

    fun updateDraftLineItem(
        uid: Long,
        description: String? = null,
        warrantyNote: String? = null,
        hsnSac: String? = null,
        quantityText: String? = null,
        unitPriceText: String? = null
    ) {
        _draftState.update { current ->
            current.copy(
                items = current.items.map { item ->
                    if (item.uid == uid) {
                        item.copy(
                            description = description ?: item.description,
                            warrantyNote = warrantyNote ?: item.warrantyNote,
                            hsnSac = hsnSac ?: item.hsnSac,
                            quantityText = quantityText ?: item.quantityText,
                            unitPriceText = unitPriceText ?: item.unitPriceText
                        )
                    } else {
                        item
                    }
                },
                validationError = null
            )
        }
    }

    fun stepLineItemQuantity(uid: Long, delta: Int) {
        _draftState.update { current ->
            current.copy(
                items = current.items.map { item ->
                    if (item.uid == uid) {
                        val nextQty = (item.quantity + delta).coerceAtLeast(1)
                        item.copy(quantityText = nextQty.toString())
                    } else {
                        item
                    }
                }
            )
        }
    }

    fun removeDraftLineItem(uid: Long) {
        _draftState.update { current ->
            val remaining = current.items.filterNot { it.uid == uid }
            current.copy(items = remaining)
        }
    }

    fun saveDraftInvoice(saveClientToDirectory: Boolean = true) {
        val draft = _draftState.value
        val validItems = draft.items.filter { it.description.isNotBlank() }

        if (draft.clientName.isBlank()) {
            _draftState.update { it.copy(validationError = "Please enter or select a Client / Bill To name.") }
            return
        }
        if (draft.invoiceNumber.isBlank()) {
            _draftState.update { it.copy(validationError = "Please enter an Invoice Number.") }
            return
        }
        if (validItems.isEmpty()) {
            _draftState.update { it.copy(validationError = "Please add at least one CCTV item or service.") }
            return
        }

        viewModelScope.launch {
            var resolvedClientId = draft.clientId
            if (saveClientToDirectory) {
                resolvedClientId = repository.saveClient(
                    ClientEntity(
                        id = draft.clientId ?: 0L,
                        name = draft.clientName.trim().uppercase(),
                        phone = draft.clientPhone.trim(),
                        address = draft.clientAddress.trim(),
                        gstin = draft.clientGstin.trim().uppercase()
                    )
                )
            }

            val invoiceEntity = InvoiceEntity(
                id = draft.id,
                invoiceNumber = draft.invoiceNumber.trim(),
                invoiceDate = draft.invoiceDate.trim().ifEmpty { currentDateFormatted() },
                invoiceTime = draft.invoiceTime.trim().ifEmpty { currentTimeFormatted() },
                poDate = draft.poDate.trim().ifEmpty { draft.invoiceDate.trim() },
                clientId = resolvedClientId,
                clientName = draft.clientName.trim().uppercase(),
                clientAddress = draft.clientAddress.trim(),
                clientPhone = draft.clientPhone.trim(),
                clientGstin = draft.clientGstin.trim().uppercase(),
                gstEnabled = draft.gstEnabled,
                gstRate = draft.gstRate,
                subTotal = draft.subTotal,
                cgstAmount = draft.cgstAmount,
                sgstAmount = draft.sgstAmount,
                totalAmount = draft.totalAmount,
                receivedAmount = draft.receivedAmount,
                balanceAmount = draft.balanceAmount,
                notes = draft.notes.trim()
            )

            val lineEntities = validItems.mapIndexed { idx, line ->
                InvoiceLineItemEntity(
                    sortOrder = idx,
                    description = line.description.trim().uppercase(),
                    warrantyNote = line.warrantyNote.trim().uppercase(),
                    hsnSac = line.hsnSac.trim(),
                    quantity = line.quantity,
                    unitPrice = line.unitPrice,
                    amount = line.amount
                )
            }

            val savedId = repository.saveInvoice(invoiceEntity, lineEntities)
            if (cloudRepository != null && currentUserId.isNotBlank()) {
                repository.getInvoiceOnce(savedId)?.let { savedInv ->
                    cloudRepository.syncInvoiceToCloud(currentUserId, savedInv)
                }
                if (resolvedClientId != null && resolvedClientId != 0L) {
                    cloudRepository.syncClientToCloud(
                        currentUserId,
                        ClientEntity(
                            id = resolvedClientId,
                            name = invoiceEntity.clientName,
                            phone = invoiceEntity.clientPhone,
                            address = invoiceEntity.clientAddress,
                            gstin = invoiceEntity.clientGstin
                        )
                    )
                }
            }
            showMessage("Invoice #${invoiceEntity.invoiceNumber} saved")
            _activeScreen.value = ActiveScreen.InvoicePreview(savedId)
        }
    }

    fun recordInvoicePayment(invoiceId: Long, newReceivedAmount: Double) {
        viewModelScope.launch {
            repository.recordPayment(invoiceId, newReceivedAmount)
            if (cloudRepository != null && currentUserId.isNotBlank()) {
                repository.getInvoiceOnce(invoiceId)?.let { updatedInv ->
                    cloudRepository.syncInvoiceToCloud(currentUserId, updatedInv)
                }
            }
            showMessage("Payment updated")
        }
    }

    fun deleteInvoice(invoiceId: Long) {
        viewModelScope.launch {
            repository.deleteInvoice(invoiceId)
            if (cloudRepository != null && currentUserId.isNotBlank()) {
                cloudRepository.deleteCloudInvoice(currentUserId, invoiceId)
            }
            showMessage("Invoice deleted")
            if (_activeScreen.value is ActiveScreen.InvoicePreview) {
                _activeScreen.value = ActiveScreen.MainTabs
            }
        }
    }

    fun exportAndShareInvoicePdf(context: Context, invoiceWithItems: InvoiceWithItems) {
        if (_isExportingPdf.value) return
        viewModelScope.launch {
            _isExportingPdf.value = true
            try {
                val profile = repository.getProfileOnce()
                val pdfFile = withContext(Dispatchers.IO) {
                    InvoicePdfGenerator.generatePdfFile(context, invoiceWithItems, profile)
                }
                InvoicePdfGenerator.sharePdfFile(
                    context = context,
                    pdfFile = pdfFile,
                    invoiceNumber = invoiceWithItems.invoice.invoiceNumber
                )
            } catch (e: Exception) {
                showMessage("Could not generate PDF: ${e.localizedMessage ?: "Unknown error"}")
            } finally {
                _isExportingPdf.value = false
            }
        }
    }

    // --- Client CRUD ---

    fun saveClient(client: ClientEntity) {
        if (client.name.isBlank()) {
            showMessage("Client name cannot be empty")
            return
        }
        viewModelScope.launch {
            val normalized = client.copy(
                name = client.name.trim().uppercase(),
                phone = client.phone.trim(),
                address = client.address.trim(),
                gstin = client.gstin.trim().uppercase()
            )
            val savedId = repository.saveClient(normalized)
            if (cloudRepository != null && currentUserId.isNotBlank()) {
                cloudRepository.syncClientToCloud(currentUserId, normalized.copy(id = savedId))
            }
            showMessage("Client saved")
        }
    }

    fun deleteClient(client: ClientEntity) {
        viewModelScope.launch {
            repository.deleteClient(client)
            if (cloudRepository != null && currentUserId.isNotBlank()) {
                cloudRepository.deleteCloudClient(currentUserId, client.id)
            }
            showMessage("Client removed")
        }
    }

    // --- Catalog CRUD ---

    fun saveCatalogItem(item: CatalogItemEntity) {
        if (item.name.isBlank()) {
            showMessage("Item description cannot be empty")
            return
        }
        viewModelScope.launch {
            val normalized = item.copy(
                name = item.name.trim().uppercase(),
                warrantyNote = item.warrantyNote.trim().uppercase(),
                hsnSac = item.hsnSac.trim()
            )
            val savedId = repository.saveCatalogItem(normalized)
            if (cloudRepository != null && currentUserId.isNotBlank()) {
                cloudRepository.syncCatalogItemToCloud(currentUserId, normalized.copy(id = savedId))
            }
            showMessage("Catalog item saved")
        }
    }

    fun deleteCatalogItem(item: CatalogItemEntity) {
        viewModelScope.launch {
            repository.deleteCatalogItem(item)
            if (cloudRepository != null && currentUserId.isNotBlank()) {
                cloudRepository.deleteCloudCatalogItem(currentUserId, item.id)
            }
            showMessage("Catalog item deleted")
        }
    }

    // --- Business Profile & Branding Images ---

    fun saveBusinessProfile(profile: BusinessProfileEntity) {
        viewModelScope.launch {
            repository.saveProfile(profile)
            if (cloudRepository != null && currentUserId.isNotBlank()) {
                cloudRepository.syncProfileToCloud(currentUserId, profile)
            }
            showMessage("Business profile updated")
        }
    }

    fun saveBrandingImageFromUri(context: Context, uri: Uri, isLogo: Boolean) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                try {
                    val dir = File(context.filesDir, "branding").apply { mkdirs() }
                    val fileName = if (isLogo) "company_logo.png" else "company_signature.png"
                    val destFile = File(dir, fileName)
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    destFile.absolutePath
                } catch (e: Exception) {
                    null
                }
            }
            if (savedPath != null) {
                val current = repository.getProfileOnce()
                val updated = if (isLogo) {
                    current.copy(logoPath = savedPath)
                } else {
                    current.copy(signaturePath = savedPath)
                }
                repository.saveProfile(updated)
                showMessage(if (isLogo) "Company logo updated" else "Signature stamp updated")
            } else {
                showMessage("Failed to import image")
            }
        }
    }

    fun clearBrandingImage(isLogo: Boolean) {
        viewModelScope.launch {
            val current = repository.getProfileOnce()
            val updated = if (isLogo) {
                current.copy(logoPath = null)
            } else {
                current.copy(signaturePath = null)
            }
            repository.saveProfile(updated)
            showMessage(if (isLogo) "Reset to default SV logo" else "Reset to default company stamp")
        }
    }

    private fun formatCleanNumber(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value)
        }
    }

    companion object {
        fun provideFactory(
            repository: InvoiceRepository,
            cloudRepository: FirestoreCloudRepository? = null,
            currentUserId: String = ""
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return InvoiceAppViewModel(
                        repository = repository,
                        cloudRepository = cloudRepository,
                        currentUserId = currentUserId
                    ) as T
                }
            }
        }
    }
}

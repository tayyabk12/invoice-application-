package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CatalogItemEntity
import com.example.data.ClientEntity
import com.example.ui.theme.JetBrainsMono
import com.example.util.CurrencyFormatter
import com.example.util.IndianRupeeWords
import com.example.viewmodel.DraftLineItem
import com.example.viewmodel.InvoiceDraftState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InvoiceEditorScreen(
    draft: InvoiceDraftState,
    clients: List<ClientEntity>,
    catalogItems: List<CatalogItemEntity>,
    onBack: () -> Unit,
    onUpdateHeader: (
        invoiceNumber: String?,
        invoiceDate: String?,
        invoiceTime: String?,
        poDate: String?,
        clientName: String?,
        clientAddress: String?,
        clientPhone: String?,
        clientGstin: String?,
        gstEnabled: Boolean?,
        gstRateText: String?,
        receivedAmountText: String?,
        notes: String?
    ) -> Unit,
    onSelectClient: (ClientEntity) -> Unit,
    onSaveClientToDirectory: () -> Unit = {},
    onAddEmptyItem: () -> Unit,
    onAddCatalogItem: (CatalogItemEntity) -> Unit,
    onUpdateLineItem: (
        uid: Long,
        description: String?,
        warrantyNote: String?,
        hsnSac: String?,
        quantityText: String?,
        unitPriceText: String?
    ) -> Unit,
    onStepQuantity: (uid: Long, delta: Int) -> Unit,
    onRemoveLineItem: (uid: Long) -> Unit,
    onSaveInvoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showClientPicker by remember { mutableStateOf(false) }
    var showCatalogPicker by remember { mutableStateOf(false) }

    val isEditing = draft.id != 0L

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) {
                            "Edit Invoice #${draft.invoiceNumber}"
                        } else {
                            "New CCTV Sale Invoice"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = onSaveInvoice,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("editor_top_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save & Preview", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("invoice_editor_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Validation banner if any
            if (draft.validationError != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = draft.validationError,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // 1. Invoice Details Block (Invoice No, Date, Time, PO Date)
            item {
                EditorSectionCard(title = "1. Invoice Details") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = draft.invoiceNumber,
                            onValueChange = {
                                onUpdateHeader(it, null, null, null, null, null, null, null, null, null, null, null)
                            },
                            label = { Text("Invoice No.") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_invoice_number_input")
                        )
                        OutlinedTextField(
                            value = draft.invoiceDate,
                            onValueChange = {
                                onUpdateHeader(null, it, null, null, null, null, null, null, null, null, null, null)
                            },
                            label = { Text("Date (DD-MM-YYYY)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("editor_invoice_date_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = draft.invoiceTime,
                            onValueChange = {
                                onUpdateHeader(null, null, it, null, null, null, null, null, null, null, null, null)
                            },
                            label = { Text("Time") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = draft.poDate,
                            onValueChange = {
                                onUpdateHeader(null, null, null, it, null, null, null, null, null, null, null, null)
                            },
                            label = { Text("PO Date") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                }
            }

            // 2. Bill To / Client Details Section
            item {
                EditorSectionCard(
                    title = "2. Bill To (Customer / Firm)",
                    action = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (draft.clientName.isNotBlank()) {
                                TextButton(
                                    onClick = onSaveClientToDirectory,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("save_client_to_directory_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save Client", fontSize = 12.sp)
                                }
                            }
                            if (clients.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { showClientPicker = true },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("pick_saved_client_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PersonSearch,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Directory (${clients.size})", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                ) {
                    if (clients.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Quick Reuse Saved Client:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                clients.take(4).forEach { savedClient ->
                                    val isSelectedClient = draft.clientId == savedClient.id ||
                                        draft.clientName.equals(savedClient.name, ignoreCase = true)
                                    FilterChip(
                                        selected = isSelectedClient,
                                        onClick = { onSelectClient(savedClient) },
                                        label = {
                                            Text(
                                                text = savedClient.name,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("quick_client_chip_${savedClient.id}")
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = draft.clientName,
                        onValueChange = {
                            onUpdateHeader(null, null, null, null, it, null, null, null, null, null, null, null)
                        },
                        label = { Text("Client / Firm Name * (e.g. HEMA DIDI GARMENTS)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_client_name_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = draft.clientPhone,
                            onValueChange = {
                                onUpdateHeader(null, null, null, null, null, null, it, null, null, null, null, null)
                            },
                            label = { Text("Phone (Optional)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = draft.clientGstin,
                            onValueChange = {
                                onUpdateHeader(null, null, null, null, null, null, null, it, null, null, null, null)
                            },
                            label = { Text("Client GSTIN (Optional)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = draft.clientAddress,
                        onValueChange = {
                            onUpdateHeader(null, null, null, null, null, it, null, null, null, null, null, null)
                        },
                        label = { Text("Address (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 3. Description of Goods / CCTV Equipment & Installation Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "3. CCTV Goods & Installation",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${draft.items.size} lines • ${draft.totalQuantity} total units",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showCatalogPicker = true },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("open_catalog_picker_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CCTV Catalog", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onAddEmptyItem,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("add_custom_line_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Custom", fontSize = 12.sp)
                        }
                    }
                }
            }

            // Line Item Editor Cards
            itemsIndexed(draft.items, key = { _, item -> item.uid }) { index, item ->
                LineItemEditorCard(
                    index = index + 1,
                    item = item,
                    canRemove = draft.items.size > 1,
                    onUpdate = { desc, warranty, hsn, qty, price ->
                        onUpdateLineItem(item.uid, desc, warranty, hsn, qty, price)
                    },
                    onStepQty = { delta -> onStepQuantity(item.uid, delta) },
                    onRemove = { onRemoveLineItem(item.uid) }
                )
            }

            // 4. GST Toggle, Advance Received & Live Totals Summary
            item {
                EditorSectionCard(title = "4. Tax (GST), Advance & Totals") {
                    // Optional GST Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Include GST (CGST + SGST)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (draft.gstEnabled) {
                                    "Splitting ${draft.gstRate}% into CGST & SGST"
                                } else {
                                    "Off — exact flat-total Sale Invoice layout"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = draft.gstEnabled,
                            onCheckedChange = {
                                onUpdateHeader(null, null, null, null, null, null, null, null, it, null, null, null)
                            },
                            modifier = Modifier.testTag("editor_gst_switch")
                        )
                    }

                    AnimatedVisibility(visible = draft.gstEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("5", "12", "18", "28").forEach { preset ->
                                    FilterChip(
                                        selected = draft.gstRateText == preset,
                                        onClick = {
                                            onUpdateHeader(null, null, null, null, null, null, null, null, null, preset, null, null)
                                        },
                                        label = { Text("$preset% GST") }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = draft.gstRateText,
                                onValueChange = {
                                    onUpdateHeader(null, null, null, null, null, null, null, null, null, it, null, null)
                                },
                                label = { Text("Custom Total GST %") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Received / Advance Input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = draft.receivedAmountText,
                            onValueChange = {
                                onUpdateHeader(null, null, null, null, null, null, null, null, null, null, it, null)
                            },
                            label = { Text("Received / Advance Amount (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_received_amount_input")
                        )
                        OutlinedButton(
                            onClick = {
                                val fullStr = if (draft.totalAmount % 1.0 == 0.0) {
                                    draft.totalAmount.toLong().toString()
                                } else {
                                    String.format(java.util.Locale.US, "%.2f", draft.totalAmount)
                                }
                                onUpdateHeader(null, null, null, null, null, null, null, null, null, null, fullStr, null)
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Full Paid", fontSize = 12.sp)
                        }
                    }

                    // Live Totals Breakdown Card
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SummaryLine("Sub Total (${draft.totalQuantity} qty)", CurrencyFormatter.formatRupees(draft.subTotal))
                            if (draft.gstEnabled) {
                                val half = draft.gstRate / 2.0
                                SummaryLine("CGST ($half%)", CurrencyFormatter.formatRupees(draft.cgstAmount))
                                SummaryLine("SGST ($half%)", CurrencyFormatter.formatRupees(draft.sgstAmount))
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            SummaryLine(
                                label = "Grand Total",
                                value = CurrencyFormatter.formatRupees(draft.totalAmount),
                                bold = true
                            )
                            SummaryLine(
                                label = "Received",
                                value = CurrencyFormatter.formatRupees(draft.receivedAmount)
                            )
                            SummaryLine(
                                label = "Balance Due",
                                value = CurrencyFormatter.formatRupees(draft.balanceAmount),
                                bold = true
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "In Words: ${IndianRupeeWords.toWords(draft.totalAmount)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Bottom Primary Save Button
            item {
                Button(
                    onClick = onSaveInvoice,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("editor_bottom_save_button")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Save & View Sale Invoice",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }

    // Saved Clients Picker Bottom Sheet
    if (showClientPicker) {
        var clientSearchQuery by remember { mutableStateOf("") }
        val filteredClients = remember(clients, clientSearchQuery) {
            val q = clientSearchQuery.trim().lowercase()
            if (q.isEmpty()) {
                clients
            } else {
                clients.filter {
                    it.name.lowercase().contains(q) ||
                        it.phone.lowercase().contains(q) ||
                        it.address.lowercase().contains(q) ||
                        it.gstin.lowercase().contains(q)
                }
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showClientPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Select Saved Client from Directory",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = clientSearchQuery,
                    onValueChange = { clientSearchQuery = it },
                    placeholder = { Text("Search client by name, phone, address, or GSTIN...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_picker_search_input")
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredClients, key = { it.id }) { client ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectClient(client)
                                    showClientPicker = false
                                }
                                .testTag("client_picker_item_${client.id}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = client.name,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                val subDetails = listOf(client.phone, client.address, client.gstin)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • ")
                                if (subDetails.isNotBlank()) {
                                    Text(
                                        text = subDetails,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Preloaded CCTV Catalog Quick-Add Bottom Sheet
    if (showCatalogPicker) {
        ModalBottomSheet(
            onDismissRequest = { showCatalogPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            CatalogQuickPickerSheet(
                catalogItems = catalogItems,
                onSelectItem = { item ->
                    onAddCatalogItem(item)
                },
                onDone = { showCatalogPicker = false }
            )
        }
    }
}

@Composable
private fun EditorSectionCard(
    title: String,
    action: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                action?.invoke()
            }
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LineItemEditorCard(
    index: Int,
    item: DraftLineItem,
    canRemove: Boolean,
    onUpdate: (
        description: String?,
        warrantyNote: String?,
        hsnSac: String?,
        quantityText: String?,
        unitPriceText: String?
    ) -> Unit,
    onStepQty: (Int) -> Unit,
    onRemove: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$index",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMono
                            )
                        }
                    }
                    Text(
                        text = "Amount: ${CurrencyFormatter.formatRupees(item.amount)}",
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (canRemove) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Remove Line Item",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = item.description,
                onValueChange = { onUpdate(it, null, null, null, null) },
                label = { Text("Description of Goods (e.g. SA VISION 5MP IP DOM)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = item.warrantyNote,
                onValueChange = { onUpdate(null, it, null, null, null) },
                label = { Text("Warranty / Guarantee Sub-line (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Quick Warranty Preset Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val presets = listOf(
                    "(2 YEAR GUARANTEE ONLY INTERNAL ISSUE)",
                    "(2 YEAR GUARANTEE)",
                    "(GURANTY -1-YEAR)",
                    "No Warranty"
                )
                presets.forEach { preset ->
                    val targetVal = if (preset == "No Warranty") "" else preset
                    Surface(
                        color = if (item.warrantyNote == targetVal) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.clickable {
                            onUpdate(null, targetVal, null, null, null)
                        }
                    ) {
                        Text(
                            text = if (preset == "No Warranty") "Clear Warranty" else preset.removePrefix("(").removeSuffix(")"),
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Quantity with +/- buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1.1f)
                ) {
                    IconButton(
                        onClick = { onStepQty(-1) },
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(8.dp)
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Decrease quantity",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    OutlinedTextField(
                        value = item.quantityText,
                        onValueChange = { onUpdate(null, null, null, it, null) },
                        label = { Text("Qty") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    )
                    IconButton(
                        onClick = { onStepQty(1) },
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(8.dp)
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase quantity",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = item.unitPriceText,
                    onValueChange = { onUpdate(null, null, null, null, it) },
                    label = { Text("Price/Unit (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = item.hsnSac,
                    onValueChange = { onUpdate(null, null, it, null, null) },
                    label = { Text("HSN/SAC") },
                    singleLine = true,
                    modifier = Modifier.weight(0.75f)
                )
            }
        }
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontSize = if (bold) 14.sp else 13.sp
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CatalogQuickPickerSheet(
    catalogItems: List<CatalogItemEntity>,
    onSelectItem: (CatalogItemEntity) -> Unit,
    onDone: () -> Unit
) {
    val categories = remember(catalogItems) {
        listOf("All") + catalogItems.map { it.category }.distinct()
    }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(catalogItems, selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        catalogItems.filter { item ->
            val catMatch = selectedCategory == "All" || item.category == selectedCategory
            val qMatch = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.warrantyNote.lowercase().contains(q) ||
                item.hsnSac.lowercase().contains(q)
            catMatch && qMatch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Select CCTV Catalog Items",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap any item to add it with its warranty note",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onDone,
                modifier = Modifier.testTag("catalog_picker_done_button")
            ) {
                Text("Done")
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search camera, DVR, PoE, cable, or warranty...") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("catalog_picker_search_input")
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat, fontSize = 12.sp) }
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            items(filtered, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectItem(item) }
                        .testTag("catalog_picker_item_${item.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = item.name,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = if (item.warrantyNote.isNotBlank()) {
                                    "Warranty: ${item.warrantyNote}"
                                } else {
                                    "Category: ${item.category}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = CurrencyFormatter.formatRupees(item.unitPrice),
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "+ Add (${item.unitName})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

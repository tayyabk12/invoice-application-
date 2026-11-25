package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BusinessProfileEntity
import com.example.data.InvoiceWithItems
import com.example.data.PaymentStatus
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.theme.AmberPartial
import com.example.ui.theme.CrimsonUnpaid
import com.example.ui.theme.EmeraldPaid
import com.example.ui.theme.IndigoHeaderBand
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.IndigoPrimaryDark
import com.example.ui.theme.IndigoSoftSurface
import com.example.ui.theme.JetBrainsMono
import com.example.util.CurrencyFormatter
import com.example.viewmodel.DashboardFilterState
import com.example.viewmodel.DashboardStats
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InvoicesDashboardScreen(
    profile: BusinessProfileEntity,
    stats: DashboardStats,
    filterState: DashboardFilterState,
    invoices: List<InvoiceWithItems>,
    onSearchQueryChange: (String) -> Unit,
    onStatusFilterChange: (PaymentStatus?) -> Unit,
    onOpenInvoice: (Long) -> Unit,
    onCreateInvoice: () -> Unit,
    onEditInvoice: (Long) -> Unit,
    onDuplicateInvoice: (Long) -> Unit,
    onSharePdf: (InvoiceWithItems) -> Unit,
    onRecordPayment: (InvoiceWithItems) -> Unit,
    onOpenGeminiAi: () -> Unit = {},
    onOpenCatalog: () -> Unit = {},
    onOpenClients: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var paymentModalInvoice by remember { mutableStateOf<InvoiceWithItems?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("invoices_dashboard_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Classic Indigo CCTV Revenue Hero Banner with Collection Rate & Quick Actions
        item {
            HeroSummaryCard(
                companyName = profile.companyName,
                tagline = profile.tagline,
                gstin = profile.gstin,
                stats = stats,
                onCreateInvoice = onCreateInvoice,
                onOpenGeminiAi = onOpenGeminiAi,
                onOpenCatalog = onOpenCatalog,
                onOpenClients = onOpenClients
            )
        }

        // 2. Gemini AI CCTV Estimator Spotlight Strip
        item {
            GeminiEstimatorBannerCard(
                onOpenGeminiAi = onOpenGeminiAi
            )
        }

        // 3. Search Bar & Status Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = filterState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search invoice #, client name, or CCTV camera...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search invoices",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (filterState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("invoice_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = filterState.statusFilter == null,
                            onClick = { onStatusFilterChange(null) },
                            label = { Text("All Bills (${stats.invoiceCount})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("filter_chip_all")
                        )
                        PaymentStatus.entries.forEach { status ->
                            FilterChip(
                                selected = filterState.statusFilter == status,
                                onClick = {
                                    val next = if (filterState.statusFilter == status) null else status
                                    onStatusFilterChange(next)
                                },
                                label = { Text(status.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("filter_chip_${status.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // 4. Invoices List or Empty State
        if (invoices.isEmpty()) {
            item {
                EmptyInvoicesCard(
                    hasActiveFilter = filterState.searchQuery.isNotBlank() || filterState.statusFilter != null,
                    onClearFilter = {
                        onSearchQueryChange("")
                        onStatusFilterChange(null)
                    },
                    onCreateInvoice = onCreateInvoice,
                    onOpenGeminiAi = onOpenGeminiAi
                )
            }
        } else {
            items(invoices, key = { it.invoice.id }) { item ->
                InvoiceCard(
                    invoiceWithItems = item,
                    onClick = { onOpenInvoice(item.invoice.id) },
                    onEdit = { onEditInvoice(item.invoice.id) },
                    onDuplicate = { onDuplicateInvoice(item.invoice.id) },
                    onSharePdf = { onSharePdf(item) },
                    onRecordPayment = { paymentModalInvoice = item }
                )
            }
        }
    }

    paymentModalInvoice?.let { selected ->
        RecordPaymentDialog(
            invoiceWithItems = selected,
            onDismiss = { paymentModalInvoice = null },
            onConfirmReceivedAmount = { newReceived ->
                onRecordPayment(
                    selected.copy(
                        invoice = selected.invoice.copy(receivedAmount = newReceived)
                    )
                )
                paymentModalInvoice = null
            }
        )
    }
}

@Composable
private fun HeroSummaryCard(
    companyName: String,
    tagline: String,
    gstin: String,
    stats: DashboardStats,
    onCreateInvoice: () -> Unit,
    onOpenGeminiAi: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenClients: () -> Unit
) {
    val collectionRatio = if (stats.totalBilled > 0.01) {
        (stats.totalCollected / stats.totalBilled).toFloat().coerceIn(0f, 1f)
    } else {
        1f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = collectionRatio,
        animationSpec = tween(durationMillis = 500),
        label = "collection_progress"
    )
    val collectionPct = (collectionRatio * 100f).roundToInt()

    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_hero_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF232C7A),
                            IndigoPrimaryDark,
                            IndigoPrimary
                        )
                    )
                )
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_cctv_banner_1795588547899),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.16f)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = "CCTV Security",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = companyName,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (gstin.isNotBlank()) "$tagline • GSTIN: $gstin" else tagline,
                                color = Color.White.copy(alpha = 0.82f),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = onCreateInvoice,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = IndigoPrimaryDark
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("hero_new_invoice_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "New Bill",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp
                        )
                    }
                }

                // Revenue Metric Tiles Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.11f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HeroStatMetric(
                        label = "Total Billed",
                        value = CurrencyFormatter.formatRupees(stats.totalBilled),
                        highlightColor = Color.White
                    )
                    HeroStatMetric(
                        label = "Collected ($collectionPct%)",
                        value = CurrencyFormatter.formatRupees(stats.totalCollected),
                        highlightColor = Color(0xFF86EFAC)
                    )
                    HeroStatMetric(
                        label = "Pending Due",
                        value = CurrencyFormatter.formatRupees(stats.totalPending),
                        highlightColor = if (stats.totalPending > 0.01) Color(0xFFFCA5A5) else Color.White
                    )
                }

                // Collection Rate Progress Bar
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Payment Collection Health",
                            color = Color.White.copy(alpha = 0.82f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${stats.invoiceCount} Sale Invoice(s) • $collectionPct% Realized",
                            color = Color.White,
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        color = Color(0xFF4ADE80),
                        trackColor = Color.White.copy(alpha = 0.22f),
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                    )
                }

                // Quick Launch Pill Actions inside Hero Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroQuickActionPill(
                        icon = Icons.Default.AutoAwesome,
                        label = "AI Estimator",
                        onClick = onOpenGeminiAi,
                        modifier = Modifier.weight(1f)
                    )
                    HeroQuickActionPill(
                        icon = Icons.Default.Inventory2,
                        label = "CCTV Catalog",
                        onClick = onOpenCatalog,
                        modifier = Modifier.weight(1f)
                    )
                    HeroQuickActionPill(
                        icon = Icons.Default.Group,
                        label = "Clients",
                        onClick = onOpenClients,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroQuickActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = Color.White.copy(alpha = 0.15f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GeminiEstimatorBannerCard(
    onOpenGeminiAi: () -> Unit
) {
    Card(
        onClick = onOpenGeminiAi,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = IndigoSoftSurface.copy(alpha = 0.7f)
        ),
        border = BorderStroke(1.dp, IndigoHeaderBand.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_gemini_spotlight_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = IndigoPrimary,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Gemini AI",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "AI CCTV Site Quote & Storage Calculator",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Describe cameras, NVR & building floors — auto-builds Sale Invoice lines",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = IndigoPrimary,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "Launch AI",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroStatMetric(
    label: String,
    value: String,
    highlightColor: Color
) {
    Column {
        Text(
            text = label.uppercase(),
            color = Color.White.copy(alpha = 0.76f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            color = highlightColor,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun InvoiceCard(
    invoiceWithItems: InvoiceWithItems,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onSharePdf: () -> Unit,
    onRecordPayment: () -> Unit
) {
    val invoice = invoiceWithItems.invoice
    val itemsCount = invoiceWithItems.items.size
    val totalUnits = invoiceWithItems.totalQuantity
    val statusStripeColor = when (invoice.paymentStatus) {
        PaymentStatus.PAID -> EmeraldPaid
        PaymentStatus.PARTIAL -> AmberPartial
        PaymentStatus.UNPAID -> CrimsonUnpaid
    }
    val clientInitials = remember(invoice.clientName) {
        invoice.clientName
            .trim()
            .split("\\s+".toRegex())
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "CL" }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("invoice_card_${invoice.invoiceNumber}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Left Semantic Payment Status Accent Bar
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(statusStripeColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = clientInitials,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "INV #${invoice.invoiceNumber}",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                if (invoice.gstEnabled) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "GST ${invoice.gstRate.toInt()}%",
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = invoice.clientName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = "${invoice.invoiceDate} • ${invoice.invoiceTime} • $itemsCount lines ($totalUnits Nos)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        PaymentStatusBadge(status = invoice.paymentStatus)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = CurrencyFormatter.formatRupees(invoice.totalAmount),
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (invoice.balanceAmount > 0.01) {
                            Text(
                                text = "Due: ${CurrencyFormatter.formatRupees(invoice.balanceAmount)}",
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = EmeraldPaid,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Paid in Full",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmeraldPaid
                                )
                            }
                        }
                    }
                }

                // Quick equipment preview chips
                val previewSummary = remember(invoiceWithItems.items) {
                    invoiceWithItems.sortedItems.take(3).joinToString(" • ") {
                        "${it.description} (×${it.quantity})"
                    }
                }
                if (previewSummary.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = previewSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Quick Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = onRecordPayment,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("card_record_payment_${invoice.invoiceNumber}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Payments,
                                contentDescription = "Record Payment",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Payment", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }

                        TextButton(
                            onClick = onEdit,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("card_edit_${invoice.invoiceNumber}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Invoice",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }

                        IconButton(
                            onClick = onDuplicate,
                            modifier = Modifier.testTag("card_duplicate_${invoice.invoiceNumber}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Duplicate Invoice",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Button(
                        onClick = onSharePdf,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("card_share_pdf_${invoice.invoiceNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("A4 PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyInvoicesCard(
    hasActiveFilter: Boolean,
    onClearFilter: () -> Unit,
    onCreateInvoice: () -> Unit,
    onOpenGeminiAi: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = if (hasActiveFilter) "No matching Sale Invoices" else "No Sale Invoices created yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (hasActiveFilter) {
                    "Try clearing your search or status filter to view all CCTV bills."
                } else {
                    "Create a manual CCTV installation Sale Invoice or let Gemini AI build a complete camera & NVR package for you."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (hasActiveFilter) {
                OutlinedButton(onClick = onClearFilter) {
                    Text("Reset Filters")
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onOpenGeminiAi) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Quote")
                    }
                    Button(onClick = onCreateInvoice) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create Invoice")
                    }
                }
            }
        }
    }
}

@Composable
fun RecordPaymentDialog(
    invoiceWithItems: InvoiceWithItems,
    onDismiss: () -> Unit,
    onConfirmReceivedAmount: (Double) -> Unit
) {
    val inv = invoiceWithItems.invoice
    var receivedInput by remember(inv.receivedAmount) {
        mutableStateOf(
            if (inv.receivedAmount % 1.0 == 0.0) {
                inv.receivedAmount.toLong().toString()
            } else {
                String.format(Locale.US, "%.2f", inv.receivedAmount)
            }
        )
    }

    val parsedReceived = receivedInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val remainingBalance = (inv.totalAmount - parsedReceived).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Record Payment • Inv #${inv.invoiceNumber}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Client: ${inv.clientName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Invoice Amount:", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = CurrencyFormatter.formatRupees(inv.totalAmount),
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = receivedInput,
                    onValueChange = { receivedInput = it },
                    label = { Text("Total Amount Received (₹)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("record_payment_amount_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            receivedInput = if (inv.totalAmount % 1.0 == 0.0) {
                                inv.totalAmount.toLong().toString()
                            } else {
                                String.format(Locale.US, "%.2f", inv.totalAmount)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Mark Full Paid", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { receivedInput = "0" },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Mark Unpaid", fontSize = 12.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("New Balance Due:", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = CurrencyFormatter.formatRupees(remainingBalance),
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        color = if (remainingBalance <= 0.01) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmReceivedAmount(parsedReceived) },
                modifier = Modifier.testTag("confirm_record_payment_button")
            ) {
                Text("Save Payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

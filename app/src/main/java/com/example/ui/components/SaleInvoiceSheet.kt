package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BusinessProfileEntity
import com.example.data.InvoiceWithItems
import com.example.data.PaymentStatus
import com.example.ui.theme.AmberPartial
import com.example.ui.theme.AmberPartialBg
import com.example.ui.theme.CrimsonUnpaid
import com.example.ui.theme.CrimsonUnpaidBg
import com.example.ui.theme.EmeraldPaid
import com.example.ui.theme.EmeraldPaidBg
import com.example.ui.theme.IndigoHeaderBand
import com.example.ui.theme.JetBrainsMono
import com.example.util.CurrencyFormatter
import com.example.util.IndianRupeeWords
import com.example.util.UpiQrGenerator
import java.io.File

private val SheetInk = Color(0xFF141726)
private val SheetBorder = Color(0xFF7D839E)
private val SheetPaper = Color(0xFFFFFFFF)

@Composable
fun PaymentStatusBadge(
    status: PaymentStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (status) {
        PaymentStatus.PAID -> EmeraldPaidBg to EmeraldPaid
        PaymentStatus.PARTIAL -> AmberPartialBg to AmberPartial
        PaymentStatus.UNPAID -> CrimsonUnpaidBg to CrimsonUnpaid
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Text(
            text = status.label.uppercase(),
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * High-contrast paper Sale Invoice sheet replicating the exact visual structure
 * of the uploaded reference invoice.
 */
@Composable
fun SaleInvoiceSheet(
    invoiceWithItems: InvoiceWithItems,
    profile: BusinessProfileEntity,
    modifier: Modifier = Modifier
) {
    val invoice = invoiceWithItems.invoice
    val items = invoiceWithItems.sortedItems

    val qrBitmap = remember(
        profile.upiId,
        profile.companyName,
        invoice.balanceAmount,
        invoice.totalAmount,
        invoice.invoiceNumber
    ) {
        UpiQrGenerator.generateQrBitmap(
            upiId = profile.upiId,
            payeeName = profile.companyName,
            amount = invoice.balanceAmount.takeIf { it > 0.01 } ?: invoice.totalAmount,
            transactionNote = "Inv ${invoice.invoiceNumber}",
            sizePx = 280
        )
    }

    val logoBitmap = remember(profile.logoPath) {
        profile.logoPath?.let { path ->
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
        }
    }

    val signatureBitmap = remember(profile.signaturePath) {
        profile.signaturePath?.let { path ->
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
        }
    }

    Surface(
        color = SheetPaper,
        contentColor = SheetInk,
        shape = RoundedCornerShape(4.dp),
        tonalElevation = 2.dp,
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("sale_invoice_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            // Top Title: "Sale Invoice"
            Text(
                text = "Sale Invoice",
                color = SheetInk,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            )

            // Outer Border Box matching the printed sheet
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(BorderStroke(1.dp, SheetBorder))
            ) {
                // 1. Seller Header Block (Left: Logo Emblem, Right: Seller Name, Address, Phone, Email, GSTIN, State)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Emblem
                    if (logoBitmap != null) {
                        Image(
                            bitmap = logoBitmap.asImageBitmap(),
                            contentDescription = "Company Logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(54.dp)
                        )
                    } else {
                        DefaultCompanyMonogram(companyName = profile.companyName)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Right-aligned Company Info
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = profile.companyName.uppercase(),
                            color = SheetInk,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            textAlign = TextAlign.End
                        )
                        if (profile.addressLine.isNotBlank()) {
                            Text(
                                text = profile.addressLine,
                                color = SheetInk,
                                fontSize = 9.sp,
                                lineHeight = 12.sp,
                                textAlign = TextAlign.End
                            )
                        }
                        val contactLine = buildString {
                            if (profile.phone.isNotBlank()) append("Phone no.: ${profile.phone}")
                            if (profile.email.isNotBlank()) {
                                if (isNotEmpty()) append(" ")
                                append("Email: ${profile.email}")
                            }
                        }
                        if (contactLine.isNotBlank()) {
                            Text(
                                text = contactLine,
                                color = SheetInk,
                                fontSize = 8.5.sp,
                                lineHeight = 11.sp,
                                textAlign = TextAlign.End
                            )
                        }
                        val gstLine = buildString {
                            if (profile.gstin.isNotBlank()) append("GSTIN: ${profile.gstin}")
                            if (profile.stateName.isNotBlank()) {
                                if (isNotEmpty()) append(", ")
                                append("State: ${profile.stateName}")
                            }
                        }
                        if (gstLine.isNotBlank()) {
                            Text(
                                text = gstLine,
                                color = SheetInk,
                                fontSize = 8.5.sp,
                                lineHeight = 11.sp,
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = SheetBorder)

                // 2. "Bill To" and "Invoice Details" Indigo Band
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IndigoHeaderBand)
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bill To",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp
                    )
                    Text(
                        text = "Invoice Details",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = SheetBorder)

                // 3. Client Details (Left Half) | Invoice No., Date, Time, PO Date (Right Half)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = invoice.clientName.uppercase(),
                            color = SheetInk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp
                        )
                        if (invoice.clientAddress.isNotBlank()) {
                            Text(
                                text = invoice.clientAddress,
                                color = SheetInk,
                                fontSize = 8.5.sp,
                                lineHeight = 11.sp
                            )
                        }
                        if (invoice.clientPhone.isNotBlank()) {
                            Text(
                                text = "Phone: ${invoice.clientPhone}",
                                color = SheetInk,
                                fontSize = 8.5.sp
                            )
                        }
                        if (invoice.clientGstin.isNotBlank()) {
                            Text(
                                text = "GSTIN: ${invoice.clientGstin}",
                                color = SheetInk,
                                fontSize = 8.5.sp
                            )
                        }
                    }

                    VerticalDivider(thickness = 1.dp, color = SheetBorder)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "Invoice No.: ${invoice.invoiceNumber}",
                            color = SheetInk,
                            fontSize = 8.8.sp,
                            fontFamily = JetBrainsMono
                        )
                        Text(
                            text = "Date: ${invoice.invoiceDate}",
                            color = SheetInk,
                            fontSize = 8.8.sp
                        )
                        Text(
                            text = "Time: ${invoice.invoiceTime}",
                            color = SheetInk,
                            fontSize = 8.8.sp
                        )
                        Text(
                            text = "PO date: ${invoice.poDate.ifBlank { invoice.invoiceDate }}",
                            color = SheetInk,
                            fontSize = 8.8.sp
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = SheetBorder)

                // 4. Line Items Table Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IndigoHeaderBand)
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TableHeaderCell(text = "#", weight = 0.07f, align = TextAlign.Start)
                    VerticalDivider(thickness = 0.8.dp, color = SheetBorder)
                    TableHeaderCell(text = "DESCRIPTION OF GOODS", weight = 0.37f, align = TextAlign.Start)
                    VerticalDivider(thickness = 0.8.dp, color = SheetBorder)
                    TableHeaderCell(text = "HSN/ SAC", weight = 0.13f, align = TextAlign.Start)
                    VerticalDivider(thickness = 0.8.dp, color = SheetBorder)
                    TableHeaderCell(text = "Quantity", weight = 0.11f, align = TextAlign.End)
                    VerticalDivider(thickness = 0.8.dp, color = SheetBorder)
                    TableHeaderCell(text = "Price/ Unit", weight = 0.15f, align = TextAlign.End)
                    VerticalDivider(thickness = 0.8.dp, color = SheetBorder)
                    TableHeaderCell(text = "Amount", weight = 0.17f, align = TextAlign.End)
                }

                HorizontalDivider(thickness = 1.dp, color = SheetBorder)

                // 5. Line Item Rows
                items.forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(0.07f)
                                .padding(horizontal = 3.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${index + 1}",
                                color = SheetInk,
                                fontSize = 8.5.sp,
                                fontFamily = JetBrainsMono
                            )
                        }
                        VerticalDivider(thickness = 0.8.dp, color = SheetBorder)

                        Column(
                            modifier = Modifier
                                .weight(0.37f)
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = item.description.uppercase(),
                                color = SheetInk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.8.sp,
                                lineHeight = 11.sp
                            )
                            if (item.warrantyNote.isNotBlank()) {
                                Text(
                                    text = item.warrantyNote.uppercase(),
                                    color = SheetInk,
                                    fontSize = 7.8.sp,
                                    lineHeight = 10.sp
                                )
                            }
                        }
                        VerticalDivider(thickness = 0.8.dp, color = SheetBorder)

                        Box(
                            modifier = Modifier
                                .weight(0.13f)
                                .padding(horizontal = 3.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = item.hsnSac,
                                color = SheetInk,
                                fontSize = 8.2.sp,
                                fontFamily = JetBrainsMono
                            )
                        }
                        VerticalDivider(thickness = 0.8.dp, color = SheetBorder)

                        Box(
                            modifier = Modifier
                                .weight(0.11f)
                                .padding(horizontal = 3.dp, vertical = 4.dp),
                            contentAlignment = Alignment.TopEnd
                        ) {
                            Text(
                                text = "${item.quantity}",
                                color = SheetInk,
                                fontSize = 8.5.sp,
                                fontFamily = JetBrainsMono,
                                textAlign = TextAlign.End
                            )
                        }
                        VerticalDivider(thickness = 0.8.dp, color = SheetBorder)

                        Box(
                            modifier = Modifier
                                .weight(0.15f)
                                .padding(horizontal = 3.dp, vertical = 4.dp),
                            contentAlignment = Alignment.TopEnd
                        ) {
                            Text(
                                text = CurrencyFormatter.formatRupees(item.unitPrice),
                                color = SheetInk,
                                fontSize = 8.2.sp,
                                fontFamily = JetBrainsMono,
                                textAlign = TextAlign.End
                            )
                        }
                        VerticalDivider(thickness = 0.8.dp, color = SheetBorder)

                        Box(
                            modifier = Modifier
                                .weight(0.17f)
                                .padding(horizontal = 3.dp, vertical = 4.dp),
                            contentAlignment = Alignment.TopEnd
                        ) {
                            Text(
                                text = CurrencyFormatter.formatRupees(item.amount),
                                color = SheetInk,
                                fontSize = 8.2.sp,
                                fontFamily = JetBrainsMono,
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = SheetBorder)

                // 6. Table Total Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(0.07f))
                    VerticalDivider(thickness = 0.8.dp, color = SheetBorder)
                    Box(
                        modifier = Modifier
                            .weight(0.37f)
                            .padding(horizontal = 4.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Total",
                            color = SheetInk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                    }
                    VerticalDivider(thickness = 0.8.dp, color = SheetBorder)
                    Box(modifier = Modifier.weight(0.13f))
                    VerticalDivider(thickness = 0.8.dp, color = SheetBorder)
                    Box(
                        modifier = Modifier
                            .weight(0.11f)
                            .padding(horizontal = 3.dp, vertical = 3.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = "${invoiceWithItems.totalQuantity}",
                            color = SheetInk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.8.sp,
                            fontFamily = JetBrainsMono
                        )
                    }
                    VerticalDivider(thickness = 0.8.dp, color = SheetBorder)
                    Box(modifier = Modifier.weight(0.15f))
                    VerticalDivider(thickness = 0.8.dp, color = SheetBorder)
                    Box(
                        modifier = Modifier
                            .weight(0.17f)
                            .padding(horizontal = 3.dp, vertical = 3.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = CurrencyFormatter.formatRupees(invoice.subTotal),
                            color = SheetInk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            fontFamily = JetBrainsMono
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = SheetBorder)

                // 7. Amounts Block (Right Half) & Blank Space above Amount in Words (Left Half)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    VerticalDivider(thickness = 1.dp, color = SheetBorder)

                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(IndigoHeaderBand)
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Amounts",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        }
                        HorizontalDivider(thickness = 0.8.dp, color = SheetBorder)
                        AmountSummaryRow(
                            label = "Sub Total",
                            value = CurrencyFormatter.formatRupees(invoice.subTotal),
                            isBold = false
                        )
                        if (invoice.gstEnabled) {
                            val halfRate = invoice.gstRate / 2.0
                            val rateStr = if (halfRate % 1.0 == 0.0) {
                                halfRate.toInt().toString()
                            } else {
                                String.format(java.util.Locale.US, "%.1f", halfRate)
                            }
                            HorizontalDivider(thickness = 0.8.dp, color = SheetBorder)
                            AmountSummaryRow(
                                label = "CGST ($rateStr%)",
                                value = CurrencyFormatter.formatRupees(invoice.cgstAmount),
                                isBold = false
                            )
                            HorizontalDivider(thickness = 0.8.dp, color = SheetBorder)
                            AmountSummaryRow(
                                label = "SGST ($rateStr%)",
                                value = CurrencyFormatter.formatRupees(invoice.sgstAmount),
                                isBold = false
                            )
                        }
                        HorizontalDivider(thickness = 0.8.dp, color = SheetBorder)
                        AmountSummaryRow(
                            label = "Total",
                            value = CurrencyFormatter.formatRupees(invoice.totalAmount),
                            isBold = true
                        )
                        HorizontalDivider(thickness = 0.8.dp, color = SheetBorder)
                        AmountSummaryRow(
                            label = "Received",
                            value = CurrencyFormatter.formatRupees(invoice.receivedAmount),
                            isBold = false
                        )
                        HorizontalDivider(thickness = 0.8.dp, color = SheetBorder)
                        AmountSummaryRow(
                            label = "Balance",
                            value = CurrencyFormatter.formatRupees(invoice.balanceAmount),
                            isBold = false
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = SheetBorder)

                // 8. "Invoice Amount In Words" Block on Left Half
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(IndigoHeaderBand)
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Invoice Amount In Words",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                        HorizontalDivider(thickness = 0.8.dp, color = SheetBorder)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = IndianRupeeWords.toWords(invoice.totalAmount),
                                color = SheetInk,
                                fontSize = 8.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    VerticalDivider(thickness = 1.dp, color = SheetBorder)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = SheetBorder)

                // 9. Footer: Bank Details + UPI QR (Left Half) | Authorized Signatory + Stamp (Right Half)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    // Left Half: Bank Details + QR Code
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(IndigoHeaderBand)
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Bank Details",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        }
                        HorizontalDivider(thickness = 0.8.dp, color = SheetBorder)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (qrBitmap != null) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = "UPI Payment QR Code",
                                        modifier = Modifier
                                            .size(64.dp)
                                            .border(0.5.dp, SheetBorder)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Text(
                                        text = "UPI",
                                        color = SheetInk,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 7.sp
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFF4CAF50), RoundedCornerShape(2.dp))
                                            .padding(horizontal = 3.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "SCAN TO PAY",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 5.5.sp
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Name: ${profile.bankName}",
                                    color = SheetInk,
                                    fontSize = 8.sp,
                                    lineHeight = 10.sp
                                )
                                Text(
                                    text = "Account No.: ${profile.accountNumber}",
                                    color = SheetInk,
                                    fontSize = 8.sp,
                                    fontFamily = JetBrainsMono
                                )
                                Text(
                                    text = "IFSC code: ${profile.ifscCode}",
                                    color = SheetInk,
                                    fontSize = 8.sp,
                                    fontFamily = JetBrainsMono
                                )
                                Text(
                                    text = "Account Holder's Name: ${profile.accountHolderName}",
                                    color = SheetInk,
                                    fontSize = 8.sp,
                                    lineHeight = 10.sp
                                )
                            }
                        }
                    }

                    VerticalDivider(thickness = 1.dp, color = SheetBorder)

                    // Right Half: For: <Company Name>, Stamp & Authorized Signatory
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "For: ${profile.companyName.uppercase()}",
                            color = SheetInk,
                            fontSize = 8.5.sp,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        if (signatureBitmap != null) {
                            Image(
                                bitmap = signatureBitmap.asImageBitmap(),
                                contentDescription = "Authorized Signatory Stamp",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .width(105.dp)
                                    .height(48.dp)
                            )
                        } else {
                            DefaultSignatoryStamp(
                                companyName = profile.companyName,
                                addressLine = profile.addressLine
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Authorized Signatory",
                            color = SheetInk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.8.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TableHeaderCell(
    text: String,
    weight: Float,
    align: TextAlign
) {
    Box(
        modifier = Modifier
            .weight(weight)
            .padding(horizontal = 3.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            lineHeight = 10.sp,
            textAlign = align,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AmountSummaryRow(
    label: String,
    value: String,
    isBold: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = SheetInk,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            fontSize = 8.8.sp
        )
        Text(
            text = value,
            color = SheetInk,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            fontSize = 8.8.sp,
            fontFamily = JetBrainsMono
        )
    }
}

@Composable
private fun DefaultCompanyMonogram(companyName: String) {
    val initials = remember(companyName) {
        companyName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "SV" }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(2.dp)
    ) {
        Text(
            text = initials,
            color = SheetInk,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            fontSize = 24.sp,
            lineHeight = 24.sp
        )
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(3.dp)
                .background(IndigoHeaderBand)
        )
        Text(
            text = "SECURITY",
            color = SheetInk,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 7.5.sp,
            letterSpacing = 0.8.sp
        )
        Text(
            text = "-SYSTEMS-",
            color = SheetInk,
            fontWeight = FontWeight.SemiBold,
            fontSize = 6.sp
        )
    }
}

@Composable
private fun DefaultSignatoryStamp(
    companyName: String,
    addressLine: String
) {
    Box(
        modifier = Modifier
            .width(104.dp)
            .background(Color(0xFFB5BAC9), RoundedCornerShape(2.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = companyName.take(20).uppercase(),
                color = Color(0xFF1F2A60),
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 7.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = addressLine.take(20).uppercase(),
                color = Color(0xFF1F2A60),
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 6.2.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "SentinelSign",
                color = Color(0xFF161D42),
                fontFamily = FontFamily.Cursive,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.firebase.AiGeneratedCctvQuote
import com.example.firebase.GeminiAdvisorUiState
import com.example.firebase.GeminiQuoteUiState
import com.example.ui.theme.IndigoHeaderBand
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.JetBrainsMono
import com.example.util.CurrencyFormatter

private val QUICK_QUOTE_PRESETS = listOf(
    "4 Dome + 2 Bullet 5MP IP cameras for a 2-floor showroom with 8CH NVR, 2TB HDD, PoE switch & cabling",
    "8 Bullet 5MP IP outdoor cameras for warehouse perimeter with 16CH NVR, 4TB HDD, 2 Cat6 rolls & installation",
    "3 Dome 2.4MP HD cameras for retail shop with 4CH DVR, 1TB HDD, 4CH SMPS, 3+1 cable & BNC/DC connectors"
)

private val QUICK_ADVISOR_PRESETS = listOf(
    "How many days of recording will 6 x 5MP IP cameras store on a 2TB HDD at H.265?",
    "Suggest professional Indian CCTV invoice warranty terms excluding physical/lightning damage.",
    "When should I use PoE switch vs 12V SMPS power supply for an 8-camera building?"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeminiAiBottomSheet(
    quoteState: GeminiQuoteUiState,
    advisorState: GeminiAdvisorUiState,
    isInsideEditor: Boolean,
    onDismiss: () -> Unit,
    onGenerateQuote: (String) -> Unit,
    onApplyQuoteToInvoice: (AiGeneratedCctvQuote, Boolean) -> Unit,
    onAskAdvisor: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Quote Builder, 1 = Site & Storage Advisor
    var quotePrompt by remember {
        mutableStateOf(QUICK_QUOTE_PRESETS.first())
    }
    var advisorPrompt by remember {
        mutableStateOf(QUICK_ADVISOR_PRESETS.first())
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = IndigoPrimary.copy(alpha = 0.14f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Gemini AI",
                                tint = IndigoPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Gemini AI CCTV Estimator",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Powered by Firebase AI Logic (gemini-3.8-flash)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Gemini AI Assistant"
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = selectedMode == 0,
                    onClick = { selectedMode = 0 },
                    label = { Text("Smart Quote Generator") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.ReceiptLong,
                            contentDescription = "Quote Generator",
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.testTag("gemini_tab_quote")
                )
                FilterChip(
                    selected = selectedMode == 1,
                    onClick = { selectedMode = 1 },
                    label = { Text("Site & Storage Advisor") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.QuestionAnswer,
                            contentDescription = "Site Advisor",
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.testTag("gemini_tab_advisor")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedMode == 0) {
                Text(
                    text = "Quick Site Templates:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUICK_QUOTE_PRESETS.forEachIndexed { index, preset ->
                        AssistChip(
                            onClick = { quotePrompt = preset },
                            label = {
                                Text(
                                    text = when (index) {
                                        0 -> "6-Cam IP Showroom"
                                        1 -> "8-Cam Warehouse"
                                        else -> "3-Cam HD Retail"
                                    }
                                )
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = quotePrompt,
                    onValueChange = { quotePrompt = it },
                    label = { Text("Describe CCTV site requirement") },
                    placeholder = {
                        Text("e.g., 4 dome cameras, 2 outdoor bullet cameras, 8CH NVR, 2TB HDD, PoE switch...")
                    },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gemini_quote_prompt_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                val isGenerating = quoteState is GeminiQuoteUiState.Loading
                Button(
                    onClick = {
                        if (quotePrompt.isNotBlank() && !isGenerating) {
                            onGenerateQuote(quotePrompt.trim())
                        }
                    },
                    enabled = quotePrompt.isNotBlank() && !isGenerating,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IndigoPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("gemini_generate_quote_button")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Building Itemized CCTV Quote...")
                    } else {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Generate",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Generate CCTV Bill of Materials",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                when (quoteState) {
                    is GeminiQuoteUiState.Error -> {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = quoteState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    is GeminiQuoteUiState.Success -> {
                        val quote = quoteState.quote
                        val totalInr = quote.items.sumOf { it.amount }
                        Spacer(modifier = Modifier.height(16.dp))
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ),
                            border = BorderStroke(1.dp, IndigoHeaderBand.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "AI Recommended Package (${quote.items.size} items)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = IndigoPrimary
                                    )
                                    Text(
                                        text = CurrencyFormatter.formatRupees(totalInr),
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.ExtraBold,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IndigoPrimary
                                    )
                                }

                                Text(
                                    text = quote.projectSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                                )

                                HorizontalDivider()

                                quote.items.forEachIndexed { idx, line ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${idx + 1}. ${line.description}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (line.warrantyNote.isNotBlank()) {
                                                Text(
                                                    text = line.warrantyNote,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${line.quantity} x ₹${line.unitPriceText}",
                                                fontFamily = JetBrainsMono,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            Text(
                                                text = CurrencyFormatter.formatRupees(line.amount),
                                                fontFamily = JetBrainsMono,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                if (isInsideEditor) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                onApplyQuoteToInvoice(quote, false)
                                                onDismiss()
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AddCircle,
                                                contentDescription = "Append",
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Append Items")
                                        }
                                        Button(
                                            onClick = {
                                                onApplyQuoteToInvoice(quote, true)
                                                onDismiss()
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = IndigoPrimary
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "Replace",
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Replace Draft")
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            onApplyQuoteToInvoice(quote, true)
                                            onDismiss()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = IndigoPrimary
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("gemini_use_quote_in_invoice_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ReceiptLong,
                                            contentDescription = "Create Invoice",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Open in Sale Invoice Editor",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> Unit
                }
            } else {
                Text(
                    text = "Quick Questions:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUICK_ADVISOR_PRESETS.forEachIndexed { index, preset ->
                        AssistChip(
                            onClick = { advisorPrompt = preset },
                            label = {
                                Text(
                                    text = when (index) {
                                        0 -> "2TB HDD Storage Days"
                                        1 -> "Warranty Clause"
                                        else -> "PoE vs SMPS"
                                    }
                                )
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = advisorPrompt,
                    onValueChange = { advisorPrompt = it },
                    label = { Text("Ask CCTV engineering or warranty question") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gemini_advisor_prompt_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                val isAsking = advisorState is GeminiAdvisorUiState.Loading ||
                    advisorState is GeminiAdvisorUiState.Streaming
                Button(
                    onClick = {
                        if (advisorPrompt.isNotBlank() && !isAsking) {
                            onAskAdvisor(advisorPrompt.trim())
                        }
                    },
                    enabled = advisorPrompt.isNotBlank() && !isAsking,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IndigoPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("gemini_ask_advisor_button")
                ) {
                    if (isAsking) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Streaming Advice from Gemini...")
                    } else {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Ask Gemini",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Ask Gemini CCTV Advisor",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                when (advisorState) {
                    is GeminiAdvisorUiState.Error -> {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = advisorState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    is GeminiAdvisorUiState.Streaming -> {
                        Spacer(modifier = Modifier.height(14.dp))
                        AdvisorAnswerCard(text = advisorState.partialText)
                    }

                    is GeminiAdvisorUiState.Success -> {
                        Spacer(modifier = Modifier.height(14.dp))
                        AdvisorAnswerCard(text = advisorState.fullText)
                    }

                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun AdvisorAnswerCard(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(IndigoHeaderBand.copy(alpha = 0.14f))
            .padding(16.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

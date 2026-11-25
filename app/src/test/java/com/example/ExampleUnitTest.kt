package com.example

import com.example.util.CurrencyFormatter
import com.example.util.IndianRupeeWords
import com.example.viewmodel.DraftLineItem
import com.example.viewmodel.InvoiceDraftState
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun indianRupeeWords_matchesSampleInvoice() {
        assertEquals(
            "Sixteen Thousand One Hundred and Eighty Rupees only",
            IndianRupeeWords.toWords(16180.0)
        )
        assertEquals(
            "One Lakh Twenty Five Thousand Five Hundred Rupees only",
            IndianRupeeWords.toWords(125500.0)
        )
    }

    @Test
    fun currencyFormatter_formatsIndianGroupings() {
        assertEquals("₹ 16,180.00", CurrencyFormatter.formatRupees(16180.0))
        assertEquals("₹ 1,25,000.00", CurrencyFormatter.formatRupees(125000.0))
    }

    @Test
    fun invoiceDraft_calculatesGstAndBalanceCorrectly() {
        val draft = InvoiceDraftState(
            gstEnabled = true,
            gstRateText = "18",
            receivedAmountText = "1000",
            items = listOf(
                DraftLineItem(description = "5MP IP DOM", quantityText = "2", unitPriceText = "2200"),
                DraftLineItem(description = "INSTALLATION", quantityText = "1", unitPriceText = "600")
            )
        )
        assertEquals(5000.0, draft.subTotal, 0.01)
        assertEquals(450.0, draft.cgstAmount, 0.01)
        assertEquals(450.0, draft.sgstAmount, 0.01)
        assertEquals(5900.0, draft.totalAmount, 0.01)
        assertEquals(4900.0, draft.balanceAmount, 0.01)
    }
}

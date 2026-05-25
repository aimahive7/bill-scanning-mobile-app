package com.example.utils

import android.util.Log
import com.example.data.model.ScannedBill
import com.example.data.model.ScannedBillItem
import java.util.regex.Pattern

object OCRParser {
    private const val TAG = "OCRParser"

    fun parseRawText(rawText: String): ScannedBill {
        val lines = rawText.split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (lines.isEmpty()) {
            return ScannedBill(rawText = rawText)
        }

        val date = extractDate(rawText)
        val storeName = extractStoreName(lines)
        val totalAmount = extractTotal(rawText)
        val taxAmount = extractTax(rawText)

        val items = extractItems(lines)

        // If items are empty but we parsed a total, create a fallback item
        val finalItems = if (items.isEmpty() && totalAmount > 0) {
            listOf(ScannedBillItem("General Store Items", 1, totalAmount - taxAmount, taxAmount, totalAmount))
        } else {
            items
        }

        // Calculate a aggregated total and tax if not parsed
        val computedTotal = if (totalAmount > 0) totalAmount else finalItems.sumOf { it.total }
        val computedTax = if (taxAmount > 0) taxAmount else finalItems.sumOf { it.tax }

        return ScannedBill(
            date = date,
            storeName = storeName,
            items = finalItems,
            totalAmount = computedTotal,
            taxAmount = computedTax,
            rawText = rawText
        )
    }

    private fun extractDate(rawText: String): String {
        // Look for DD/MM/YYYY, DD-MM-YYYY, DD.MM.YYYY, YYYY/MM/DD, etc.
        val datePattern = Pattern.compile("\\b(\\d{1,2})[/. -](\\d{1,2})[/. -](\\d{2,4})\\b")
        val matcher = datePattern.matcher(rawText)
        if (matcher.find()) {
            return matcher.group(0) ?: ""
        }
        return ""
    }

    private fun extractStoreName(lines: List<String>): String {
        val storeKeywords = listOf(
            "SUPERMARKET", "RESTAURANT", "CAFE", "BAKERY", "PHARMACY", "MEDICAL",
            "MALL", "HYPERMARKET", "MART", "SQUARE", "RETAIL", "CLINIC", "DENTAL",
            "Sweets", "Foods", "STORE", "KIRANA", "BIZ", "CORNER", "GROCERY", "HOTEL",
            "CATERER", "SHREE", "ORGANIC", "INVOICE", "BILL"
        )

        // Exclude common receipt title standard headers
        val headersToExclude = listOf(
            "TAX INVOICE", "CASH MEMO", "ESTIMATE", "BILL", "RECEIPT", "INVOICE",
            "WELCOME", "DUPLICATE", "RETAIL INVOICE", "ORIGINAL"
        )

        // Scan the top 4 lines for an eligible store name
        for (i in 0 until minOf(lines.size, 4)) {
            val line = lines[i]
            val upper = line.uppercase()
            
            // Skip typical standard document type headers
            if (headersToExclude.any { upper == it }) continue
            
            // Check if contains any indicative keywords
            if (storeKeywords.any { upper.contains(it) }) {
                return line
            }
        }

        // Fallback: Pick first line that is long enough and doesn't look like a standard header
        for (i in 0 until minOf(lines.size, 3)) {
            val line = lines[i]
            if (line.length in 3..35 && !headersToExclude.any { line.uppercase().contains(it) }) {
                return line
            }
        }

        return "Scanned Receipt"
    }

    private fun extractTotal(rawText: String): Double {
        val totalKeywords = listOf(
            "grand\\s*total", "net\\s*payable", "total\\s*amount", "net\\s*amt",
            "amount\\s*paid", "bill\\s*total", "total", "gtotal", "net\\s*due",
            "total\\s*due", "grandtotal", "payable", "to pay"
        )

        for (keyword in totalKeywords) {
            val pattern = Pattern.compile("(?i)$keyword\\s*[:=]?\\s*(?:rs\\.?|rupees|INR|\\$|\\.|\\^)?\\s*([0-9,]+\\.\\d{2}|[0-9,]+)", Pattern.CASE_INSENSITIVE)
            val matcher = pattern.matcher(rawText)
            if (matcher.find()) {
                val valueStr = matcher.group(1)?.replace(",", "") ?: ""
                val value = valueStr.toDoubleOrNull()
                if (value != null && value > 0) {
                    return value
                }
            }
        }
        return 0.0
    }

    private fun extractTax(rawText: String): Double {
        val taxKeywords = listOf(
            "cgst", "sgst", "igst", "gst", "tax", "vat", "service\\s*tax", "tax\\s*amount", "sgst\\s*amt"
        )

        var totalTax = 0.0
        for (keyword in taxKeywords) {
            val pattern = Pattern.compile("(?i)$keyword\\s*(?:@\\s*\\d+%|\\d+%)?\\s*[:=]?\\s*(?:rs\\.?|rupees|INR|\\$|\\.)?\\s*([0-9,]+\\.\\d{2}|[0-9,]+)", Pattern.CASE_INSENSITIVE)
            val matcher = pattern.matcher(rawText)
            while (matcher.find()) {
                val valueStr = matcher.group(1)?.replace(",", "") ?: ""
                val value = valueStr.toDoubleOrNull()
                if (value != null) {
                    // Accumulating CGST + SGST etc. if multiples are found, but only add once per keyword match to avoid over-counting duplicates
                    totalTax += value
                    break // Usually only one rate per CGST/SGST line, proceed to next keyword
                }
            }
        }
        return totalTax
    }

    private fun extractItems(lines: List<String>): List<ScannedBillItem> {
        val items = mutableListOf<ScannedBillItem>()

        // Exclusion criteria for item lines
        val exclusionKeywords = listOf(
            "TOTAL", "SUBTOTAL", "GST", "TAX", "CGST", "SGST", "IGST", "VAT", "STORES",
            "MARKET", "FSSAI", "PAN NO", "GSTIN", "CIN", "TEL", "MOBILE", "PHONE",
            "ADDRESS", "CASHIER", "BALANCE", "CHANGE", "CASH", "CARD", "UPI", "PAYTM",
            "ROUND", "SAVED", "SAVINGS", "DISCOUNT", "OFFER", "RATE", "QTY", "PRICE",
            "AMOUNT", "ITEMS", "DUPLICATE", "ORIGINAL", "THANK", "WELCOME", "VISIT",
            "MERCHANT", "CUSTOMER", "DATE", "TIME", "INVOICE", "BILL", "MEMO", "ORDER",
            "RUPEES", "INR", "TABLE", "WAITER", "PAID"
        )

        for (line in lines) {
            val upperLine = line.uppercase()
            if (exclusionKeywords.any { upperLine.contains(it) }) continue

            // Let's filter out lines with details like phone numbers or long URLs
            if (line.contains("http") || line.contains(".com") || line.contains("www.")) continue

            // Match decimals at the end of the line which represents the item amount
            // Patterns:
            // 1. "Item Name Qty Price Total" -> e.g. "PANEER BUTTER MASALA 1 240.00 240.00" or "SOAP BAR 2 45.00 90.00"
            // 2. "Item Name Price" -> e.g. "CHICKEN BIRYANI 180.00"
            // 3. "Item Name Qty x Price" -> e.g. "MILK TONED 2 x 27.00 54.00" or "PEN 3 * 10 30"
            
            // Try parsing "Name Qty x Price Total"
            val qtyXPriceRegex = Pattern.compile("^(.*?)\\s+(\\d+)\\s*(?:x|\\*)\\s*([0-9.]+)\\s+([0-9.]+)$", Pattern.CASE_INSENSITIVE)
            val qtyXPriceMatcher = qtyXPriceRegex.matcher(line)
            if (qtyXPriceMatcher.find()) {
                val name = qtyXPriceMatcher.group(1)?.trim() ?: ""
                val qty = qtyXPriceMatcher.group(2)?.toIntOrNull() ?: 1
                val price = qtyXPriceMatcher.group(3)?.toDoubleOrNull() ?: 0.0
                val total = qtyXPriceMatcher.group(4)?.toDoubleOrNull() ?: (qty * price)
                if (name.length >= 2 && total > 0) {
                    items.add(ScannedBillItem(name, qty, price, 0.0, total))
                    continue
                }
            }

            // Try parsing "Name Qty Price Total"
            val qtyPriceTotalRegex = Pattern.compile("^(.*?)\\s+(\\d+)\\s+([0-9.]+)\\s+([0-9.]+)$")
            val qptMatcher = qtyPriceTotalRegex.matcher(line)
            if (qptMatcher.find()) {
                val name = qptMatcher.group(1)?.trim() ?: ""
                val qty = qptMatcher.group(2)?.toIntOrNull() ?: 1
                val price = qptMatcher.group(3)?.toDoubleOrNull() ?: 0.0
                val total = qptMatcher.group(4)?.toDoubleOrNull() ?: (qty * price)
                if (name.length >= 2 && total > 0) {
                    items.add(ScannedBillItem(name, qty, price, 0.0, total))
                    continue
                }
            }

            // Try parsing "Name Price" (implies qty = 1)
            val namePriceRegex = Pattern.compile("^(.*?)\\s+([0-9.]+)$")
            val npMatcher = namePriceRegex.matcher(line)
            if (npMatcher.find()) {
                val name = npMatcher.group(1)?.trim() ?: ""
                val total = npMatcher.group(2)?.toDoubleOrNull() ?: 0.0
                if (name.length >= 2 && total > 0) {
                    // Check if it looks like a barcode or date, if so, ignore
                    if (name.all { it.isDigit() }) continue
                    
                    items.add(ScannedBillItem(name, 1, total, 0.0, total))
                    continue
                }
            }
        }

        // De-duplicate items or trim if they contain strange characters
        return items.filter { it.name.length > 2 && it.total > 0 }
    }
}

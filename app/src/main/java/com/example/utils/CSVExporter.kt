package com.example.utils

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.model.BillEntity
import com.example.data.model.BillItemEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

object CSVExporter {

    fun generateCSVString(billItems: List<Pair<BillEntity, BillItemEntity>>): String {
        val sb = java.lang.StringBuilder()
        // Headers: Date, Item, Quantity, Price, Tax, Total
        sb.append("Date,Item,Quantity,Price,Tax,Total\n")
        for (pair in billItems) {
            val bill = pair.first
            val item = pair.second
            
            val date = escapeCsv(bill.date)
            val name = escapeCsv(item.name)
            val qty = item.quantity.toString()
            val price = String.format(Locale.US, "%.2f", item.price)
            val tax = String.format(Locale.US, "%.2f", item.tax)
            val total = String.format(Locale.US, "%.2f", item.total)
            
            sb.append("$date,$name,$qty,$price,$tax,$total\n")
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return if (clean.contains(",") || clean.contains("\n") || clean.contains("\"")) {
            "\"$clean\""
        } else {
            clean
        }
    }

    // Save CSV to Downloads folder and return Uri or file path
    fun saveCSVToDownloads(context: Context, csvContent: String, fileName: String): String? {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { output ->
                        output.write(csvContent.toByteArray())
                    }
                    return "Saved to Downloads: $fileName"
                }
            } else {
                @Suppress("DEPRECATION")
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadsDir.exists()) {
                    downloadsDir.mkdirs()
                }
                val file = File(downloadsDir, fileName)
                FileOutputStream(file).use { output ->
                    output.write(csvContent.toByteArray())
                }
                return "Saved to: " + file.absolutePath
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
        return null
    }

    // Get shareable Uri for sending the file via ACTION_SEND
    fun getShareableUri(context: Context, csvContent: String, fileName: String): Uri? {
        try {
            val cacheDir = context.cacheDir
            val csvFile = File(cacheDir, fileName)
            FileOutputStream(csvFile).use { output ->
                output.write(csvContent.toByteArray())
            }
            return FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                csvFile
            )
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }
}

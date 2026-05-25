package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.BillEntity
import com.example.data.model.BillItemEntity
import com.example.data.model.ScannedBillItem
import com.example.data.repository.BillRepository
import com.example.utils.CSVExporter
import com.example.utils.OCRParser
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class DraftBillState(
    val date: String = "",
    val storeName: String = "",
    val items: List<ScannedBillItem> = emptyList(),
    val totalAmount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val isProcessing: Boolean = false,
    val error: String? = null
)

class BillViewModel(private val repository: BillRepository) : ViewModel() {

    // List of saved bills
    val allBills: StateFlow<List<BillEntity>> = repository.allBills
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Tracks selected bill IDs for merging
    private val _selectedBillIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedBillIds: StateFlow<Set<Long>> = _selectedBillIds.asStateFlow()

    // Current newly-scanned preview bill (not yet saved)
    private val _draftBillState = MutableStateFlow(DraftBillState())
    val draftBillState: StateFlow<DraftBillState> = _draftBillState.asStateFlow()

    // Status/Action message for toast or display
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Viewing details of an existing bill
    private val _editingBill = MutableStateFlow<BillEntity?>(null)
    val editingBill: StateFlow<BillEntity?> = _editingBill.asStateFlow()

    private val _editingBillItems = MutableStateFlow<List<BillItemEntity>>(emptyList())
    val editingBillItems: StateFlow<List<BillItemEntity>> = _editingBillItems.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun toggleBillSelection(billId: Long) {
        _selectedBillIds.update { current ->
            if (current.contains(billId)) current - billId else current + billId
        }
    }

    fun clearSelection() {
        _selectedBillIds.value = emptySet()
    }

    fun selectAllSavedBills() {
        viewModelScope.launch {
            val allIds = allBills.value.map { it.id }.toSet()
            _selectedBillIds.value = allIds
        }
    }

    // Process picked invoice image via ML Kit
    fun processReceiptImage(context: Context, imageUri: Uri) {
        _draftBillState.value = DraftBillState(isProcessing = true)
        
        try {
            val inputImage = com.google.mlkit.vision.common.InputImage.fromFilePath(context, imageUri)
            val recognizer = com.google.mlkit.vision.text.TextRecognition.getClient(
                com.google.mlkit.vision.text.latin.TextRecognizerOptions.DEFAULT_OPTIONS
            )
            recognizer.process(inputImage)
                .addOnSuccessListener { visionText ->
                    val rawText = visionText.text
                    Log.d("Bill2CSV", "Raw recognized text: $rawText")
                    if (rawText.trim().isEmpty()) {
                        _draftBillState.value = DraftBillState(
                            isProcessing = false,
                            error = "No clear text could be detected from this bill. Please ensure good lighting and try again."
                        )
                    } else {
                        val parsedBill = OCRParser.parseRawText(rawText)
                        val formattedDate = parsedBill.date.ifEmpty { 
                            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                        }
                        _draftBillState.value = DraftBillState(
                            date = formattedDate,
                            storeName = parsedBill.storeName.ifEmpty { "New Invoice" },
                            items = parsedBill.items,
                            totalAmount = parsedBill.totalAmount,
                            taxAmount = parsedBill.taxAmount,
                            isProcessing = false
                        )
                    }
                }
                .addOnFailureListener { e ->
                    Log.e("Bill2CSV", "ML Kit extraction error", e)
                    _draftBillState.value = DraftBillState(
                        isProcessing = false,
                        error = "Failed to run OCR: ${e.localizedMessage ?: "Unknown error"}"
                    )
                }
        } catch (e: Exception) {
            Log.e("Bill2CSV", "Failed loading image for ML Kit", e)
            _draftBillState.value = DraftBillState(
                isProcessing = false,
                error = "Could not load image: ${e.localizedMessage}"
            )
        }
    }

    // Update Draft properties
    fun updateDraftStoreName(name: String) {
        _draftBillState.update { it.copy(storeName = name) }
    }

    fun updateDraftDate(date: String) {
        _draftBillState.update { it.copy(date = date) }
    }

    fun updateDraftItem(index: Int, name: String, qty: Int, price: Double, tax: Double) {
        _draftBillState.update { draft ->
            val updatedItems = draft.items.toMutableList()
            if (index in updatedItems.indices) {
                val totalLine = (qty * price) + tax
                updatedItems[index] = ScannedBillItem(name, qty, price, tax, totalLine)
                
                val newSub = updatedItems.sumOf { it.price * it.quantity }
                val newTax = updatedItems.sumOf { it.tax }
                val newTotal = newSub + newTax
                
                draft.copy(items = updatedItems, totalAmount = newTotal, taxAmount = newTax)
            } else draft
        }
    }

    fun deleteDraftItem(index: Int) {
        _draftBillState.update { draft ->
            val updatedItems = draft.items.toMutableList()
            if (index in updatedItems.indices) {
                updatedItems.removeAt(index)
                val newSub = updatedItems.sumOf { it.price * it.quantity }
                val newTax = updatedItems.sumOf { it.tax }
                val newTotal = newSub + newTax
                draft.copy(items = updatedItems, totalAmount = newTotal, taxAmount = newTax)
            } else draft
        }
    }

    fun addDraftItem() {
        _draftBillState.update { draft ->
            val updatedItems = draft.items.toMutableList()
            updatedItems.add(ScannedBillItem("New Item", 1, 0.0, 0.0, 0.0))
            draft.copy(items = updatedItems)
        }
    }

    fun saveDraftToDb(onCompleted: () -> Unit) {
        val draft = _draftBillState.value
        if (draft.items.isEmpty()) {
            _statusMessage.value = "Cannot save an empty bill."
            return
        }

        viewModelScope.launch {
            val billEntity = BillEntity(
                date = draft.date,
                storeName = draft.storeName,
                rawText = "",
                taxAmount = draft.taxAmount,
                totalAmount = draft.totalAmount
            )

            val itemEntities = draft.items.map {
                BillItemEntity(
                    billId = 0,
                    name = it.name,
                    quantity = it.quantity,
                    price = it.price,
                    tax = it.tax,
                    total = it.total
                )
            }

            val newId = repository.insertFullBill(billEntity, itemEntities)
            _statusMessage.value = "Receipt saved to history!"
            _draftBillState.value = DraftBillState() // Reset
            onCompleted()
        }
    }

    // Set custom sample values for visual testing
    fun populateSampleDraft() {
        val today = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
        _draftBillState.value = DraftBillState(
            date = today,
            storeName = "Aman Supermarket (GST Invoice)",
            items = listOf(
                ScannedBillItem("Basmati Rice (5kg)", 1, 450.0, 22.5, 472.5),
                ScannedBillItem("Fortune Sunflower Oil (1L)", 2, 135.0, 13.5, 283.5),
                ScannedBillItem("Tata Salt (1kg)", 1, 28.0, 0.0, 28.0),
                ScannedBillItem("Dettol Liquid Handwash", 1, 99.0, 17.8, 116.8)
            ),
            totalAmount = 900.8,
            taxAmount = 53.8,
            isProcessing = false
        )
    }

    // View & Edit saved bills
    fun loadSavedBillForEditing(bill: BillEntity) {
        _editingBill.value = bill
        viewModelScope.launch {
            val items = repository.getItemsForBillSync(bill.id)
            _editingBillItems.value = items
        }
    }

    fun updateEditingBillStore(name: String) {
        _editingBill.update { it?.copy(storeName = name) }
    }

    fun updateEditingBillDate(date: String) {
        _editingBill.update { it?.copy(date = date) }
    }

    fun updateEditingBillItem(index: Int, name: String, qty: Int, price: Double, tax: Double) {
        val currentItems = _editingBillItems.value.toMutableList()
        if (index in currentItems.indices) {
            val currentItem = currentItems[index]
            val totalLine = (qty * price) + tax
            currentItems[index] = currentItem.copy(name = name, quantity = qty, price = price, tax = tax, total = totalLine)
            _editingBillItems.value = currentItems
            
            // Recalculate bill summary
            val newSub = currentItems.sumOf { it.price * it.quantity }
            val newTax = currentItems.sumOf { it.tax }
            val newTotal = newSub + newTax
            _editingBill.update { it?.copy(totalAmount = newTotal, taxAmount = newTax) }
        }
    }

    fun addEditingBillItem() {
        val billId = _editingBill.value?.id ?: return
        val currentItems = _editingBillItems.value.toMutableList()
        currentItems.add(BillItemEntity(billId = billId, name = "New Item", quantity = 1, price = 0.0, tax = 0.0, total = 0.0))
        _editingBillItems.value = currentItems
    }

    fun deleteEditingBillItem(index: Int) {
        val currentItems = _editingBillItems.value.toMutableList()
        if (index in currentItems.indices) {
            currentItems.removeAt(index)
            _editingBillItems.value = currentItems
            
            val newSub = currentItems.sumOf { it.price * it.quantity }
            val newTax = currentItems.sumOf { it.tax }
            val newTotal = newSub + newTax
            _editingBill.update { it?.copy(totalAmount = newTotal, taxAmount = newTax) }
        }
    }

    fun saveEditingBill(onCompleted: () -> Unit) {
        val bill = _editingBill.value ?: return
        val items = _editingBillItems.value
        
        viewModelScope.launch {
            repository.updateFullBill(bill, items)
            _statusMessage.value = "Receipt updated successfully!"
            onCompleted()
        }
    }

    fun deleteSavedBill(bill: BillEntity, onCompleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteBill(bill)
            _selectedBillIds.update { it - bill.id }
            _statusMessage.value = "Receipt deleted."
            onCompleted()
        }
    }

    // Export selected bills to CSV
    fun exportBillsToCSV(context: Context, billList: List<BillEntity>) {
        if (billList.isEmpty()) {
            _statusMessage.value = "No receipts selected to export."
            return
        }

        viewModelScope.launch {
            val mergedPairs = mutableListOf<Pair<BillEntity, BillItemEntity>>()
            for (bill in billList) {
                val items = repository.getItemsForBillSync(bill.id)
                for (item in items) {
                    mergedPairs.add(Pair(bill, item))
                }
            }

            if (mergedPairs.isEmpty()) {
                _statusMessage.value = "The selected receipts do not contain any items."
                return@launch
            }

            val csvContent = CSVExporter.generateCSVString(mergedPairs)
            val formatStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val filename = "Bill2CSV_export_$formatStr.csv"
            
            val result = CSVExporter.saveCSVToDownloads(context, csvContent, filename)
            if (result != null) {
                _statusMessage.value = result
            } else {
                _statusMessage.value = "Failed to export CSV. Check storage permissions."
            }
        }
    }

    // Share selected bills as CSV
    fun shareBillsAsCSV(context: Context, billList: List<BillEntity>, onShareReady: (Uri, String) -> Unit) {
        if (billList.isEmpty()) {
            _statusMessage.value = "No bills selected to share."
            return
        }

        viewModelScope.launch {
            val mergedPairs = mutableListOf<Pair<BillEntity, BillItemEntity>>()
            for (bill in billList) {
                val items = repository.getItemsForBillSync(bill.id)
                for (item in items) {
                    mergedPairs.add(Pair(bill, item))
                }
            }

            if (mergedPairs.isEmpty()) {
                _statusMessage.value = "The selected receipts do not contain any items to share."
                return@launch
            }

            val csvContent = CSVExporter.generateCSVString(mergedPairs)
            val formatStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val filename = "Bill2CSV_share_$formatStr.csv"
            
            val shareableUri = CSVExporter.getShareableUri(context, csvContent, filename)
            if (shareableUri != null) {
                onShareReady(shareableUri, filename)
            } else {
                _statusMessage.value = "Failed to prepare sharing file."
            }
        }
    }
}

class BillViewModelFactory(private val repository: BillRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BillViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return BillViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

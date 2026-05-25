package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.BillViewModel
import com.example.ui.viewmodel.DraftBillState
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TablePreviewScreen(
    viewModel: BillViewModel,
    onNavigateBack: () -> Unit
) {
    val draftState by viewModel.draftBillState.collectAsState()
    val focusManager = LocalFocusManager.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Review & Edit Ledger", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Go Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (draftState.isProcessing) {
                // Beautiful interactive loading overlay
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.9f))
                        .clickable(enabled = false) {}, // Scrim
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        "AI Scanner Extracting OCR Data...",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Locating columns, rates, taxes, & dates...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }
            } else if (draftState.error != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = "Error Logo",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "OCR Extraction Hint",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        draftState.error ?: "Unknown error",
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = onNavigateBack,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Try Another Scan")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Document Header Details Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.ReceiptLong,
                                        contentDescription = "Invoice",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Receipt Metadata",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                OutlinedTextField(
                                    value = draftState.storeName,
                                    onValueChange = { viewModel.updateDraftStoreName(it) },
                                    label = { Text("Store/Vendor Name") },
                                    leadingIcon = { Icon(Icons.Default.Storefront, "Store") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("draft_store_input"),
                                    singleLine = true
                                )

                                OutlinedTextField(
                                    value = draftState.date,
                                    onValueChange = { viewModel.updateDraftDate(it) },
                                    label = { Text("Date (DD/MM/YYYY)") },
                                    leadingIcon = { Icon(Icons.Default.CalendarToday, "Calendar") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("draft_date_input"),
                                    singleLine = true
                                )
                            }
                        }
                    }

                    // Spread Sheet Title & Headers
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Extracted Items & Columns",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Button(
                                onClick = { viewModel.addDraftItem() },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                modifier = Modifier.testTag("add_row_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add Row")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Row")
                            }
                        }
                    }

                    // The Spreadsheet Table Headers
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Item / Description", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.8f), fontSize = 11.sp)
                            Text("Qty", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.6f), textAlign = TextAlign.Center, fontSize = 11.sp)
                            Text("Rate (₹)", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f), textAlign = TextAlign.Right, fontSize = 11.sp)
                            Text("Tax (₹)", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f), textAlign = TextAlign.Right, fontSize = 11.sp)
                            Text("Total (₹)", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Right, fontSize = 11.sp)
                            Spacer(modifier = Modifier.weight(0.4f)) // For delete button
                        }
                    }

                    // Item rows
                    if (draftState.items.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "No items on this bill. Click 'Add Row' to insert one manually.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(draftState.items) { index, item ->
                            SpreadsheetRow(
                                name = item.name,
                                quantity = item.quantity,
                                price = item.price,
                                tax = item.tax,
                                total = item.total,
                                onUpdate = { n, q, p, t ->
                                    viewModel.updateDraftItem(index, n, q, p, t)
                                },
                                onDelete = {
                                    viewModel.deleteDraftItem(index)
                                },
                                testTagPrefix = "item_${index}"
                            )
                        }
                    }

                    // Divider and Totals display
                    item {
                        HorizontalDivider(modifier = Modifier.padding(top = 16.dp))
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Subtotal:", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        String.format(Locale.US, "₹%.2f", draftState.totalAmount - draftState.taxAmount),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("GST/Tax Total:", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        String.format(Locale.US, "₹%.2f", draftState.taxAmount),
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Aggregate Total:",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        String.format(Locale.US, "₹%.2f", draftState.totalAmount),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Save action
                    item {
                        Button(
                            onClick = {
                                viewModel.saveDraftToDb {
                                    onNavigateBack()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("save_to_db_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = "Save Bill")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save & Add to Ledger", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                        Spacer(modifier = Modifier.height(64.dp)) // Extra padding
                    }
                }
            }
        }
    }
}

@Composable
fun SpreadsheetRow(
    name: String,
    quantity: Int,
    price: Double,
    tax: Double,
    total: Double,
    onUpdate: (String, Int, Double, Double) -> Unit,
    onDelete: () -> Unit,
    testTagPrefix: String
) {
    var rawName by remember(name) { mutableStateOf(name) }
    var rawQty by remember(quantity) { mutableStateOf(quantity.toString()) }
    var rawPrice by remember(price) { mutableStateOf(String.format(Locale.US, "%.2f", price)) }
    var rawTax by remember(tax) { mutableStateOf(String.format(Locale.US, "%.2f", tax)) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Description Name
        OutlinedTextField(
            value = rawName,
            onValueChange = {
                rawName = it
                onUpdate(rawName, rawQty.toIntOrNull() ?: 1, rawPrice.toDoubleOrNull() ?: 0.0, rawTax.toDoubleOrNull() ?: 0.0)
            },
            modifier = Modifier
                .weight(1.8f)
                .testTag("${testTagPrefix}_name"),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f)
            ),
            textStyle = LocalTextStyle.current.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium)
        )
        Spacer(modifier = Modifier.width(4.dp))

        // Quantity
        OutlinedTextField(
            value = rawQty,
            onValueChange = {
                rawQty = it
                onUpdate(rawName, rawQty.toIntOrNull() ?: 0, rawPrice.toDoubleOrNull() ?: 0.0, rawTax.toDoubleOrNull() ?: 0.0)
            },
            modifier = Modifier
                .weight(0.6f)
                .testTag("${testTagPrefix}_qty"),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f)
            ),
            textStyle = LocalTextStyle.current.copy(fontSize = 11.sp, textAlign = TextAlign.Center)
        )
        Spacer(modifier = Modifier.width(4.dp))

        // Price
        OutlinedTextField(
            value = rawPrice,
            onValueChange = {
                rawPrice = it
                onUpdate(rawName, rawQty.toIntOrNull() ?: 1, rawPrice.toDoubleOrNull() ?: 0.0, rawTax.toDoubleOrNull() ?: 0.0)
            },
            modifier = Modifier
                .weight(0.9f)
                .testTag("${testTagPrefix}_price"),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f)
            ),
            textStyle = LocalTextStyle.current.copy(fontSize = 11.sp, textAlign = TextAlign.Right)
        )
        Spacer(modifier = Modifier.width(4.dp))

        // Tax
        OutlinedTextField(
            value = rawTax,
            onValueChange = {
                rawTax = it
                onUpdate(rawName, rawQty.toIntOrNull() ?: 1, rawPrice.toDoubleOrNull() ?: 0.0, rawTax.toDoubleOrNull() ?: 0.0)
            },
            modifier = Modifier
                .weight(0.8f)
                .testTag("${testTagPrefix}_tax"),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f)
            ),
            textStyle = LocalTextStyle.current.copy(fontSize = 11.sp, textAlign = TextAlign.Right)
        )
        Spacer(modifier = Modifier.width(4.dp))

        // Line Total
        Box(
            modifier = Modifier
                .weight(1f)
                .height(38.dp)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(4.dp)
                )
                .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.02f)),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = String.format(Locale.US, "%.2f", total),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Right,
                modifier = Modifier.padding(end = 4.dp),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.width(2.dp))

        // Action: Delete row
        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .weight(0.4f)
                .size(24.dp)
                .testTag("${testTagPrefix}_delete")
        ) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Delete Row",
                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

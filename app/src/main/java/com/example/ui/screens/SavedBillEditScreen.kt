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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.BillViewModel
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedBillEditScreen(
    viewModel: BillViewModel,
    onNavigateBack: () -> Unit
) {
    val editingBill by viewModel.editingBill.collectAsState()
    val editingItems by viewModel.editingBillItems.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Saved Receipt", fontWeight = FontWeight.SemiBold) },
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
            val bill = editingBill
            if (bill == null) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("No billing details found.")
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Bill Metadata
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
                                        "Saved Receipt Details",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                OutlinedTextField(
                                    value = bill.storeName,
                                    onValueChange = { viewModel.updateEditingBillStore(it) },
                                    label = { Text("Store/Vendor Name") },
                                    leadingIcon = { Icon(Icons.Default.Storefront, "Store") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("saved_store_input"),
                                    singleLine = true
                                )

                                OutlinedTextField(
                                    value = bill.date,
                                    onValueChange = { viewModel.updateEditingBillDate(it) },
                                    label = { Text("Date (DD/MM/YYYY)") },
                                    leadingIcon = { Icon(Icons.Default.CalendarToday, "Calendar") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("saved_date_input"),
                                    singleLine = true
                                )
                            }
                        }
                    }

                    // Headers
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Receipt Columns",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Button(
                                onClick = { viewModel.addEditingBillItem() },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                modifier = Modifier.testTag("saved_add_row_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add Row")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Row")
                            }
                        }
                    }

                    // Spreadsheet headers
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
                            Spacer(modifier = Modifier.weight(0.4f))
                        }
                    }

                    // Items loops
                    itemsIndexed(editingItems) { index, item ->
                        SpreadsheetRow(
                            name = item.name,
                            quantity = item.quantity,
                            price = item.price,
                            tax = item.tax,
                            total = item.total,
                            onUpdate = { n, q, p, t ->
                                viewModel.updateEditingBillItem(index, n, q, p, t)
                            },
                            onDelete = {
                                viewModel.deleteEditingBillItem(index)
                            },
                            testTagPrefix = "saved_item_${index}"
                        )
                    }

                    item {
                        HorizontalDivider(modifier = Modifier.padding(top = 16.dp))
                    }

                    // Grand Totals display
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
                                        String.format(Locale.US, "₹%.2f", bill.totalAmount - bill.taxAmount),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("GST/Tax Total:", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        String.format(Locale.US, "₹%.2f", bill.taxAmount),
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
                                        String.format(Locale.US, "₹%.2f", bill.totalAmount),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Save Modifications Actions
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.deleteSavedBill(bill) {
                                        onNavigateBack()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("delete_saved_bill_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Bill")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delete Record", fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    viewModel.saveEditingBill {
                                        onNavigateBack()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1.5f)
                                    .height(52.dp)
                                    .testTag("update_saved_bill_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = "Update Bill")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Save Updates", fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(64.dp))
                    }
                }
            }
        }
    }
}

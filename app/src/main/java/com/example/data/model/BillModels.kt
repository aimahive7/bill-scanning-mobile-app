package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val storeName: String,
    val rawText: String,
    val taxAmount: Double,
    val totalAmount: Double,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bill_items",
    foreignKeys = [
        ForeignKey(
            entity = BillEntity::class,
            parentColumns = ["id"],
            childColumns = ["billId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["billId"])]
)
data class BillItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billId: Long,
    val name: String,
    val quantity: Int,
    val price: Double,
    val tax: Double,
    val total: Double
)

data class ScannedBill(
    val date: String = "",
    val storeName: String = "",
    val items: List<ScannedBillItem> = emptyList(),
    val totalAmount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val rawText: String = ""
)

data class ScannedBillItem(
    val name: String,
    val quantity: Int,
    val price: Double,
    val tax: Double,
    val total: Double
)

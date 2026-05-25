package com.example.data.local

import androidx.room.*
import com.example.data.model.BillEntity
import com.example.data.model.BillItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BillDao {
    @Query("SELECT * FROM bills ORDER BY timestamp DESC")
    fun getAllBills(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE id = :billId")
    suspend fun getBillById(billId: Long): BillEntity?

    @Query("SELECT * FROM bill_items WHERE billId = :billId")
    fun getItemsForBill(billId: Long): Flow<List<BillItemEntity>>

    @Query("SELECT * FROM bill_items WHERE billId = :billId")
    suspend fun getItemsForBillSync(billId: Long): List<BillItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: BillEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillItem(item: BillItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillItems(items: List<BillItemEntity>)

    @Update
    suspend fun updateBill(bill: BillEntity)

    @Update
    suspend fun updateBillItem(item: BillItemEntity)

    @Delete
    suspend fun deleteBill(bill: BillEntity)

    @Query("DELETE FROM bill_items WHERE billId = :billId")
    suspend fun deleteItemsForBill(billId: Long)

    @Transaction
    suspend fun insertFullBill(bill: BillEntity, items: List<BillItemEntity>): Long {
        val billId = insertBill(bill)
        val itemsWithId = items.map { it.copy(billId = billId) }
        insertBillItems(itemsWithId)
        return billId
    }

    @Transaction
    suspend fun updateFullBill(bill: BillEntity, items: List<BillItemEntity>) {
        updateBill(bill)
        deleteItemsForBill(bill.id)
        val itemsWithId = items.map { it.copy(billId = bill.id) }
        insertBillItems(itemsWithId)
    }
}

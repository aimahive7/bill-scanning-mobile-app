package com.example.data.repository

import com.example.data.local.BillDao
import com.example.data.model.BillEntity
import com.example.data.model.BillItemEntity
import kotlinx.coroutines.flow.Flow

class BillRepository(private val billDao: BillDao) {
    val allBills: Flow<List<BillEntity>> = billDao.getAllBills()

    fun getItemsForBill(billId: Long): Flow<List<BillItemEntity>> {
        return billDao.getItemsForBill(billId)
    }

    suspend fun getItemsForBillSync(billId: Long): List<BillItemEntity> {
        return billDao.getItemsForBillSync(billId)
    }

    suspend fun insertFullBill(bill: BillEntity, items: List<BillItemEntity>): Long {
        return billDao.insertFullBill(bill, items)
    }

    suspend fun updateFullBill(bill: BillEntity, items: List<BillItemEntity>) {
        billDao.updateFullBill(bill, items)
    }

    suspend fun deleteBill(bill: BillEntity) {
        billDao.deleteBill(bill)
    }
}

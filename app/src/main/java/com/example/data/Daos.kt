package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BusinessProfileDao {
    @Query("SELECT * FROM business_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<BusinessProfileEntity?>

    @Query("SELECT * FROM business_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileOnce(): BusinessProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: BusinessProfileEntity)
}

@Dao
interface ClientDao {
    @Query("SELECT * FROM clients ORDER BY lastUsedAt DESC, name ASC")
    fun observeAllClients(): Flow<List<ClientEntity>>

    @Query(
        """
        SELECT * FROM clients
        WHERE name LIKE '%' || :query || '%'
           OR phone LIKE '%' || :query || '%'
           OR address LIKE '%' || :query || '%'
           OR gstin LIKE '%' || :query || '%'
        ORDER BY lastUsedAt DESC, name ASC
        """
    )
    fun searchClients(query: String): Flow<List<ClientEntity>>

    @Query("SELECT * FROM clients WHERE id = :clientId LIMIT 1")
    suspend fun getClientById(clientId: Long): ClientEntity?

    @Query("SELECT * FROM clients WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findClientByName(name: String): ClientEntity?

    @Query("SELECT COUNT(*) FROM clients")
    suspend fun countClients(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClient(client: ClientEntity): Long

    @Update
    suspend fun updateClient(client: ClientEntity)

    @Query("UPDATE clients SET lastUsedAt = :timestamp WHERE id = :clientId")
    suspend fun touchClientUsed(clientId: Long, timestamp: Long = System.currentTimeMillis())

    @Delete
    suspend fun deleteClient(client: ClientEntity)

    @Query("DELETE FROM clients WHERE id = :clientId")
    suspend fun deleteClientById(clientId: Long)
}

@Dao
interface CatalogDao {
    @Query("SELECT * FROM catalog_items ORDER BY category ASC, name ASC")
    fun observeAllCatalogItems(): Flow<List<CatalogItemEntity>>

    @Query("SELECT COUNT(*) FROM catalog_items")
    suspend fun countCatalogItems(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCatalogItem(item: CatalogItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCatalogItems(items: List<CatalogItemEntity>)

    @Update
    suspend fun updateCatalogItem(item: CatalogItemEntity)

    @Delete
    suspend fun deleteCatalogItem(item: CatalogItemEntity)
}

@Dao
interface InvoiceDao {
    @Transaction
    @Query("SELECT * FROM invoices ORDER BY createdAt DESC, id DESC")
    fun observeAllInvoicesWithItems(): Flow<List<InvoiceWithItems>>

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :invoiceId LIMIT 1")
    fun observeInvoiceWithItems(invoiceId: Long): Flow<InvoiceWithItems?>

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :invoiceId LIMIT 1")
    suspend fun getInvoiceWithItemsOnce(invoiceId: Long): InvoiceWithItems?

    @Query("SELECT COUNT(*) FROM invoices")
    suspend fun countInvoices(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: InvoiceEntity): Long

    @Update
    suspend fun updateInvoice(invoice: InvoiceEntity)

    @Query("DELETE FROM invoices WHERE id = :invoiceId")
    suspend fun deleteInvoiceById(invoiceId: Long)

    @Query("DELETE FROM invoice_line_items WHERE invoiceId = :invoiceId")
    suspend fun deleteLineItemsForInvoice(invoiceId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLineItems(items: List<InvoiceLineItemEntity>)

    @Transaction
    suspend fun saveInvoiceWithItems(
        invoice: InvoiceEntity,
        items: List<InvoiceLineItemEntity>
    ): Long {
        val savedId = if (invoice.id == 0L) {
            insertInvoice(invoice)
        } else {
            updateInvoice(invoice)
            deleteLineItemsForInvoice(invoice.id)
            invoice.id
        }
        val mappedItems = items.mapIndexed { index, item ->
            item.copy(id = 0L, invoiceId = savedId, sortOrder = index)
        }
        insertLineItems(mappedItems)
        return savedId
    }
}

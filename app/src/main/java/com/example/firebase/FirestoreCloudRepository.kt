package com.example.firebase

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.data.BusinessProfileEntity
import com.example.data.CatalogItemEntity
import com.example.data.ClientEntity
import com.example.data.InvoiceWithItems
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType {
    CREATE, UPDATE, DELETE, LIST, GET, WRITE
}

fun handleFirestoreError(
    exception: Exception,
    operationType: OperationType,
    path: String?
) {
    val currentUser = FirebaseAuth.getInstance().currentUser
    val providerInfo = JSONArray().apply {
        currentUser?.providerData?.forEach { profile ->
            put(
                JSONObject().apply {
                    put("providerId", profile.providerId)
                    put("displayName", profile.displayName)
                    put("email", profile.email)
                    put("photoUrl", profile.photoUrl?.toString())
                }
            )
        }
    }

    val authInfo = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("displayName", currentUser?.displayName)
        put("emailVerified", currentUser?.isEmailVerified)
        put("isAnonymous", currentUser?.isAnonymous)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", providerInfo)
    }

    val errInfo = JSONObject().apply {
        put("error", exception.message ?: exception.toString())
        put("operationType", operationType.name.lowercase())
        put("path", path)
        put("authInfo", authInfo)
    }

    val jsonString = errInfo.toString()
    Log.e("FirestoreError", jsonString, exception)
}

@Keep
@IgnoreExtraProperties
data class CloudInvoiceDocument(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val localId: Long = 0L,
    val invoiceNumber: String = "",
    val invoiceDate: String = "",
    val invoiceTime: String = "",
    val poDate: String = "",
    val clientName: String = "",
    val clientAddress: String = "",
    val clientPhone: String = "",
    val clientGstin: String = "",
    val gstEnabled: Boolean = false,
    val gstRate: Double = 18.0,
    val subTotal: Double = 0.0,
    val cgstAmount: Double = 0.0,
    val sgstAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val receivedAmount: Double = 0.0,
    val balanceAmount: Double = 0.0,
    val notes: String = "",
    val itemsJson: String = "[]",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Cloud persistence repository backed by the provisioned named Firestore database
 * (`R.string.firestore_database_id`). All paths strictly adhere to `/users/{userId}/...`
 * matching `firestore.rules` and `firebase-blueprint.json`.
 */
class FirestoreCloudRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun observeCloudInvoices(userId: String): Flow<List<CloudInvoiceDocument>> {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/invoices"
        return db.collection("users")
            .document(userId)
            .collection("invoices")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CloudInvoiceDocument::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { e ->
                if (e is CancellationException && e.cause == null) throw e
                val unwrapped = (e.cause as? Exception) ?: (e as? Exception) ?: RuntimeException(e)
                handleFirestoreError(unwrapped, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun syncProfileToCloud(
        userId: String,
        profile: BusinessProfileEntity
    ): Result<Unit> {
        if (userId.isBlank()) return Result.failure(IllegalArgumentException("userId is blank"))
        val path = "users/$userId/profile/default"
        return try {
            val payload = mapOf(
                "ownerId" to userId,
                "companyName" to profile.companyName.take(200),
                "tagline" to profile.tagline.take(300),
                "phone" to profile.phone.take(60),
                "email" to profile.email.take(150),
                "address" to profile.addressLine.take(500),
                "gstin" to profile.gstin.take(40),
                "upiId" to profile.upiId.take(120),
                "upiPayeeName" to profile.accountHolderName.take(150),
                "termsAndConditions" to "50% ADVANCE PAYMENT. WARRANTY COVERS INTERNAL MANUFACTURING DEFECTS ONLY.",
                "nextInvoiceNumber" to profile.nextInvoiceNumber.coerceIn(1, 1000000),
                "defaultGstRate" to profile.defaultGstRate.coerceIn(0.0, 50.0),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(userId)
                .collection("profile")
                .document("default")
                .set(payload, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncClientToCloud(
        userId: String,
        client: ClientEntity
    ): Result<Unit> {
        if (userId.isBlank()) return Result.failure(IllegalArgumentException("userId is blank"))
        val docId = "client_${client.id.coerceAtLeast(1L)}"
        val path = "users/$userId/clients/$docId"
        return try {
            val payload = mapOf(
                "ownerId" to userId,
                "localId" to client.id,
                "name" to client.name.ifBlank { "CLIENT" }.take(200),
                "phone" to client.phone.take(60),
                "address" to client.address.take(500),
                "gstin" to client.gstin.take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(userId)
                .collection("clients")
                .document(docId)
                .set(payload, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudClient(
        userId: String,
        localClientId: Long
    ): Result<Unit> {
        if (userId.isBlank()) return Result.failure(IllegalArgumentException("userId is blank"))
        val docId = "client_${localClientId.coerceAtLeast(1L)}"
        val path = "users/$userId/clients/$docId"
        return try {
            db.collection("users")
                .document(userId)
                .collection("clients")
                .document(docId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncCatalogItemToCloud(
        userId: String,
        item: CatalogItemEntity
    ): Result<Unit> {
        if (userId.isBlank()) return Result.failure(IllegalArgumentException("userId is blank"))
        val docId = "catalog_${item.id.coerceAtLeast(1L)}"
        val path = "users/$userId/catalog/$docId"
        return try {
            val payload = mapOf(
                "ownerId" to userId,
                "localId" to item.id,
                "name" to item.name.ifBlank { "CCTV ITEM" }.take(250),
                "warrantyNote" to item.warrantyNote.take(250),
                "category" to item.category.take(80),
                "hsnSac" to item.hsnSac.take(40),
                "unitPrice" to item.unitPrice.coerceIn(0.0, 100000000.0),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(userId)
                .collection("catalog")
                .document(docId)
                .set(payload, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudCatalogItem(
        userId: String,
        localItemId: Long
    ): Result<Unit> {
        if (userId.isBlank()) return Result.failure(IllegalArgumentException("userId is blank"))
        val docId = "catalog_${localItemId.coerceAtLeast(1L)}"
        val path = "users/$userId/catalog/$docId"
        return try {
            db.collection("users")
                .document(userId)
                .collection("catalog")
                .document(docId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncInvoiceToCloud(
        userId: String,
        invoiceWithItems: InvoiceWithItems
    ): Result<Unit> {
        if (userId.isBlank()) return Result.failure(IllegalArgumentException("userId is blank"))
        val inv = invoiceWithItems.invoice
        val docId = "invoice_${inv.id.coerceAtLeast(1L)}"
        val path = "users/$userId/invoices/$docId"
        return try {
            val itemsArray = JSONArray().apply {
                invoiceWithItems.sortedItems.forEach { line ->
                    put(
                        JSONObject().apply {
                            put("description", line.description)
                            put("warrantyNote", line.warrantyNote)
                            put("hsnSac", line.hsnSac)
                            put("quantity", line.quantity)
                            put("unitPrice", line.unitPrice)
                            put("amount", line.amount)
                        }
                    )
                }
            }
            val payload = mapOf(
                "ownerId" to userId,
                "localId" to inv.id,
                "invoiceNumber" to inv.invoiceNumber.ifBlank { "1" }.take(60),
                "invoiceDate" to inv.invoiceDate.take(40),
                "invoiceTime" to inv.invoiceTime.take(40),
                "poDate" to inv.poDate.take(40),
                "clientName" to inv.clientName.ifBlank { "CLIENT" }.take(200),
                "clientAddress" to inv.clientAddress.take(500),
                "clientPhone" to inv.clientPhone.take(60),
                "clientGstin" to inv.clientGstin.take(40),
                "gstEnabled" to inv.gstEnabled,
                "gstRate" to inv.gstRate.coerceIn(0.0, 50.0),
                "subTotal" to inv.subTotal.coerceIn(0.0, 1000000000.0),
                "cgstAmount" to inv.cgstAmount.coerceIn(0.0, 1000000000.0),
                "sgstAmount" to inv.sgstAmount.coerceIn(0.0, 1000000000.0),
                "totalAmount" to inv.totalAmount.coerceIn(0.0, 1000000000.0),
                "receivedAmount" to inv.receivedAmount.coerceIn(0.0, 1000000000.0),
                "balanceAmount" to inv.balanceAmount.coerceIn(0.0, 1000000000.0),
                "notes" to inv.notes.take(2000),
                "itemsJson" to itemsArray.toString().take(50000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(userId)
                .collection("invoices")
                .document(docId)
                .set(payload, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudInvoice(
        userId: String,
        localInvoiceId: Long
    ): Result<Unit> {
        if (userId.isBlank()) return Result.failure(IllegalArgumentException("userId is blank"))
        val docId = "invoice_${localInvoiceId.coerceAtLeast(1L)}"
        val path = "users/$userId/invoices/$docId"
        return try {
            db.collection("users")
                .document(userId)
                .collection("invoices")
                .document(docId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncAllLocalDataToCloud(
        userId: String,
        profile: BusinessProfileEntity,
        clients: List<ClientEntity>,
        catalogItems: List<CatalogItemEntity>,
        invoices: List<InvoiceWithItems>
    ): Result<Int> {
        if (userId.isBlank()) return Result.failure(IllegalArgumentException("userId is blank"))
        var syncedCount = 0
        syncProfileToCloud(userId, profile).onSuccess { syncedCount++ }
        clients.forEach { client ->
            syncClientToCloud(userId, client).onSuccess { syncedCount++ }
        }
        catalogItems.forEach { item ->
            syncCatalogItemToCloud(userId, item).onSuccess { syncedCount++ }
        }
        invoices.forEach { inv ->
            syncInvoiceToCloud(userId, inv).onSuccess { syncedCount++ }.onFailure {
                return Result.failure(it)
            }
        }
        return Result.success(syncedCount)
    }
}

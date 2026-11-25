package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class InvoiceRepository(private val db: AppDatabase) {
    private val profileDao = db.businessProfileDao()
    private val clientDao = db.clientDao()
    private val catalogDao = db.catalogDao()
    private val invoiceDao = db.invoiceDao()
    private val seedMutex = Mutex()

    val businessProfile: Flow<BusinessProfileEntity?> = profileDao.observeProfile()
    val allClients: Flow<List<ClientEntity>> = clientDao.observeAllClients()
    val allCatalogItems: Flow<List<CatalogItemEntity>> = catalogDao.observeAllCatalogItems()
    val allInvoices: Flow<List<InvoiceWithItems>> = invoiceDao.observeAllInvoicesWithItems()

    fun observeInvoice(invoiceId: Long): Flow<InvoiceWithItems?> =
        invoiceDao.observeInvoiceWithItems(invoiceId)

    suspend fun getInvoiceOnce(invoiceId: Long): InvoiceWithItems? =
        invoiceDao.getInvoiceWithItemsOnce(invoiceId)

    suspend fun getProfileOnce(): BusinessProfileEntity =
        profileDao.getProfileOnce() ?: BusinessProfileEntity()

    suspend fun saveProfile(profile: BusinessProfileEntity) {
        profileDao.upsertProfile(profile.copy(id = 1))
    }

    fun searchClients(query: String): Flow<List<ClientEntity>> =
        clientDao.searchClients(query)

    suspend fun getClientById(clientId: Long): ClientEntity? =
        clientDao.getClientById(clientId)

    suspend fun saveClient(client: ClientEntity): Long {
        val now = System.currentTimeMillis()
        val normalized = client.copy(
            name = client.name.trim().uppercase(),
            phone = client.phone.trim(),
            address = client.address.trim(),
            gstin = client.gstin.trim().uppercase(),
            stateName = client.stateName.trim().ifEmpty { "09-Uttar Pradesh" },
            email = client.email.trim(),
            notes = client.notes.trim(),
            lastUsedAt = now
        )
        return if (normalized.id == 0L) {
            val existing = clientDao.findClientByName(normalized.name)
            if (existing != null) {
                val merged = existing.copy(
                    phone = normalized.phone.ifBlank { existing.phone },
                    address = normalized.address.ifBlank { existing.address },
                    gstin = normalized.gstin.ifBlank { existing.gstin },
                    stateName = normalized.stateName.ifBlank { existing.stateName },
                    email = normalized.email.ifBlank { existing.email },
                    notes = normalized.notes.ifBlank { existing.notes },
                    lastUsedAt = now
                )
                clientDao.updateClient(merged)
                existing.id
            } else {
                clientDao.insertClient(normalized)
            }
        } else {
            clientDao.updateClient(normalized)
            normalized.id
        }
    }

    suspend fun markClientUsed(clientId: Long) {
        clientDao.touchClientUsed(clientId, System.currentTimeMillis())
    }

    suspend fun deleteClient(client: ClientEntity) {
        clientDao.deleteClient(client)
    }

    suspend fun saveCatalogItem(item: CatalogItemEntity): Long {
        return if (item.id == 0L) {
            catalogDao.insertCatalogItem(item)
        } else {
            catalogDao.updateCatalogItem(item)
            item.id
        }
    }

    suspend fun deleteCatalogItem(item: CatalogItemEntity) {
        catalogDao.deleteCatalogItem(item)
    }

    suspend fun saveInvoice(
        invoice: InvoiceEntity,
        items: List<InvoiceLineItemEntity>,
        incrementCounterIfNew: Boolean = true
    ): Long {
        val isNew = invoice.id == 0L
        val savedId = invoiceDao.saveInvoiceWithItems(invoice, items)
        if (isNew && incrementCounterIfNew) {
            val currentProfile = getProfileOnce()
            val numericInvoice = invoice.invoiceNumber.filter { it.isDigit() }.toIntOrNull()
            val nextNum = if (numericInvoice != null && numericInvoice >= currentProfile.nextInvoiceNumber) {
                numericInvoice + 1
            } else {
                currentProfile.nextInvoiceNumber + 1
            }
            profileDao.upsertProfile(currentProfile.copy(nextInvoiceNumber = nextNum))
        }
        return savedId
    }

    suspend fun recordPayment(invoiceId: Long, newReceivedAmount: Double) {
        val existing = invoiceDao.getInvoiceWithItemsOnce(invoiceId) ?: return
        val clampedReceived = newReceivedAmount.coerceAtLeast(0.0)
        val newBalance = (existing.invoice.totalAmount - clampedReceived).coerceAtLeast(0.0)
        invoiceDao.updateInvoice(
            existing.invoice.copy(
                receivedAmount = clampedReceived,
                balanceAmount = newBalance
            )
        )
    }

    suspend fun deleteInvoice(invoiceId: Long) {
        invoiceDao.deleteInvoiceById(invoiceId)
    }

    suspend fun ensureSeedData() = seedMutex.withLock {
        if (profileDao.getProfileOnce() == null) {
            profileDao.upsertProfile(BusinessProfileEntity())
        }

        if (catalogDao.countCatalogItems() == 0) {
            val defaultCatalog = listOf(
                CatalogItemEntity(
                    name = "SA VISION 5MP IP DOM",
                    warrantyNote = "(2 YEAR GUARANTEE ONLY INTERNAL ISSUE)",
                    category = "Cameras",
                    hsnSac = "8525",
                    unitPrice = 2200.0,
                    unitName = "Nos"
                ),
                CatalogItemEntity(
                    name = "SA VISION 5 MP IP BULLET CAMERA",
                    warrantyNote = "(2 YEAR GUARANTEE ONLY INTERNAL ISSUE)",
                    category = "Cameras",
                    hsnSac = "8525",
                    unitPrice = 2200.0,
                    unitName = "Nos"
                ),
                CatalogItemEntity(
                    name = "CP PLUS 2.4MP FULL HD DOME CAMERA",
                    warrantyNote = "(2 YEAR WARRANTY ONLY INTERNAL ISSUE)",
                    category = "Cameras",
                    hsnSac = "8525",
                    unitPrice = 1450.0,
                    unitName = "Nos"
                ),
                CatalogItemEntity(
                    name = "HIKVISION 5MP COLORVU NIGHT BULLET",
                    warrantyNote = "(2 YEAR WARRANTY ONLY INTERNAL ISSUE)",
                    category = "Cameras",
                    hsnSac = "8525",
                    unitPrice = 2650.0,
                    unitName = "Nos"
                ),
                CatalogItemEntity(
                    name = "DVR CP PLUS 4CH",
                    warrantyNote = "(2 YEAR WARANTY ONLY INTERNAL ISSUE)",
                    category = "Recorders & PoE",
                    hsnSac = "8521",
                    unitPrice = 4200.0,
                    unitName = "Nos"
                ),
                CatalogItemEntity(
                    name = "NVR 8CH 4K ULTRA HD",
                    warrantyNote = "(2 YEAR WARRANTY ONLY INTERNAL ISSUE)",
                    category = "Recorders & PoE",
                    hsnSac = "8521",
                    unitPrice = 5800.0,
                    unitName = "Nos"
                ),
                CatalogItemEntity(
                    name = "POE 4CH MATRIX",
                    warrantyNote = "(2 YEAR GUARANTEE)",
                    category = "Recorders & PoE",
                    hsnSac = "8517",
                    unitPrice = 1500.0,
                    unitName = "Nos"
                ),
                CatalogItemEntity(
                    name = "POE 8CH GIGABIT SWITCH",
                    warrantyNote = "(2 YEAR GUARANTEE)",
                    category = "Recorders & PoE",
                    hsnSac = "8517",
                    unitPrice = 2400.0,
                    unitName = "Nos"
                ),
                CatalogItemEntity(
                    name = "500 GB HD",
                    warrantyNote = "(GURANTY -1-YEAR)",
                    category = "Storage",
                    hsnSac = "8471",
                    unitPrice = 2000.0,
                    unitName = "Nos"
                ),
                CatalogItemEntity(
                    name = "1 TB SURVEILLANCE HARD DISK",
                    warrantyNote = "(2 YEAR REPLACEMENT WARRANTY)",
                    category = "Storage",
                    hsnSac = "8471",
                    unitPrice = 3600.0,
                    unitName = "Nos"
                ),
                CatalogItemEntity(
                    name = "CAT 6 WIRE COPPER",
                    warrantyNote = "",
                    category = "Cables & Accessories",
                    hsnSac = "8544",
                    unitPrice = 25.0,
                    unitName = "Mtr"
                ),
                CatalogItemEntity(
                    name = "RJ45 CONNECTOR",
                    warrantyNote = "",
                    category = "Cables & Accessories",
                    hsnSac = "8536",
                    unitPrice = 10.0,
                    unitName = "Nos"
                ),
                CatalogItemEntity(
                    name = "JUNCTION BOX",
                    warrantyNote = "WEATHERPROOF PVC",
                    category = "Cables & Accessories",
                    hsnSac = "3925",
                    unitPrice = 50.0,
                    unitName = "Nos"
                ),
                CatalogItemEntity(
                    name = "INSTALLATION",
                    warrantyNote = "COMPLETE CAMERA MOUNTING & CABLING",
                    category = "Services",
                    hsnSac = "9954",
                    unitPrice = 300.0,
                    unitName = "Point"
                )
            )
            catalogDao.insertCatalogItems(defaultCatalog)
        }

        if (clientDao.countClients() == 0 && invoiceDao.countInvoices() == 0) {
            val hemaClientId = clientDao.insertClient(
                ClientEntity(
                    name = "HEMA DIDI GARMENTS",
                    phone = "9839120455",
                    address = "Main Market Road, Fatehgarh, UP",
                    gstin = ""
                )
            )
            val sharmaClientId = clientDao.insertClient(
                ClientEntity(
                    name = "SHARMA JEWELLERS & SONS",
                    phone = "9415223344",
                    address = "Station Road, Farrukhabad, UP",
                    gstin = "09AAJCS4812M1Z2"
                )
            )

            // Seed the exact reference invoice #641 so user can preview, edit, or share immediately
            val sampleItems641 = listOf(
                InvoiceLineItemEntity(
                    description = "SA VISION 5MP IP DOM",
                    warrantyNote = "(2 YEAR GUARANTEE ONLY INTERNAL ISSUE)",
                    hsnSac = "",
                    quantity = 2,
                    unitPrice = 2200.0,
                    amount = 4400.0
                ),
                InvoiceLineItemEntity(
                    description = "SA VISION 5 MP IP BULLET CAMERA",
                    warrantyNote = "(2 YEAR GUARANTEE ONLY INTERNAL ISSUE)",
                    hsnSac = "",
                    quantity = 1,
                    unitPrice = 2200.0,
                    amount = 2200.0
                ),
                InvoiceLineItemEntity(
                    description = "DVR CP PLUS 4CH",
                    warrantyNote = "(2 YEAR WARANTY ONLY INTERNAL ISSUE)",
                    hsnSac = "",
                    quantity = 1,
                    unitPrice = 4200.0,
                    amount = 4200.0
                ),
                InvoiceLineItemEntity(
                    description = "POE 4CH MATRIX",
                    warrantyNote = "(2 YEAR GUARANTEE)",
                    hsnSac = "",
                    quantity = 1,
                    unitPrice = 1500.0,
                    amount = 1500.0
                ),
                InvoiceLineItemEntity(
                    description = "500 GB HD",
                    warrantyNote = "(GURANTY -1-YEAR)",
                    hsnSac = "",
                    quantity = 1,
                    unitPrice = 2000.0,
                    amount = 2000.0
                ),
                InvoiceLineItemEntity(
                    description = "CAT 6 WIRE COPPER",
                    warrantyNote = "",
                    hsnSac = "",
                    quantity = 30,
                    unitPrice = 25.0,
                    amount = 750.0
                ),
                InvoiceLineItemEntity(
                    description = "RJ45 CONNECTOR",
                    warrantyNote = "",
                    hsnSac = "",
                    quantity = 8,
                    unitPrice = 10.0,
                    amount = 80.0
                ),
                InvoiceLineItemEntity(
                    description = "INSTALLATION",
                    warrantyNote = "",
                    hsnSac = "",
                    quantity = 3,
                    unitPrice = 300.0,
                    amount = 900.0
                ),
                InvoiceLineItemEntity(
                    description = "JUNCTION BOX",
                    warrantyNote = "",
                    hsnSac = "",
                    quantity = 3,
                    unitPrice = 50.0,
                    amount = 150.0
                )
            )

            invoiceDao.saveInvoiceWithItems(
                invoice = InvoiceEntity(
                    invoiceNumber = "641",
                    invoiceDate = "16-11-2026",
                    invoiceTime = "02:55 PM",
                    poDate = "16-11-2026",
                    clientId = hemaClientId,
                    clientName = "HEMA DIDI GARMENTS",
                    clientAddress = "Main Market Road, Fatehgarh, UP",
                    clientPhone = "9839120455",
                    gstEnabled = false,
                    gstRate = 18.0,
                    subTotal = 16180.0,
                    cgstAmount = 0.0,
                    sgstAmount = 0.0,
                    totalAmount = 16180.0,
                    receivedAmount = 0.0,
                    balanceAmount = 16180.0
                ),
                items = sampleItems641
            )

            // Seed a second sample invoice with GST & partial payment to showcase filter pills
            val sampleItems640 = listOf(
                InvoiceLineItemEntity(
                    description = "HIKVISION 5MP COLORVU NIGHT BULLET",
                    warrantyNote = "(2 YEAR WARRANTY ONLY INTERNAL ISSUE)",
                    hsnSac = "8525",
                    quantity = 4,
                    unitPrice = 2650.0,
                    amount = 10600.0
                ),
                InvoiceLineItemEntity(
                    description = "NVR 8CH 4K ULTRA HD",
                    warrantyNote = "(2 YEAR WARRANTY ONLY INTERNAL ISSUE)",
                    hsnSac = "8521",
                    quantity = 1,
                    unitPrice = 5800.0,
                    amount = 5800.0
                ),
                InvoiceLineItemEntity(
                    description = "1 TB SURVEILLANCE HARD DISK",
                    warrantyNote = "(2 YEAR REPLACEMENT WARRANTY)",
                    hsnSac = "8471",
                    quantity = 1,
                    unitPrice = 3600.0,
                    amount = 3600.0
                ),
                InvoiceLineItemEntity(
                    description = "INSTALLATION",
                    warrantyNote = "COMPLETE CAMERA MOUNTING & CABLING",
                    hsnSac = "9954",
                    quantity = 4,
                    unitPrice = 300.0,
                    amount = 1200.0
                )
            )
            invoiceDao.saveInvoiceWithItems(
                invoice = InvoiceEntity(
                    invoiceNumber = "640",
                    invoiceDate = "14-11-2026",
                    invoiceTime = "11:20 AM",
                    poDate = "14-11-2026",
                    clientId = sharmaClientId,
                    clientName = "SHARMA JEWELLERS & SONS",
                    clientAddress = "Station Road, Farrukhabad, UP",
                    clientPhone = "9415223344",
                    clientGstin = "09AAJCS4812M1Z2",
                    gstEnabled = true,
                    gstRate = 18.0,
                    subTotal = 21200.0,
                    cgstAmount = 1908.0,
                    sgstAmount = 1908.0,
                    totalAmount = 25016.0,
                    receivedAmount = 15000.0,
                    balanceAmount = 10016.0,
                    createdAt = System.currentTimeMillis() - 86_400_000L
                ),
                items = sampleItems640
            )
        }
    }
}

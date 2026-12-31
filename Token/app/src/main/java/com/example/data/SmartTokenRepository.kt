package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class SmartTokenRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun safeDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    // ---- USER PROFILE ----

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String, displayName: String, phone: String = ""): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val ref = db.collection("users").document(userId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val profile = UserProfile(
                    displayName = displayName.ifBlank { "SmartToken User" },
                    phone = phone,
                )
                ref.set(profile.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        userId: String,
        displayName: String,
        phone: String,
        role: String,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            db.collection("users").document(userId).update(
                mapOf(
                    "displayName" to displayName.trim().take(80).ifEmpty { "SmartToken User" },
                    "phone" to phone.trim().take(20),
                    "role" to if (role == "owner") "owner" else "customer",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferencesOnProfile(
        userId: String,
        preferredLanguage: String? = null,
        elderlyMode: Boolean? = null,
        darkMode: Boolean? = null,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            preferredLanguage?.let { updates["preferredLanguage"] = if (it == "hi") "hi" else "en" }
            elderlyMode?.let { updates["elderlyMode"] = it }
            darkMode?.let { updates["darkMode"] = it }
            db.collection("users").document(userId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavoriteBusiness(
        userId: String,
        currentFavorites: List<String>,
        businessId: String,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val updated = if (currentFavorites.contains(businessId)) {
                currentFavorites.filterNot { it == businessId }
            } else {
                (currentFavorites + businessId).distinct().take(50)
            }
            db.collection("users").document(userId).update(
                mapOf(
                    "favoriteBusinessIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- NOTIFICATIONS ----

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> = flow {
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addNotification(userId: String, title: String, message: String, tokenCode: String = ""): Result<Unit> {
        val id = safeDocId("ntf")
        val path = "users/$userId/notifications/$id"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            db.collection("users").document(userId).collection("notifications").document(id).set(
                mapOf(
                    "title" to title.trim().take(100),
                    "message" to message.trim().take(300),
                    "tokenCode" to tokenCode.trim().take(20),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(userId: String, notificationId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            db.collection("users").document(userId).collection("notifications").document(notificationId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- BUSINESSES ----

    fun observeApprovedBusinesses(userId: String): Flow<List<Business>> = flow {
        val path = "businesses"
        emitAll(
            db.collection("businesses")
                .whereEqualTo("approvalStatus", ApprovalStatus.APPROVED.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Business::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.ratingAvg }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeOwnedBusinesses(ownerId: String): Flow<List<Business>> = flow {
        val path = "businesses"
        emitAll(
            db.collection("businesses")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Business::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, ownerId)
                    throw error
                }
        )
    }

    fun observeAllBusinessesAdmin(adminUid: String): Flow<List<Business>> = flow {
        val path = "businesses"
        emitAll(
            db.collection("businesses")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Business::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, adminUid)
                    throw error
                }
        )
    }

    suspend fun createBusiness(
        business: Business,
        isAdminAccount: Boolean,
        defaultServices: List<Pair<String, Double>> = emptyList(),
    ): Result<String> {
        val id = safeDocId("biz")
        val path = "businesses/$id"
        return try {
            val uid = requireUserId()
            val approval = if (isAdminAccount && business.approvalStatus == ApprovalStatus.APPROVED.name) {
                ApprovalStatus.APPROVED.name
            } else {
                ApprovalStatus.PENDING.name
            }
            val clean = business.copy(
                ownerId = uid,
                approvalStatus = approval,
                currentTokenNumber = business.currentTokenNumber.coerceIn(0L, 5000L),
                lastIssuedTokenNumber = business.lastIssuedTokenNumber.coerceIn(0L, 5000L),
            )
            db.collection("businesses").document(id).set(clean.toCreateMap()).await()

            val servicesToSeed = defaultServices.ifEmpty {
                listOf("Standard Consultation / Service" to 150.0, "Express Priority Desk" to 300.0)
            }
            servicesToSeed.forEach { (svcName, price) ->
                val svcId = safeDocId("svc")
                db.collection("businesses").document(id).collection("services").document(svcId).set(
                    mapOf(
                        "businessId" to id,
                        "ownerId" to uid,
                        "name" to svcName.take(80),
                        "durationMinutes" to clean.avgServiceMinutes.coerceIn(1L, 240L),
                        "priceInr" to price.coerceIn(0.0, 100000.0),
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            // Add default staff counter
            val staffId = safeDocId("stf")
            db.collection("businesses").document(id).collection("staff").document(staffId).set(
                mapOf(
                    "businessId" to id,
                    "ownerId" to uid,
                    "name" to "Counter Operator 1",
                    "roleTitle" to "Queue Desk Lead",
                    "counterNumber" to 1L,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBusinessQueueSettings(
        businessId: String,
        queueStatus: QueueStatus? = null,
        announcement: String? = null,
        dailyTokenLimit: Long? = null,
        avgServiceMinutes: Long? = null,
        countersCount: Long? = null,
        openHours: String? = null,
    ): Result<Unit> {
        val path = "businesses/$businessId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            queueStatus?.let { updates["queueStatus"] = it.name }
            announcement?.let { updates["announcement"] = it.trim().take(240) }
            dailyTokenLimit?.let { updates["dailyTokenLimit"] = it.coerceIn(1L, 500L) }
            avgServiceMinutes?.let { updates["avgServiceMinutes"] = it.coerceIn(1L, 180L) }
            countersCount?.let { updates["countersCount"] = it.coerceIn(1L, 20L) }
            openHours?.let { updates["openHours"] = it.trim().take(60) }
            db.collection("businesses").document(businessId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBusinessApprovalStatus(businessId: String, status: ApprovalStatus): Result<Unit> {
        val path = "businesses/$businessId"
        return try {
            requireUserId()
            db.collection("businesses").document(businessId).update(
                mapOf(
                    "approvalStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- SERVICES & STAFF ----

    fun observeServices(businessId: String, userId: String): Flow<List<BusinessService>> = flow {
        val path = "businesses/$businessId/services"
        emitAll(
            db.collection("businesses").document(businessId).collection("services")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BusinessService::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addService(
        businessId: String,
        name: String,
        durationMinutes: Long,
        priceInr: Double,
    ): Result<Unit> {
        val id = safeDocId("svc")
        val path = "businesses/$businessId/services/$id"
        return try {
            val uid = requireUserId()
            require(name.trim().length >= 2) { "Service name must be at least 2 characters." }
            db.collection("businesses").document(businessId).collection("services").document(id).set(
                mapOf(
                    "businessId" to businessId,
                    "ownerId" to uid,
                    "name" to name.trim().take(80),
                    "durationMinutes" to durationMinutes.coerceIn(1L, 240L),
                    "priceInr" to priceInr.coerceIn(0.0, 100000.0),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteService(businessId: String, serviceId: String): Result<Unit> {
        val path = "businesses/$businessId/services/$serviceId"
        return try {
            requireUserId()
            db.collection("businesses").document(businessId).collection("services").document(serviceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeStaff(businessId: String, ownerId: String): Flow<List<StaffMember>> = flow {
        val path = "businesses/$businessId/staff"
        emitAll(
            db.collection("businesses").document(businessId).collection("staff")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StaffMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.counterNumber }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, ownerId)
                    throw error
                }
        )
    }

    suspend fun addStaffMember(
        businessId: String,
        name: String,
        roleTitle: String,
        counterNumber: Long,
    ): Result<Unit> {
        val id = safeDocId("stf")
        val path = "businesses/$businessId/staff/$id"
        return try {
            val uid = requireUserId()
            require(name.trim().length >= 2) { "Staff name must be at least 2 characters." }
            db.collection("businesses").document(businessId).collection("staff").document(id).set(
                mapOf(
                    "businessId" to businessId,
                    "ownerId" to uid,
                    "name" to name.trim().take(80),
                    "roleTitle" to roleTitle.trim().take(60).ifEmpty { "Queue Operator" },
                    "counterNumber" to counterNumber.coerceIn(1L, 20L),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ---- QUEUE TOKENS & SMART QUEUE ENGINE ----

    fun observeCustomerTokens(customerId: String): Flow<List<QueueToken>> = flow {
        val path = "tokens"
        emitAll(
            db.collection("tokens")
                .whereEqualTo("customerId", customerId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(QueueToken::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, customerId)
                    throw error
                }
        )
    }

    fun observeOwnerTokens(ownerId: String): Flow<List<QueueToken>> = flow {
        val path = "tokens"
        emitAll(
            db.collection("tokens")
                .whereEqualTo("businessOwnerId", ownerId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(QueueToken::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<QueueToken> { it.queueTypeEnum.priorityWeight }
                                .thenBy { it.tokenNumber }
                        )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, ownerId)
                    throw error
                }
        )
    }

    fun observeAllTokensAdmin(adminUid: String): Flow<List<QueueToken>> = flow {
        val path = "tokens"
        emitAll(
            db.collection("tokens")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(QueueToken::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, adminUid)
                    throw error
                }
        )
    }

    suspend fun bookDigitalToken(
        business: Business,
        service: BusinessService?,
        customerLabel: String,
        slotLabel: String,
        queueType: QueueType,
        paymentStatus: PaymentStatus,
        notes: String,
        existingCustomerTokens: List<QueueToken>,
        isWalkIn: Boolean = false,
    ): Result<QueueToken> {
        val tokenId = safeDocId("tok")
        val tokenPath = "tokens/$tokenId"
        return try {
            val uid = requireUserId()

            // Duplicate active booking protection for customers (owners can add multiple walk-ins)
            if (!isWalkIn) {
                val hasActive = existingCustomerTokens.any {
                    it.businessId == business.id && (it.statusEnum == TokenStatus.WAITING || it.statusEnum == TokenStatus.SERVING)
                }
                if (hasActive) {
                    return Result.failure(IllegalStateException("You already have an active token at ${business.name}."))
                }
            }

            if (business.queueStatusEnum != QueueStatus.OPEN && !isWalkIn) {
                return Result.failure(IllegalStateException("Queue is currently ${business.queueStatusEnum.labelEn}."))
            }

            val bizRef = db.collection("businesses").document(business.id)
            val tokRef = db.collection("tokens").document(tokenId)

            val createdToken = db.runTransaction { tx ->
                val bizSnap = tx.get(bizRef)
                val lastIssued = bizSnap.getLong("lastIssuedTokenNumber") ?: business.lastIssuedTokenNumber
                val currentServing = bizSnap.getLong("currentTokenNumber") ?: business.currentTokenNumber
                val dailyLimit = bizSnap.getLong("dailyTokenLimit") ?: business.dailyTokenLimit
                val avgMins = bizSnap.getLong("avgServiceMinutes") ?: business.avgServiceMinutes
                val counters = (bizSnap.getLong("countersCount") ?: business.countersCount).coerceAtLeast(1L)

                if (lastIssued >= dailyLimit) {
                    throw IllegalStateException("Daily token limit ($dailyLimit) has been reached.")
                }

                val nextNumber = lastIssued + 1L
                val ahead = (nextNumber - currentServing - 1L).coerceAtLeast(0L)
                val estWait = ((ahead * avgMins) / counters).coerceIn(0L, 600L)
                val prefix = if (queueType == QueueType.EMERGENCY || queueType == QueueType.SENIOR_ACCESSIBILITY) "P" else business.categoryEnum.shortCode
                val tokenCode = "$prefix-${nextNumber.toString().padStart(3, '0')}"
                val assignedCounter = ((nextNumber - 1L) % counters) + 1L

                val serviceId = service?.id?.takeIf { it.isNotBlank() } ?: "default_svc"
                val serviceName = service?.name?.take(80) ?: "General Service"
                val priceInr = service?.priceInr ?: 0.0

                tx.update(
                    bizRef,
                    mapOf(
                        "lastIssuedTokenNumber" to nextNumber,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                val payload = mapOf(
                    "customerId" to uid,
                    "customerLabel" to customerLabel.trim().take(60).ifEmpty { "Customer" },
                    "businessId" to business.id,
                    "businessName" to business.name.take(100),
                    "businessOwnerId" to business.ownerId,
                    "businessCategory" to business.categoryEnum.id,
                    "serviceId" to serviceId,
                    "serviceName" to serviceName,
                    "priceInr" to priceInr.coerceIn(0.0, 100000.0),
                    "tokenNumber" to nextNumber,
                    "tokenCode" to tokenCode,
                    "slotLabel" to slotLabel.trim().take(40).ifEmpty { "Today • Next Available" },
                    "queueType" to queueType.name,
                    "counterNumber" to assignedCounter,
                    "status" to TokenStatus.WAITING.name,
                    "paymentStatus" to paymentStatus.name,
                    "estimatedWaitMinutes" to estWait,
                    "notes" to notes.trim().take(240),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                tx.set(tokRef, payload)

                QueueToken(
                    id = tokenId,
                    customerId = uid,
                    customerLabel = customerLabel.trim().take(60).ifEmpty { "Customer" },
                    businessId = business.id,
                    businessName = business.name,
                    businessOwnerId = business.ownerId,
                    businessCategory = business.categoryEnum.id,
                    serviceId = serviceId,
                    serviceName = serviceName,
                    priceInr = priceInr,
                    tokenNumber = nextNumber,
                    tokenCode = tokenCode,
                    slotLabel = slotLabel,
                    queueType = queueType.name,
                    counterNumber = assignedCounter,
                    status = TokenStatus.WAITING.name,
                    paymentStatus = paymentStatus.name,
                    estimatedWaitMinutes = estWait,
                    notes = notes,
                )
            }.await()

            if (!isWalkIn) {
                addNotification(
                    userId = uid,
                    title = "Token ${createdToken.tokenCode} Confirmed",
                    message = "${business.name} • Counter ${createdToken.counterNumber} • Est. wait ~${createdToken.estimatedWaitMinutes} min",
                    tokenCode = createdToken.tokenCode,
                )
            }

            Result.success(createdToken)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, tokenPath)
            Result.failure(e)
        }
    }

    suspend fun cancelCustomerToken(tokenId: String): Result<Unit> {
        val path = "tokens/$tokenId"
        return try {
            requireUserId()
            db.collection("tokens").document(tokenId).update(
                mapOf(
                    "status" to TokenStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rescheduleCustomerToken(tokenId: String, newSlotLabel: String): Result<Unit> {
        val path = "tokens/$tokenId"
        return try {
            requireUserId()
            db.collection("tokens").document(tokenId).update(
                mapOf(
                    "slotLabel" to newSlotLabel.trim().take(40),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTokenStatusByOwner(
        businessId: String,
        token: QueueToken,
        newStatus: TokenStatus,
        counterNumber: Long? = null,
    ): Result<Unit> {
        val path = "tokens/${token.id}"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            counterNumber?.let { updates["counterNumber"] = it.coerceIn(1L, 20L) }
            if (newStatus == TokenStatus.SERVING) {
                updates["estimatedWaitMinutes"] = 0L
            }
            db.collection("tokens").document(token.id).update(updates).await()

            if (newStatus == TokenStatus.SERVING) {
                db.collection("businesses").document(businessId).update(
                    mapOf(
                        "currentTokenNumber" to token.tokenNumber,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- REVIEWS ----

    fun observeReviews(businessId: String, userId: String): Flow<List<Review>> = flow {
        val path = "reviews"
        emitAll(
            db.collection("reviews")
                .whereEqualTo("businessId", businessId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Review::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun submitReview(
        businessId: String,
        authorName: String,
        rating: Int,
        comment: String,
    ): Result<Unit> {
        val id = safeDocId("rev")
        val path = "reviews/$id"
        return try {
            val uid = requireUserId()
            db.collection("reviews").document(id).set(
                mapOf(
                    "businessId" to businessId,
                    "userId" to uid,
                    "authorName" to authorName.trim().take(60).ifEmpty { "Customer" },
                    "rating" to rating.coerceIn(1, 5).toLong(),
                    "comment" to comment.trim().take(400),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ---- COMPLAINTS / REPORTS ----

    fun observeAllReportsAdmin(adminUid: String): Flow<List<ComplaintReport>> = flow {
        val path = "reports"
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ComplaintReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, adminUid)
                    throw error
                }
        )
    }

    fun observeUserReports(userId: String): Flow<List<ComplaintReport>> = flow {
        val path = "reports"
        emitAll(
            db.collection("reports")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ComplaintReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun submitReport(
        reporterName: String,
        business: Business,
        reason: String,
    ): Result<Unit> {
        val id = safeDocId("rpt")
        val path = "reports/$id"
        return try {
            val uid = requireUserId()
            require(reason.trim().length >= 5) { "Please describe the issue (at least 5 characters)." }
            db.collection("reports").document(id).set(
                mapOf(
                    "userId" to uid,
                    "reporterName" to reporterName.trim().take(60).ifEmpty { "Customer" },
                    "businessId" to business.id,
                    "businessName" to business.name.take(100),
                    "reason" to reason.trim().take(500),
                    "status" to ReportStatus.OPEN.name,
                    "adminNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReportStatus(
        reportId: String,
        status: ReportStatus,
        adminNote: String,
    ): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to status.name,
                    "adminNote" to adminNote.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- PLATFORM SETTINGS ----

    fun observePlatformSettings(userId: String): Flow<PlatformSettings> = flow {
        val path = "platform_settings/global"
        emitAll(
            db.collection("platform_settings").document("global")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(PlatformSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PlatformSettings()
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun updatePlatformSettings(
        announcementBanner: String,
        maintenanceMode: Boolean,
        subscriptionsEnabled: Boolean,
        supportPhone: String,
    ): Result<Unit> {
        val path = "platform_settings/global"
        return try {
            requireUserId()
            db.collection("platform_settings").document("global").set(
                mapOf(
                    "announcementBanner" to announcementBanner.trim().take(300),
                    "maintenanceMode" to maintenanceMode,
                    "subscriptionsEnabled" to subscriptionsEnabled,
                    "supportPhone" to supportPhone.trim().take(20),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- SEED DEMO INDIAN BUSINESSES ----

    suspend fun seedDemoBusinesses(isAdminAccount: Boolean): Result<Int> {
        return try {
            val uid = requireUserId()
            val approval = if (isAdminAccount) ApprovalStatus.APPROVED.name else ApprovalStatus.PENDING.name
            val seeds = listOf(
                Triple(
                    Business(
                        ownerId = uid,
                        name = "Apollo Care Clinic",
                        category = BusinessCategory.HOSPITAL.id,
                        city = "Bengaluru",
                        area = "Indiranagar",
                        address = "100 Feet Road, HAL 2nd Stage, Indiranagar",
                        businessPhone = "+91 80-4123-8900",
                        openHours = "8:00 AM - 9:00 PM",
                        description = "Multi-specialty OPD consultations, pediatric care, and priority senior citizen counter.",
                        branchName = "Indiranagar Flagship",
                        imageKey = "hospital",
                        dailyTokenLimit = 120,
                        avgServiceMinutes = 10,
                        countersCount = 3,
                        currentTokenNumber = 12,
                        lastIssuedTokenNumber = 16,
                        approvalStatus = approval,
                        ratingAvg = 4.8,
                        ratingCount = 214,
                    ),
                    listOf("General Physician OPD" to 500.0, "Pediatrics Consultation" to 650.0, "Senior Health Check" to 900.0),
                    "Dr. Kavita Rao"
                ),
                Triple(
                    Business(
                        ownerId = uid,
                        name = "Jan Aushadhi Medical Store",
                        category = BusinessCategory.PHARMACY.id,
                        city = "Lucknow",
                        area = "Gomti Nagar",
                        address = "Vibhuti Khand, Near Lohia Park",
                        businessPhone = "+91 522-409-2110",
                        openHours = "7:30 AM - 10:30 PM",
                        description = "Affordable generic medicines, prescription refill express pickup, and wellness supplies.",
                        branchName = "Gomti Nagar Branch",
                        imageKey = "hospital",
                        dailyTokenLimit = 150,
                        avgServiceMinutes = 5,
                        countersCount = 2,
                        currentTokenNumber = 24,
                        lastIssuedTokenNumber = 28,
                        approvalStatus = approval,
                        ratingAvg = 4.6,
                        ratingCount = 138,
                    ),
                    listOf("Prescription Pickup" to 0.0, "Home Care Consultation" to 100.0),
                    "Rohan Verma"
                ),
                Triple(
                    Business(
                        ownerId = uid,
                        name = "State Bank Service Hub",
                        category = BusinessCategory.BANK.id,
                        city = "Mumbai",
                        area = "Andheri West",
                        address = "SV Road, Opposite Metro Gate 2",
                        businessPhone = "+91 22-2620-5400",
                        openHours = "10:00 AM - 4:00 PM",
                        description = "Digital queue for KYC updates, passbook printing, locker access, and loan desk.",
                        branchName = "Andheri Main Branch",
                        imageKey = "bank",
                        dailyTokenLimit = 100,
                        avgServiceMinutes = 12,
                        countersCount = 4,
                        currentTokenNumber = 18,
                        lastIssuedTokenNumber = 25,
                        approvalStatus = approval,
                        ratingAvg = 4.4,
                        ratingCount = 96,
                    ),
                    listOf("KYC & Account Update" to 0.0, "Locker & Passbook Desk" to 0.0, "Loan Advisory" to 0.0),
                    "Meera Deshmukh"
                ),
                Triple(
                    Business(
                        ownerId = uid,
                        name = "Studio Crown Salon",
                        category = BusinessCategory.SALON.id,
                        city = "Delhi",
                        area = "Connaught Place",
                        address = "Block B, Inner Circle, New Delhi",
                        businessPhone = "+91 11-4355-7700",
                        openHours = "10:00 AM - 9:00 PM",
                        description = "Unisex hair styling, beard grooming, and skincare appointments without waiting.",
                        branchName = "CP Inner Circle",
                        imageKey = "salon",
                        dailyTokenLimit = 50,
                        avgServiceMinutes = 25,
                        countersCount = 3,
                        currentTokenNumber = 7,
                        lastIssuedTokenNumber = 9,
                        approvalStatus = approval,
                        ratingAvg = 4.9,
                        ratingCount = 312,
                    ),
                    listOf("Signature Haircut" to 450.0, "Beard Sculpt & Spa" to 300.0, "Express Facial" to 850.0),
                    "Arjun Malhotra"
                ),
                Triple(
                    Business(
                        ownerId = uid,
                        name = "Metro PathLabs Diagnostics",
                        category = BusinessCategory.LAB.id,
                        city = "Pune",
                        area = "Kothrud",
                        address = "Karve Road, Near Paud Phata",
                        businessPhone = "+91 20-2543-8821",
                        openHours = "6:30 AM - 7:30 PM",
                        description = "Fast fasting blood sample collection, ECG, and digital lab reports within hours.",
                        branchName = "Kothrud Hub",
                        imageKey = "hospital",
                        dailyTokenLimit = 90,
                        avgServiceMinutes = 8,
                        countersCount = 2,
                        currentTokenNumber = 14,
                        lastIssuedTokenNumber = 19,
                        approvalStatus = approval,
                        ratingAvg = 4.7,
                        ratingCount = 165,
                    ),
                    listOf("CBC & Sugar Panel" to 350.0, "Full Body Health Check" to 1499.0, "ECG Screening" to 400.0),
                    "Sneha Kulkarni"
                ),
                Triple(
                    Business(
                        ownerId = uid,
                        name = "Regional Passport Seva Desk",
                        category = BusinessCategory.GOVERNMENT.id,
                        city = "Jaipur",
                        area = "Malviya Nagar",
                        address = "JLN Marg, Institutional Area",
                        businessPhone = "+91 141-270-4400",
                        openHours = "9:30 AM - 4:30 PM",
                        description = "Document verification, biometrics, and senior citizen assistance counters.",
                        branchName = "JLN Marg Kendra",
                        imageKey = "bank",
                        dailyTokenLimit = 140,
                        avgServiceMinutes = 15,
                        countersCount = 5,
                        currentTokenNumber = 31,
                        lastIssuedTokenNumber = 42,
                        approvalStatus = approval,
                        ratingAvg = 4.3,
                        ratingCount = 88,
                    ),
                    listOf("Fresh Passport Verification" to 0.0, "Renewal / Reissue Desk" to 0.0),
                    "Vikram Rathore"
                ),
                Triple(
                    Business(
                        ownerId = uid,
                        name = "Sagar Ratna Family Dining",
                        category = BusinessCategory.RESTAURANT.id,
                        city = "Chennai",
                        area = "T. Nagar",
                        address = "Usman Road, Near Panagal Park",
                        businessPhone = "+91 44-2815-6100",
                        openHours = "8:00 AM - 10:30 PM",
                        description = "Digital waitlist for South Indian dining tables — arrive right when your table is ready.",
                        branchName = "T. Nagar Main",
                        imageKey = "salon",
                        dailyTokenLimit = 110,
                        avgServiceMinutes = 14,
                        countersCount = 4,
                        currentTokenNumber = 10,
                        lastIssuedTokenNumber = 13,
                        approvalStatus = approval,
                        ratingAvg = 4.7,
                        ratingCount = 245,
                    ),
                    listOf("Table for 2 Guests" to 0.0, "Family Table (4-6 Guests)" to 0.0),
                    "Karthik Iyer"
                ),
                Triple(
                    Business(
                        ownerId = uid,
                        name = "SwiftAuto Service Centre",
                        category = BusinessCategory.VEHICLE.id,
                        city = "Hyderabad",
                        area = "Hitech City",
                        address = "Madhapur Main Road, Cyber Towers",
                        businessPhone = "+91 40-2311-9040",
                        openHours = "9:00 AM - 7:00 PM",
                        description = "Two-wheeler & car periodic servicing, oil change express bay, and wheel alignment.",
                        branchName = "Madhapur Bay",
                        imageKey = "hero",
                        dailyTokenLimit = 45,
                        avgServiceMinutes = 30,
                        countersCount = 2,
                        currentTokenNumber = 5,
                        lastIssuedTokenNumber = 8,
                        approvalStatus = approval,
                        ratingAvg = 4.5,
                        ratingCount = 79,
                    ),
                    listOf("Express Oil Change" to 799.0, "Periodic Full Service" to 2499.0),
                    "Prashant Reddy"
                ),
            )

            seeds.forEach { (biz, services, leadName) ->
                val result = createBusiness(
                    business = biz,
                    isAdminAccount = isAdminAccount,
                    defaultServices = services,
                )
                result.getOrNull()?.let { bizId ->
                    addStaffMember(bizId, leadName, "Senior Counter Lead", 1L)
                }
            }
            Result.success(seeds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "businesses/seed")
            Result.failure(e)
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception) ?: return
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}

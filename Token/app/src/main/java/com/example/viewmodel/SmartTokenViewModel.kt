package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRole
import com.example.data.ApprovalStatus
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.Business
import com.example.data.BusinessCategory
import com.example.data.BusinessService
import com.example.data.ComplaintReport
import com.example.data.NotificationItem
import com.example.data.PaymentStatus
import com.example.data.PlatformSettings
import com.example.data.QueueStatus
import com.example.data.QueueToken
import com.example.data.QueueType
import com.example.data.ReportStatus
import com.example.data.Review
import com.example.data.SmartTokenRepository
import com.example.data.StaffMember
import com.example.data.TokenStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.friendlyErrorMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class SmartTokenViewModel(
    private val repository: SmartTokenRepository,
    val currentUserId: String,
    val currentUserEmail: String?,
    private val initialDisplayName: String,
) : ViewModel() {

    val isAdminAccount: Boolean =
        currentUserEmail?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true

    private val _selectedRole = MutableStateFlow(AppRole.CUSTOMER)
    val selectedRole: StateFlow<AppRole> = _selectedRole.asStateFlow()

    private val _selectedCategory = MutableStateFlow<BusinessCategory?>(null)
    val selectedCategory: StateFlow<BusinessCategory?> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _favoritesOnly = MutableStateFlow(false)
    val favoritesOnly: StateFlow<Boolean> = _favoritesOnly.asStateFlow()

    private val _selectedBusinessId = MutableStateFlow<String?>(null)
    val selectedBusinessId: StateFlow<String?> = _selectedBusinessId.asStateFlow()

    private val _ownerActiveBusinessId = MutableStateFlow<String?>(null)
    val ownerActiveBusinessId: StateFlow<String?> = _ownerActiveBusinessId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                userId = currentUserId,
                displayName = initialDisplayName,
            )
        }
    }

    // ---- Two-tier error-safe Flow helper ----
    private fun <T> safeStateFlow(
        source: kotlinx.coroutines.flow.Flow<T>,
        tag: String,
    ): StateFlow<UiState<T>> =
        source
            .map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Stream error in $tag", root)
                emit(UiState.Error(friendlyErrorMessage(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        safeStateFlow(repository.observeUserProfile(currentUserId), "userProfile")

    val notifications: StateFlow<UiState<List<NotificationItem>>> =
        safeStateFlow(repository.observeNotifications(currentUserId), "notifications")

    val approvedBusinesses: StateFlow<UiState<List<Business>>> =
        safeStateFlow(repository.observeApprovedBusinesses(currentUserId), "approvedBusinesses")

    val ownedBusinesses: StateFlow<UiState<List<Business>>> =
        safeStateFlow(repository.observeOwnedBusinesses(currentUserId), "ownedBusinesses")

    val customerTokens: StateFlow<UiState<List<QueueToken>>> =
        safeStateFlow(repository.observeCustomerTokens(currentUserId), "customerTokens")

    val ownerTokens: StateFlow<UiState<List<QueueToken>>> =
        safeStateFlow(repository.observeOwnerTokens(currentUserId), "ownerTokens")

    val platformSettings: StateFlow<UiState<PlatformSettings>> =
        safeStateFlow(repository.observePlatformSettings(currentUserId), "platformSettings")

    val userReports: StateFlow<UiState<List<ComplaintReport>>> =
        safeStateFlow(repository.observeUserReports(currentUserId), "userReports")

    // Admin streams only subscribe when signed in as verified admin email
    val allBusinessesAdmin: StateFlow<UiState<List<Business>>> =
        safeStateFlow(
            if (isAdminAccount) repository.observeAllBusinessesAdmin(currentUserId)
            else repository.observeApprovedBusinesses(currentUserId),
            "allBusinessesAdmin",
        )

    val allTokensAdmin: StateFlow<UiState<List<QueueToken>>> =
        safeStateFlow(
            if (isAdminAccount) repository.observeAllTokensAdmin(currentUserId)
            else flowOf(emptyList()),
            "allTokensAdmin",
        )

    val allReportsAdmin: StateFlow<UiState<List<ComplaintReport>>> =
        safeStateFlow(
            if (isAdminAccount) repository.observeAllReportsAdmin(currentUserId)
            else repository.observeUserReports(currentUserId),
            "allReportsAdmin",
        )

    val selectedBusinessServices: StateFlow<UiState<List<BusinessService>>> =
        safeStateFlow(
            _selectedBusinessId.flatMapLatest { bizId ->
                if (bizId.isNullOrBlank()) flowOf(emptyList())
                else repository.observeServices(bizId, currentUserId)
            },
            "selectedBusinessServices",
        )

    val selectedBusinessReviews: StateFlow<UiState<List<Review>>> =
        safeStateFlow(
            _selectedBusinessId.flatMapLatest { bizId ->
                if (bizId.isNullOrBlank()) flowOf(emptyList())
                else repository.observeReviews(bizId, currentUserId)
            },
            "selectedBusinessReviews",
        )

    val ownerActiveServices: StateFlow<UiState<List<BusinessService>>> =
        safeStateFlow(
            _ownerActiveBusinessId.flatMapLatest { bizId ->
                if (bizId.isNullOrBlank()) flowOf(emptyList())
                else repository.observeServices(bizId, currentUserId)
            },
            "ownerActiveServices",
        )

    val ownerActiveStaff: StateFlow<UiState<List<StaffMember>>> =
        safeStateFlow(
            _ownerActiveBusinessId.flatMapLatest { bizId ->
                if (bizId.isNullOrBlank()) flowOf(emptyList())
                else repository.observeStaff(bizId, currentUserId)
            },
            "ownerActiveStaff",
        )

    // ---- UI Filters & Selection ----

    fun selectRole(role: AppRole) {
        _selectedRole.value = role
    }

    fun selectCategory(category: BusinessCategory?) {
        _selectedCategory.value = if (_selectedCategory.value == category) null else category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavoritesOnly() {
        _favoritesOnly.value = !_favoritesOnly.value
    }

    fun openBusinessDetail(businessId: String?) {
        _selectedBusinessId.value = businessId
    }

    fun selectOwnerBusiness(businessId: String?) {
        _ownerActiveBusinessId.value = businessId
    }

    // ---- Actions ----

    private fun runAction(action: suspend () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                action()
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updateProfile(name: String, phone: String, role: String) {
        runAction {
            repository.updateUserProfile(currentUserId, name, phone, role)
                .onSuccess { _toastMessage.tryEmit("Profile updated") }
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun syncPreference(language: String? = null, elderlyMode: Boolean? = null, darkMode: Boolean? = null) {
        viewModelScope.launch {
            repository.updatePreferencesOnProfile(
                userId = currentUserId,
                preferredLanguage = language,
                elderlyMode = elderlyMode,
                darkMode = darkMode,
            )
        }
    }

    fun toggleFavorite(businessId: String) {
        val current = (userProfile.value as? UiState.Success)?.data?.favoriteBusinessIds.orEmpty()
        viewModelScope.launch {
            repository.toggleFavoriteBusiness(currentUserId, current, businessId)
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, notificationId)
        }
    }

    fun bookToken(
        business: Business,
        service: BusinessService?,
        slotLabel: String,
        queueType: QueueType,
        paymentStatus: PaymentStatus,
        notes: String,
        onBooked: (QueueToken) -> Unit,
    ) {
        val profileName = (userProfile.value as? UiState.Success)?.data?.displayName ?: initialDisplayName
        val existing = (customerTokens.value as? UiState.Success)?.data.orEmpty()
        runAction {
            repository.bookDigitalToken(
                business = business,
                service = service,
                customerLabel = profileName,
                slotLabel = slotLabel,
                queueType = queueType,
                paymentStatus = paymentStatus,
                notes = notes,
                existingCustomerTokens = existing,
                isWalkIn = false,
            ).onSuccess { token ->
                _toastMessage.tryEmit("Booked Token ${token.tokenCode}!")
                onBooked(token)
            }.onFailure {
                _toastMessage.tryEmit(friendlyErrorMessage(it))
            }
        }
    }

    fun cancelToken(tokenId: String) {
        runAction {
            repository.cancelCustomerToken(tokenId)
                .onSuccess { _toastMessage.tryEmit("Booking cancelled") }
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun rescheduleToken(tokenId: String, newSlot: String) {
        runAction {
            repository.rescheduleCustomerToken(tokenId, newSlot)
                .onSuccess { _toastMessage.tryEmit("Rescheduled to $newSlot") }
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun submitReview(businessId: String, rating: Int, comment: String) {
        val author = (userProfile.value as? UiState.Success)?.data?.displayName ?: initialDisplayName
        runAction {
            repository.submitReview(businessId, author, rating, comment)
                .onSuccess { _toastMessage.tryEmit("Thank you for your review!") }
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun submitReport(business: Business, reason: String) {
        val reporter = (userProfile.value as? UiState.Success)?.data?.displayName ?: initialDisplayName
        runAction {
            repository.submitReport(reporter, business, reason)
                .onSuccess { _toastMessage.tryEmit("Report sent to Super Admin") }
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    // ---- Business Owner Actions ----

    fun registerBusiness(
        name: String,
        category: BusinessCategory,
        city: String,
        area: String,
        address: String,
        phone: String,
        openHours: String,
        description: String,
        branchName: String,
        dailyLimit: Long,
        avgMinutes: Long,
        counters: Long,
        onCreated: () -> Unit = {},
    ) {
        val business = Business(
            ownerId = currentUserId,
            name = name,
            category = category.id,
            city = city.ifBlank { "Bengaluru" },
            area = area.ifBlank { "Central" },
            address = address.ifBlank { "$area, $city" },
            businessPhone = phone.ifBlank { "+91 80-0000-0000" },
            openHours = openHours.ifBlank { "9:00 AM - 8:00 PM" },
            description = description,
            branchName = branchName.ifBlank { "Main Branch" },
            imageKey = category.imageKey,
            dailyTokenLimit = dailyLimit.coerceIn(1L, 500L),
            avgServiceMinutes = avgMinutes.coerceIn(1L, 180L),
            countersCount = counters.coerceIn(1L, 20L),
            approvalStatus = if (isAdminAccount) ApprovalStatus.APPROVED.name else ApprovalStatus.PENDING.name,
            ratingAvg = 4.6,
            ratingCount = 0L,
        )
        runAction {
            repository.createBusiness(business, isAdminAccount)
                .onSuccess { newId ->
                    _ownerActiveBusinessId.value = newId
                    _toastMessage.tryEmit(
                        if (isAdminAccount) "Business registered & verified!"
                        else "Submitted for Super Admin verification!"
                    )
                    onCreated()
                }
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun addWalkInToken(business: Business, guestName: String, queueType: QueueType) {
        val services = (ownerActiveServices.value as? UiState.Success)?.data.orEmpty()
        runAction {
            repository.bookDigitalToken(
                business = business,
                service = services.firstOrNull(),
                customerLabel = guestName.ifBlank { "Walk-In Guest" },
                slotLabel = "Walk-In • Now",
                queueType = queueType,
                paymentStatus = PaymentStatus.PAY_AT_COUNTER,
                notes = "Walk-in added by counter",
                existingCustomerTokens = emptyList(),
                isWalkIn = true,
            ).onSuccess { token ->
                _toastMessage.tryEmit("Walk-in ${token.tokenCode} issued")
            }.onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun ownerUpdateToken(
        businessId: String,
        token: QueueToken,
        status: TokenStatus,
        counter: Long? = null,
        onServed: ((QueueToken) -> Unit)? = null,
    ) {
        runAction {
            repository.updateTokenStatusByOwner(businessId, token, status, counter)
                .onSuccess {
                    if (status == TokenStatus.SERVING) {
                        onServed?.invoke(token.copy(status = status.name, counterNumber = counter ?: token.counterNumber))
                    }
                    _toastMessage.tryEmit("${token.tokenCode} marked ${status.labelEn}")
                }
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun callNextInQueue(
        business: Business,
        businessTokens: List<QueueToken>,
        onCalled: (QueueToken) -> Unit,
    ) {
        // Priority queue engine: EMERGENCY > SENIOR_ACCESSIBILITY > NORMAL/WALK_IN, then lowest tokenNumber
        val next = businessTokens
            .filter { it.statusEnum == TokenStatus.WAITING }
            .sortedWith(
                compareByDescending<QueueToken> { it.queueTypeEnum.priorityWeight }
                    .thenBy { it.tokenNumber }
            )
            .firstOrNull()

        if (next == null) {
            _toastMessage.tryEmit("No waiting tokens in queue.")
            return
        }
        ownerUpdateToken(business.id, next, TokenStatus.SERVING, next.counterNumber, onServed = onCalled)
    }

    fun updateQueueStatus(businessId: String, status: QueueStatus) {
        runAction {
            repository.updateBusinessQueueSettings(businessId, queueStatus = status)
                .onSuccess { _toastMessage.tryEmit("Queue is now ${status.labelEn}") }
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun updateBusinessSettings(
        businessId: String,
        announcement: String,
        dailyLimit: Long,
        avgMinutes: Long,
        counters: Long,
        openHours: String,
    ) {
        runAction {
            repository.updateBusinessQueueSettings(
                businessId = businessId,
                announcement = announcement,
                dailyTokenLimit = dailyLimit,
                avgServiceMinutes = avgMinutes,
                countersCount = counters,
                openHours = openHours,
            ).onSuccess { _toastMessage.tryEmit("Business settings saved") }
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun addService(businessId: String, name: String, duration: Long, price: Double) {
        runAction {
            repository.addService(businessId, name, duration, price)
                .onSuccess { _toastMessage.tryEmit("Service added") }
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun deleteService(businessId: String, serviceId: String) {
        runAction {
            repository.deleteService(businessId, serviceId)
                .onSuccess { _toastMessage.tryEmit("Service removed") }
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun addStaff(businessId: String, name: String, roleTitle: String, counter: Long) {
        runAction {
            repository.addStaffMember(businessId, name, roleTitle, counter)
                .onSuccess { _toastMessage.tryEmit("Staff counter added") }
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun seedDemoData() {
        runAction {
            repository.seedDemoBusinesses(isAdminAccount)
                .onSuccess { count ->
                    _toastMessage.tryEmit(
                        if (isAdminAccount) "Loaded $count verified Indian demo centers!"
                        else "Submitted $count demo centers for verification."
                    )
                }
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    // ---- Super Admin Actions ----

    fun moderateBusiness(businessId: String, status: ApprovalStatus) {
        runAction {
            repository.updateBusinessApprovalStatus(businessId, status)
                .onSuccess { _toastMessage.tryEmit("Business marked ${status.labelEn}") }
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun resolveReport(reportId: String, status: ReportStatus, note: String) {
        runAction {
            repository.updateReportStatus(reportId, status, note)
                .onSuccess { _toastMessage.tryEmit("Report updated to ${status.labelEn}") }
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    fun savePlatformSettings(
        announcement: String,
        maintenance: Boolean,
        subscriptions: Boolean,
        supportPhone: String,
    ) {
        runAction {
            repository.updatePlatformSettings(announcement, maintenance, subscriptions, supportPhone)
                .onSuccess { _toastMessage.tryEmit("Platform settings updated") }
                .onFailure { _toastMessage.tryEmit(friendlyErrorMessage(it)) }
        }
    }

    private companion object {
        const val TAG = "SmartTokenVM"
    }
}

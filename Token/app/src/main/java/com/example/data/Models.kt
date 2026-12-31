package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "abdulraman78dln@gmail.com"

enum class AppRole { CUSTOMER, BUSINESS_OWNER, SUPER_ADMIN }

enum class BusinessCategory(
    val id: String,
    val labelEn: String,
    val labelHi: String,
    val shortCode: String,
    val imageKey: String,
) {
    HOSPITAL("HOSPITAL", "Hospitals & Clinics", "अस्पताल और क्लिनिक", "H", "hospital"),
    DOCTOR("DOCTOR", "Doctors & Dentists", "डॉक्टर और डेंटिस्ट", "D", "hospital"),
    PHARMACY("PHARMACY", "Medical Stores", "मेडिकल स्टोर", "M", "hospital"),
    BANK("BANK", "Banks", "बैंक", "B", "bank"),
    SALON("SALON", "Salons & Barbers", "सैलून और नाई", "S", "salon"),
    RESTAURANT("RESTAURANT", "Restaurants & Cafes", "रेस्तरां और कैफे", "R", "salon"),
    GOVERNMENT("GOVERNMENT", "Govt Offices", "सरकारी कार्यालय", "G", "bank"),
    LAB("LAB", "Diagnostic Labs", "जांच प्रयोगशाला", "L", "hospital"),
    VEHICLE("VEHICLE", "Vehicle Service", "वाहन सेवा केंद्र", "V", "hero"),
    MOBILE_REPAIR("MOBILE_REPAIR", "Mobile Repair", "मोबाइल रिपेयर", "P", "hero"),
    SHOPPING("SHOPPING", "Shopping Stores", "शॉपिंग स्टोर", "K", "salon"),
    OTHER("OTHER", "Other Services", "अन्य सेवाएं", "T", "hero");

    companion object {
        fun fromId(raw: String): BusinessCategory =
            entries.firstOrNull { it.id == raw } ?: OTHER
    }
}

enum class QueueStatus(val labelEn: String, val labelHi: String) {
    OPEN("Live & Open", "चालू है"),
    PAUSED("Paused", "रोका गया"),
    CLOSED_EMERGENCY("Emergency Closed", "आपातकाल बंद"),
    HOLIDAY("Holiday", "अवकाश");

    companion object {
        fun fromRaw(raw: String): QueueStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class ApprovalStatus(val labelEn: String, val labelHi: String) {
    PENDING("Pending Review", "समीक्षाधीन"),
    APPROVED("Verified", "सत्यापित"),
    REJECTED("Rejected", "अस्वीकृत"),
    SUSPENDED("Suspended", "निलंबित");

    companion object {
        fun fromRaw(raw: String): ApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class TokenStatus(val labelEn: String, val labelHi: String) {
    WAITING("Waiting", "प्रतीक्षा में"),
    SERVING("Serving Now", "अभी चल रहा है"),
    SKIPPED("Skipped", "छूटा हुआ"),
    COMPLETED("Completed", "पूर्ण"),
    CANCELLED("Cancelled", "रद्द");

    companion object {
        fun fromRaw(raw: String): TokenStatus =
            entries.firstOrNull { it.name == raw } ?: WAITING
    }
}

enum class QueueType(val labelEn: String, val labelHi: String, val priorityWeight: Int) {
    EMERGENCY("Emergency", "आपातकालीन", 3),
    SENIOR_ACCESSIBILITY("Senior / Accessibility", "वरिष्ठ / दिव्यांग", 2),
    NORMAL("Standard", "सामान्य", 1),
    WALK_IN("Walk-In", "वॉक-इन", 1);

    companion object {
        fun fromRaw(raw: String): QueueType =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class PaymentStatus(val labelEn: String, val labelHi: String) {
    PAY_AT_COUNTER("Pay at Counter", "काउंटर पर भुगतान"),
    DEMO_PAID("Demo Paid", "डेमो भुगतान"),
    REFUNDED("Refunded", "धनवापसी");

    companion object {
        fun fromRaw(raw: String): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PAY_AT_COUNTER
    }
}

enum class ReportStatus(val labelEn: String, val labelHi: String) {
    OPEN("Open", "खुला"),
    REVIEWING("Reviewing", "जांच जारी"),
    RESOLVED("Resolved", "हल हो गया");

    companion object {
        fun fromRaw(raw: String): ReportStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Guest User",
    val phone: String = "",
    val preferredLanguage: String = "en",
    val elderlyMode: Boolean = false,
    val darkMode: Boolean = false,
    val favoriteBusinessIds: List<String> = emptyList(),
    val role: String = "customer",
    val suspended: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "displayName" to displayName.trim().take(80).ifEmpty { "SmartToken User" },
        "phone" to phone.trim().take(20),
        "preferredLanguage" to if (preferredLanguage == "hi") "hi" else "en",
        "elderlyMode" to elderlyMode,
        "darkMode" to darkMode,
        "favoriteBusinessIds" to favoriteBusinessIds.take(50),
        "role" to if (role == "owner") "owner" else "customer",
        "suspended" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class Business(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val category: String = BusinessCategory.HOSPITAL.id,
    val city: String = "Bengaluru",
    val area: String = "",
    val address: String = "",
    val businessPhone: String = "",
    val openHours: String = "9:00 AM - 8:00 PM",
    val description: String = "",
    val branchName: String = "Main Branch",
    val imageKey: String = "hospital",
    val dailyTokenLimit: Long = 80L,
    val avgServiceMinutes: Long = 10L,
    val countersCount: Long = 2L,
    val currentTokenNumber: Long = 0L,
    val lastIssuedTokenNumber: Long = 0L,
    val queueStatus: String = QueueStatus.OPEN.name,
    val announcement: String = "",
    val approvalStatus: String = ApprovalStatus.PENDING.name,
    val ratingAvg: Double = 4.5,
    val ratingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: BusinessCategory get() = BusinessCategory.fromId(category)
    val queueStatusEnum: QueueStatus get() = QueueStatus.fromRaw(queueStatus)
    val approvalStatusEnum: ApprovalStatus get() = ApprovalStatus.fromRaw(approvalStatus)
    val waitingAheadCount: Int get() = (lastIssuedTokenNumber - currentTokenNumber).coerceAtLeast(0L).toInt()
    val estimatedNewWaitMinutes: Int
        get() {
            val counters = countersCount.coerceAtLeast(1L)
            return ((waitingAheadCount * avgServiceMinutes) / counters).toInt().coerceAtLeast(0)
        }

    fun formatTokenCode(number: Long): String =
        "${categoryEnum.shortCode}-${number.toString().padStart(3, '0')}"

    fun toCreateMap(): Map<String, Any> = mapOf(
        "ownerId" to ownerId,
        "name" to name.trim().take(100),
        "category" to categoryEnum.id,
        "city" to city.trim().take(60),
        "area" to area.trim().take(80),
        "address" to address.trim().take(200),
        "businessPhone" to businessPhone.trim().take(20),
        "openHours" to openHours.trim().take(60),
        "description" to description.trim().take(500),
        "branchName" to branchName.trim().take(80),
        "imageKey" to if (imageKey in listOf("hospital", "bank", "salon", "hero")) imageKey else "hero",
        "dailyTokenLimit" to dailyTokenLimit.coerceIn(1L, 500L),
        "avgServiceMinutes" to avgServiceMinutes.coerceIn(1L, 180L),
        "countersCount" to countersCount.coerceIn(1L, 20L),
        "currentTokenNumber" to currentTokenNumber.coerceIn(0L, 5000L),
        "lastIssuedTokenNumber" to lastIssuedTokenNumber.coerceIn(0L, 5000L),
        "queueStatus" to queueStatusEnum.name,
        "announcement" to announcement.trim().take(240),
        "approvalStatus" to approvalStatusEnum.name,
        "ratingAvg" to ratingAvg.coerceIn(0.0, 5.0),
        "ratingCount" to ratingCount.coerceIn(0L, 100000L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class BusinessService(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val name: String = "",
    val durationMinutes: Long = 10L,
    val priceInr: Double = 0.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val name: String = "",
    val roleTitle: String = "Queue Operator",
    val counterNumber: Long = 1L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class QueueToken(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerLabel: String = "",
    val businessId: String = "",
    val businessName: String = "",
    val businessOwnerId: String = "",
    val businessCategory: String = BusinessCategory.HOSPITAL.id,
    val serviceId: String = "",
    val serviceName: String = "",
    val priceInr: Double = 0.0,
    val tokenNumber: Long = 1L,
    val tokenCode: String = "T-001",
    val slotLabel: String = "Today • Walk-in",
    val queueType: String = QueueType.NORMAL.name,
    val counterNumber: Long = 1L,
    val status: String = TokenStatus.WAITING.name,
    val paymentStatus: String = PaymentStatus.PAY_AT_COUNTER.name,
    val estimatedWaitMinutes: Long = 10L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusEnum: TokenStatus get() = TokenStatus.fromRaw(status)
    val queueTypeEnum: QueueType get() = QueueType.fromRaw(queueType)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
    val categoryEnum: BusinessCategory get() = BusinessCategory.fromId(businessCategory)
    val isActive: Boolean
        get() = statusEnum == TokenStatus.WAITING || statusEnum == TokenStatus.SERVING || statusEnum == TokenStatus.SKIPPED
}

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ComplaintReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reporterName: String = "",
    val businessId: String = "",
    val businessName: String = "",
    val reason: String = "",
    val status: String = ReportStatus.OPEN.name,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusEnum: ReportStatus get() = ReportStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val tokenCode: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
    @DocumentId val id: String = "global",
    val announcementBanner: String = "",
    val maintenanceMode: Boolean = false,
    val subscriptionsEnabled: Boolean = false,
    val supportPhone: String = "+91 1800-360-0360",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

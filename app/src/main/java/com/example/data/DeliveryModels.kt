package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

enum class LoginRole(val label: String) {
    STUDENT("Student"),
    HOTEL("Hotel / Shop");

    companion object {
        fun safeParse(value: String?): LoginRole =
            entries.firstOrNull { it.name == value } ?: STUDENT
    }
}

enum class OrderStatus(val label: String) {
    PLACED("Placed"),
    ACCEPTED("Accepted"),
    OUT_FOR_DELIVERY("Out for delivery"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    val terminal: Boolean
        get() = this == DELIVERED || this == CANCELLED

    companion object {
        fun safeParse(value: String?): OrderStatus =
            entries.firstOrNull { it.name == value } ?: PLACED
    }
}

enum class OrderDietType(val label: String) {
    VEG("Veg"),
    NON_VEG("Non-Veg"),
    MIXED("Mixed");

    companion object {
        fun safeParse(value: String?): OrderDietType =
            entries.firstOrNull { it.name == value } ?: VEG
    }
}

enum class PaymentMode(val label: String) {
    UPI_ONLINE("Pay Online (UPI)"),
    CASH_ON_DELIVERY("Cash on delivery"),
    UPI_ON_DELIVERY("UPI on delivery");

    companion object {
        fun safeParse(value: String?): PaymentMode =
            entries.firstOrNull { it.name == value } ?: CASH_ON_DELIVERY
    }
}

enum class PaymentStatus(val label: String) {
    UNPAID("Unpaid"),
    PAID_CLAIMED("Paid (verify)"),
    CONFIRMED("Paid ✓");

    companion object {
        fun safeParse(value: String?): PaymentStatus =
            entries.firstOrNull { it.name == value } ?: UNPAID
    }
}

data class HotelMenuItem(
    val id: String,
    val name: String,
    val priceInr: Int,
    val veg: Boolean,
    val portionNote: String = "1 full plate"
)

data class OlatpurHotel(
    val hotelId: String,
    val ownerUid: String = "",
    val name: String,
    val phone: String,
    val deliveryOpen: Boolean = true,
    val deliveryFeeInr: Int = 10,
    val minOrderInr: Int = 50,
    val prepTimeLabel: String = "25–35 min",
    val vegAvailable: Boolean = true,
    val nonVegAvailable: Boolean = true,
    val specialty: String = "",
    val upiId: String = "",
    val menuItems: List<HotelMenuItem> = emptyList(),
    val registeredOnCloud: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class HotelProfileDoc(
    @DocumentId
    val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val phone: String = "",
    val deliveryOpen: Boolean = true,
    val deliveryFeeInr: Long = 10L,
    val minOrderInr: Long = 50L,
    val prepTimeLabel: String = "25–35 min",
    val vegAvailable: Boolean = true,
    val nonVegAvailable: Boolean = true,
    val specialty: String = "",
    val upiId: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeliveryOrderDoc(
    @DocumentId
    val id: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val studentPhone: String = "",
    val hostelAddress: String = "",
    val hotelId: String = "",
    val hotelName: String = "",
    val hotelPhone: String = "",
    val hotelOwnerUid: String = "",
    val hotelUpiId: String = "",
    val itemsSummary: String = "",
    val dietType: String = OrderDietType.VEG.name,
    val totalInr: Long = 0L,
    val status: String = OrderStatus.PLACED.name,
    val paymentMode: String = PaymentMode.CASH_ON_DELIVERY.name,
    val paymentStatus: String = PaymentStatus.UNPAID.name,
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

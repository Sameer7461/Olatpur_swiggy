package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DeliveryActions
import com.example.data.DeliveryOrderDoc
import com.example.data.DeliveryRepository
import com.example.data.GuestOrderStore
import com.example.data.OlatpurHotel
import com.example.data.OlatpurHotels
import com.example.data.OrderDietType
import com.example.data.OrderStatus
import com.example.data.PaymentMode
import com.example.data.PaymentStatus
import com.example.data.RolePreferenceStore
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeliveryUiState(
    val hotels: List<OlatpurHotel> = OlatpurHotels.defaults,
    val myOrders: List<DeliveryOrderDoc> = emptyList(),
    val myManagedHotel: OlatpurHotel? = null,
    val incomingOrders: List<DeliveryOrderDoc> = emptyList(),
    val savedStudentPhone: String = "",
    val savedHostelAddress: String = OlatpurHotels.hostelAddressPresets.first(),
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val snackbarMessage: String? = null,
    val lastPlacedOrderMessage: String? = null,
    val lastPlacedHotelPhone: String? = null
)

class DeliveryViewModel(
    private val userUid: String,
    private val isGuestMode: Boolean,
    private val isHotelMode: Boolean,
    private val deliveryRepository: DeliveryRepository?,
    private val guestOrderStore: GuestOrderStore,
    private val rolePreferenceStore: RolePreferenceStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DeliveryUiState(
            savedStudentPhone = rolePreferenceStore.getSavedStudentPhone(),
            savedHostelAddress = rolePreferenceStore.getSavedHostelAddress(),
            isLoading = !isGuestMode
        )
    )
    val uiState: StateFlow<DeliveryUiState> = _uiState.asStateFlow()

    init {
        if (isGuestMode || deliveryRepository == null) {
            viewModelScope.launch {
                guestOrderStore.observeOrders().collect { orders ->
                    _uiState.update { it.copy(myOrders = orders, isLoading = false) }
                }
            }
        } else {
            observeCloudHotels(deliveryRepository)
            if (isHotelMode) {
                observeHotelIncomingOrders(deliveryRepository)
            } else {
                observeStudentCloudOrders(deliveryRepository)
            }
        }
    }

    private fun observeCloudHotels(repo: DeliveryRepository) {
        viewModelScope.launch {
            repo.observeHotels()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            snackbarMessage = "Showing default Olatpur directory (offline sync unavailable)."
                        )
                    }
                }
                .collect { cloudDocs ->
                    val merged = OlatpurHotels.mergeWithCloud(cloudDocs)
                    val managed = merged.firstOrNull { it.ownerUid == userUid }
                    _uiState.update {
                        it.copy(
                            hotels = merged,
                            myManagedHotel = managed,
                            isLoading = false
                        )
                    }
                }
        }
    }

    private fun observeStudentCloudOrders(repo: DeliveryRepository) {
        viewModelScope.launch {
            repo.observeStudentOrders(userUid)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    _uiState.update { it.copy(isLoading = false) }
                }
                .collect { orders ->
                    _uiState.update { it.copy(myOrders = orders, isLoading = false) }
                }
        }
    }

    private fun observeHotelIncomingOrders(repo: DeliveryRepository) {
        viewModelScope.launch {
            repo.observeHotelOrders(userUid)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    _uiState.update { it.copy(isLoading = false) }
                }
                .collect { orders ->
                    _uiState.update { it.copy(incomingOrders = orders, isLoading = false) }
                }
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun consumeOrderConfirmation() {
        _uiState.update { it.copy(lastPlacedOrderMessage = null, lastPlacedHotelPhone = null) }
    }

    fun placeStudentOrder(
        hotel: OlatpurHotel,
        studentName: String,
        studentPhone: String,
        hostelAddress: String,
        itemsSummary: String,
        dietType: OrderDietType,
        totalInr: Int,
        paymentMode: PaymentMode,
        notes: String
    ) {
        val cleanPhone = DeliveryActions.cleanDigits(studentPhone)
        if (cleanPhone.length != 10) {
            _uiState.update { it.copy(snackbarMessage = "Enter a valid 10-digit mobile number.") }
            return
        }
        if (hostelAddress.trim().length < 3) {
            _uiState.update { it.copy(snackbarMessage = "Enter your SVNIRTAR hostel or room address.") }
            return
        }

        rolePreferenceStore.setSavedStudentPhone(cleanPhone)
        rolePreferenceStore.setSavedHostelAddress(hostelAddress.trim())
        val waMessage = DeliveryActions.buildOrderMessage(
            hotelName = hotel.name,
            studentName = studentName.ifBlank { "Student" },
            studentPhone = cleanPhone,
            hostelAddress = hostelAddress.trim(),
            itemsSummary = itemsSummary,
            totalInr = totalInr,
            paymentMode = paymentMode,
            notes = notes
        )

        if (isGuestMode || deliveryRepository == null) {
            guestOrderStore.addOrder(
                DeliveryOrderDoc(
                    studentUid = "guest_local",
                    studentName = studentName.ifBlank { "Guest Student" },
                    studentPhone = cleanPhone,
                    hostelAddress = hostelAddress.trim(),
                    hotelId = hotel.hotelId,
                    hotelName = hotel.name,
                    hotelPhone = hotel.phone,
                    hotelOwnerUid = "",
                    hotelUpiId = hotel.upiId,
                    itemsSummary = itemsSummary,
                    dietType = dietType.name,
                    totalInr = totalInr.toLong(),
                    status = OrderStatus.PLACED.name,
                    paymentMode = paymentMode.name,
                    paymentStatus = PaymentStatus.UNPAID.name,
                    notes = notes.trim(),
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            )
            _uiState.update {
                it.copy(
                    savedStudentPhone = cleanPhone,
                    savedHostelAddress = hostelAddress.trim(),
                    lastPlacedOrderMessage = waMessage,
                    lastPlacedHotelPhone = hotel.phone,
                    snackbarMessage = "Order saved locally! Send on WhatsApp or call ${hotel.name}."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = deliveryRepository.placeOrder(
                studentUid = userUid,
                studentName = studentName,
                studentPhone = cleanPhone,
                hostelAddress = hostelAddress,
                hotel = hotel,
                itemsSummary = itemsSummary,
                dietType = dietType,
                totalInr = totalInr,
                paymentMode = paymentMode,
                notes = notes
            )
            _uiState.update {
                if (result.isSuccess) {
                    val liveNote = if (hotel.registeredOnCloud) {
                        "Order sent live to ${hotel.name}!"
                    } else {
                        "Order logged! Tap WhatsApp or Call ${hotel.name} to confirm fast."
                    }
                    it.copy(
                        isSubmitting = false,
                        savedStudentPhone = cleanPhone,
                        savedHostelAddress = hostelAddress.trim(),
                        lastPlacedOrderMessage = waMessage,
                        lastPlacedHotelPhone = hotel.phone,
                        snackbarMessage = liveNote
                    )
                } else {
                    it.copy(
                        isSubmitting = false,
                        snackbarMessage = result.exceptionOrNull()?.message ?: "Could not place order."
                    )
                }
            }
        }
    }

    fun cancelStudentOrder(orderId: String) {
        if (isGuestMode || deliveryRepository == null) {
            guestOrderStore.cancelOrder(orderId)
            _uiState.update { it.copy(snackbarMessage = "Order cancelled.") }
            return
        }
        viewModelScope.launch {
            val result = deliveryRepository.updateOrderStatus(orderId, OrderStatus.CANCELLED)
            _uiState.update {
                it.copy(
                    snackbarMessage = if (result.isSuccess) "Order cancelled."
                    else result.exceptionOrNull()?.message ?: "Could not cancel order."
                )
            }
        }
    }

    fun saveHotelProfile(
        hotelId: String,
        name: String,
        phone: String,
        deliveryOpen: Boolean,
        deliveryFeeInr: Int,
        minOrderInr: Int,
        prepTimeLabel: String,
        vegAvailable: Boolean,
        nonVegAvailable: Boolean,
        specialty: String,
        upiId: String = ""
    ) {
        val repo = deliveryRepository ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = repo.upsertHotelProfile(
                ownerUid = userUid,
                hotelId = hotelId,
                name = name,
                phone = phone,
                deliveryOpen = deliveryOpen,
                deliveryFeeInr = deliveryFeeInr,
                minOrderInr = minOrderInr,
                prepTimeLabel = prepTimeLabel,
                vegAvailable = vegAvailable,
                nonVegAvailable = nonVegAvailable,
                specialty = specialty,
                upiId = upiId
            )
            _uiState.update {
                it.copy(
                    isSubmitting = false,
                    snackbarMessage = if (result.isSuccess) {
                        "$name profile saved for SVNIRTAR Olatpur delivery!"
                    } else {
                        result.exceptionOrNull()?.message ?: "Could not save hotel profile."
                    }
                )
            }
        }
    }

    fun toggleHotelOpen(hotelId: String, open: Boolean) {
        val repo = deliveryRepository ?: return
        viewModelScope.launch {
            val result = repo.toggleHotelDeliveryOpen(hotelId, open)
            _uiState.update {
                it.copy(
                    snackbarMessage = if (result.isSuccess) {
                        if (open) "Delivery is now OPEN for students."
                        else "Delivery paused (CLOSED)."
                    } else {
                        result.exceptionOrNull()?.message ?: "Could not update status."
                    }
                )
            }
        }
    }

    fun updateHotelOrderStatus(orderId: String, newStatus: OrderStatus) {
        val repo = deliveryRepository ?: return
        viewModelScope.launch {
            val result = repo.updateOrderStatus(orderId, newStatus)
            _uiState.update {
                it.copy(
                    snackbarMessage = if (result.isSuccess) {
                        "Order updated to ${newStatus.label}."
                    } else {
                        result.exceptionOrNull()?.message ?: "Could not update order status."
                    }
                )
            }
        }
    }

    fun updateOrderPaymentStatus(orderId: String, newStatus: PaymentStatus) {
        if (isGuestMode || deliveryRepository == null) {
            guestOrderStore.markPaymentStatus(orderId, newStatus)
            _uiState.update { it.copy(snackbarMessage = "Payment marked: ${newStatus.label}") }
            return
        }
        viewModelScope.launch {
            val result = deliveryRepository.updatePaymentStatus(orderId, newStatus)
            _uiState.update {
                it.copy(
                    snackbarMessage = if (result.isSuccess) {
                        "Payment status: ${newStatus.label}"
                    } else {
                        result.exceptionOrNull()?.message ?: "Could not update payment status."
                    }
                )
            }
        }
    }
}

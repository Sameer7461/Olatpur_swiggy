package com.example.data

import android.content.Context
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class RolePreferenceStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("odibite_prefs", Context.MODE_PRIVATE)

    fun getLoginRole(): LoginRole =
        LoginRole.safeParse(prefs.getString(KEY_LOGIN_ROLE, LoginRole.STUDENT.name))

    fun setLoginRole(role: LoginRole) {
        prefs.edit().putString(KEY_LOGIN_ROLE, role.name).apply()
    }

    fun getSavedStudentPhone(): String =
        prefs.getString(KEY_STUDENT_PHONE, "").orEmpty()

    fun setSavedStudentPhone(phone: String) {
        prefs.edit().putString(KEY_STUDENT_PHONE, phone).apply()
    }

    fun getSavedHostelAddress(): String =
        prefs.getString(KEY_HOSTEL_ADDRESS, OlatpurHotels.hostelAddressPresets.first()).orEmpty()

    fun setSavedHostelAddress(address: String) {
        prefs.edit().putString(KEY_HOSTEL_ADDRESS, address).apply()
    }

    private companion object {
        const val KEY_LOGIN_ROLE = "login_role"
        const val KEY_STUDENT_PHONE = "saved_student_phone"
        const val KEY_HOSTEL_ADDRESS = "saved_hostel_address"
    }
}

class GuestOrderStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("odibite_guest_orders", Context.MODE_PRIVATE)
    private val _orders = MutableStateFlow(loadOrders())

    fun observeOrders(): Flow<List<DeliveryOrderDoc>> = _orders.asStateFlow()

    fun addOrder(order: DeliveryOrderDoc) {
        val current = _orders.value.toMutableList()
        current.add(0, order.copy(id = order.id.ifBlank { "guest_${UUID.randomUUID().toString().take(8)}" }))
        persist(current)
        _orders.value = current
    }

    fun cancelOrder(orderId: String) {
        val updated = _orders.value.map { doc ->
            if (doc.id == orderId && doc.status == OrderStatus.PLACED.name) {
                doc.copy(status = OrderStatus.CANCELLED.name, updatedAt = Timestamp.now())
            } else {
                doc
            }
        }
        persist(updated)
        _orders.value = updated
    }

    fun markPaymentStatus(orderId: String, paymentStatus: PaymentStatus) {
        val updated = _orders.value.map { doc ->
            if (doc.id == orderId) {
                doc.copy(paymentStatus = paymentStatus.name, updatedAt = Timestamp.now())
            } else {
                doc
            }
        }
        persist(updated)
        _orders.value = updated
    }

    private fun loadOrders(): List<DeliveryOrderDoc> {
        val raw = prefs.getString(KEY_ORDERS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val sec = obj.optLong("createdAtSec", System.currentTimeMillis() / 1000L)
                    add(
                        DeliveryOrderDoc(
                            id = obj.optString("id"),
                            studentUid = "guest_local",
                            studentName = obj.optString("studentName"),
                            studentPhone = obj.optString("studentPhone"),
                            hostelAddress = obj.optString("hostelAddress"),
                            hotelId = obj.optString("hotelId"),
                            hotelName = obj.optString("hotelName"),
                            hotelPhone = obj.optString("hotelPhone"),
                            hotelOwnerUid = "",
                            hotelUpiId = obj.optString("hotelUpiId"),
                            itemsSummary = obj.optString("itemsSummary"),
                            dietType = obj.optString("dietType", OrderDietType.VEG.name),
                            totalInr = obj.optLong("totalInr", 0L),
                            status = obj.optString("status", OrderStatus.PLACED.name),
                            paymentMode = obj.optString("paymentMode", PaymentMode.CASH_ON_DELIVERY.name),
                            paymentStatus = obj.optString("paymentStatus", PaymentStatus.UNPAID.name),
                            notes = obj.optString("notes"),
                            createdAt = Timestamp(sec, 0),
                            updatedAt = Timestamp(sec, 0)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persist(orders: List<DeliveryOrderDoc>) {
        val arr = JSONArray()
        orders.take(40).forEach { o ->
            arr.put(
                JSONObject().apply {
                    put("id", o.id)
                    put("studentName", o.studentName)
                    put("studentPhone", o.studentPhone)
                    put("hostelAddress", o.hostelAddress)
                    put("hotelId", o.hotelId)
                    put("hotelName", o.hotelName)
                    put("hotelPhone", o.hotelPhone)
                    put("hotelUpiId", o.hotelUpiId)
                    put("itemsSummary", o.itemsSummary)
                    put("dietType", o.dietType)
                    put("totalInr", o.totalInr)
                    put("status", o.status)
                    put("paymentMode", o.paymentMode)
                    put("paymentStatus", o.paymentStatus)
                    put("notes", o.notes)
                    put("createdAtSec", o.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L))
                }
            )
        }
        prefs.edit().putString(KEY_ORDERS, arr.toString()).apply()
    }

    private companion object {
        const val KEY_ORDERS = "guest_orders_json"
    }
}

class DeliveryRepository(
    private val db: FirebaseFirestore
) {
    fun observeHotels(): Flow<List<HotelProfileDoc>> = callbackFlow {
        val path = "hotels"
        val registration = db.collection(path).addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, path)
                close(error)
                return@addSnapshotListener
            }
            val list = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(HotelProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.orEmpty()
            trySend(list)
        }
        awaitClose { registration.remove() }
    }

    fun observeStudentOrders(studentUid: String): Flow<List<DeliveryOrderDoc>> = callbackFlow {
        val path = "orders"
        val registration = db.collection(path)
            .whereEqualTo("studentUid", studentUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(DeliveryOrderDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty().sortedByDescending { it.createdAt?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    fun observeHotelOrders(ownerUid: String): Flow<List<DeliveryOrderDoc>> = callbackFlow {
        val path = "orders"
        val registration = db.collection(path)
            .whereEqualTo("hotelOwnerUid", ownerUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(DeliveryOrderDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty().sortedByDescending { it.createdAt?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    suspend fun upsertHotelProfile(
        ownerUid: String,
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
    ): Result<Unit> {
        val safeId = hotelId.trim().lowercase().replace(Regex("[^a-z0-9_\\-]"), "_").take(64)
        val cleanPhone = DeliveryActions.cleanDigits(phone)
        val cleanUpi = upiId.trim().take(80)
        if (safeId.isBlank() || cleanPhone.length != 10) {
            return Result.failure(IllegalArgumentException("Enter a valid hotel name and 10-digit mobile number."))
        }
        val path = "hotels/$safeId"
        return try {
            val docRef = db.collection("hotels").document(safeId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val existingOwner = existing.getString("ownerUid").orEmpty()
                if (existingOwner.isNotBlank() && existingOwner != ownerUid) {
                    return Result.failure(
                        IllegalStateException("This restaurant profile is already claimed by another hotel account.")
                    )
                }
                val updateData = hashMapOf<String, Any>(
                    "name" to name.trim().take(80),
                    "phone" to cleanPhone,
                    "deliveryOpen" to deliveryOpen,
                    "deliveryFeeInr" to deliveryFeeInr.coerceIn(0, 100),
                    "minOrderInr" to minOrderInr.coerceIn(0, 1000),
                    "prepTimeLabel" to prepTimeLabel.trim().ifBlank { "25–35 min" }.take(40),
                    "vegAvailable" to vegAvailable,
                    "nonVegAvailable" to nonVegAvailable,
                    "specialty" to specialty.trim().take(120),
                    "upiId" to cleanUpi,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateData).await()
            } else {
                val createData = hashMapOf<String, Any>(
                    "ownerUid" to ownerUid,
                    "name" to name.trim().take(80),
                    "phone" to cleanPhone,
                    "deliveryOpen" to deliveryOpen,
                    "deliveryFeeInr" to deliveryFeeInr.coerceIn(0, 100),
                    "minOrderInr" to minOrderInr.coerceIn(0, 1000),
                    "prepTimeLabel" to prepTimeLabel.trim().ifBlank { "25–35 min" }.take(40),
                    "vegAvailable" to vegAvailable,
                    "nonVegAvailable" to nonVegAvailable,
                    "specialty" to specialty.trim().take(120),
                    "upiId" to cleanUpi,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createData, SetOptions.merge()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleHotelDeliveryOpen(hotelId: String, open: Boolean): Result<Unit> {
        val path = "hotels/$hotelId"
        return try {
            db.collection("hotels").document(hotelId)
                .update(
                    mapOf(
                        "deliveryOpen" to open,
                        "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun placeOrder(
        studentUid: String,
        studentName: String,
        studentPhone: String,
        hostelAddress: String,
        hotel: OlatpurHotel,
        itemsSummary: String,
        dietType: OrderDietType,
        totalInr: Int,
        paymentMode: PaymentMode,
        notes: String
    ): Result<String> {
        val cleanStudentPhone = DeliveryActions.cleanDigits(studentPhone)
        val cleanHotelPhone = DeliveryActions.cleanDigits(hotel.phone)
        if (cleanStudentPhone.length != 10) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit student mobile number."))
        }
        if (hostelAddress.trim().length < 3) {
            return Result.failure(IllegalArgumentException("Enter your SVNIRTAR hostel or room address."))
        }

        val orderId = "ord_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val path = "orders/$orderId"
        return try {
            // Confirm live ownerUid from /hotels/{hotelId} so routing passes Firestore rule check
            val hotelSnap = db.collection("hotels").document(hotel.hotelId).get().await()
            val liveOwnerUid = if (hotelSnap.exists()) hotelSnap.getString("ownerUid").orEmpty() else ""
            val liveUpiId = if (hotelSnap.exists()) hotelSnap.getString("upiId").orEmpty() else hotel.upiId
            val data = hashMapOf<String, Any>(
                "studentUid" to studentUid,
                "studentName" to studentName.trim().ifBlank { "Student" }.take(80),
                "studentPhone" to cleanStudentPhone,
                "hostelAddress" to hostelAddress.trim().take(160),
                "hotelId" to hotel.hotelId,
                "hotelName" to hotel.name.trim().take(80),
                "hotelPhone" to cleanHotelPhone,
                "hotelOwnerUid" to liveOwnerUid,
                "hotelUpiId" to liveUpiId.trim().take(80),
                "itemsSummary" to itemsSummary.trim().take(300),
                "dietType" to dietType.name,
                "totalInr" to totalInr.coerceIn(10, 5000),
                "status" to OrderStatus.PLACED.name,
                "paymentMode" to paymentMode.name,
                "paymentStatus" to PaymentStatus.UNPAID.name,
                "notes" to notes.trim().take(200),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("orders").document(orderId).set(data).await()
            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun updatePaymentStatus(orderId: String, newStatus: PaymentStatus): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "paymentStatus" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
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
}

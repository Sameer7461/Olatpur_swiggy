package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DeliveryActions
import com.example.data.DeliveryOrderDoc
import com.example.data.OlatpurHotel
import com.example.data.OlatpurHotels
import com.example.data.OrderStatus
import com.example.data.PaymentStatus
import com.example.ui.viewmodel.DeliveryUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HotelOrderFilter(val label: String) {
    ACTIVE("Active"),
    DELIVERED("Delivered"),
    ALL("All")
}

@Composable
fun HotelDashboardScreen(
    state: DeliveryUiState,
    ownerUid: String,
    ownerDisplayName: String,
    onSaveHotelProfile: (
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
        upiId: String
    ) -> Unit,
    onToggleOpen: (String, Boolean) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
    onUpdatePaymentStatus: (String, PaymentStatus) -> Unit,
    onSwitchToStudentMode: () -> Unit,
    onSignOut: () -> Unit,
    onConsumeSnackbar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var isEditingProfile by remember { mutableStateOf(false) }
    var orderFilter by remember { mutableStateOf(HotelOrderFilter.ACTIVE) }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onConsumeSnackbar()
        }
    }

    val managedHotel = state.myManagedHotel
    val showSetupForm = managedHotel == null || isEditingProfile

    val filteredOrders = remember(state.incomingOrders, orderFilter) {
        when (orderFilter) {
            HotelOrderFilter.ACTIVE -> state.incomingOrders.filter {
                val st = OrderStatus.safeParse(it.status)
                !st.terminal
            }
            HotelOrderFilter.DELIVERED -> state.incomingOrders.filter {
                OrderStatus.safeParse(it.status) == OrderStatus.DELIVERED
            }
            HotelOrderFilter.ALL -> state.incomingOrders
        }
    }

    val activeCount = state.incomingOrders.count { !OrderStatus.safeParse(it.status).terminal }
    val deliveredCount = state.incomingOrders.count { OrderStatus.safeParse(it.status) == OrderStatus.DELIVERED }
    val totalRevenueInr = state.incomingOrders
        .filter { OrderStatus.safeParse(it.status) == OrderStatus.DELIVERED }
        .sumOf { it.totalInr }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = managedHotel?.name ?: "Hotel Partner Portal",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "SVNIRTAR Olatpur Delivery • Signed in as $ownerDisplayName",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(
                                onClick = onSwitchToStudentMode,
                                modifier = Modifier.testTag("switch_to_student_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.School,
                                    contentDescription = "Switch to Student Mode",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("hotel_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Sign out",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (state.isLoading) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(10.dp))
                            Text("Loading your Olatpur shop dashboard...")
                        }
                    }
                } else if (showSetupForm) {
                    item {
                        HotelSetupFormCard(
                            existingHotel = managedHotel,
                            availableHotels = state.hotels,
                            ownerUid = ownerUid,
                            isSubmitting = state.isSubmitting,
                            onCancel = if (managedHotel != null) ({ isEditingProfile = false }) else null,
                            onSave = { id, name, phone, open, fee, minOrd, prep, veg, nonVeg, spec, upi ->
                                onSaveHotelProfile(id, name, phone, open, fee, minOrd, prep, veg, nonVeg, spec, upi)
                                isEditingProfile = false
                            }
                        )
                    }
                } else {
                    // Live Open / Closed Status Hero Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                if (managedHotel.deliveryOpen) Color(0xFF20553B) else Color(0xFF4B5563),
                                                if (managedHotel.deliveryOpen) Color(0xFF133826) else Color(0xFF374151)
                                            )
                                        )
                                    )
                                    .padding(18.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (managedHotel.deliveryOpen) "ACCEPTING ORDERS" else "DELIVERY PAUSED",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White.copy(alpha = 0.8f)
                                            )
                                            Text(
                                                text = if (managedHotel.deliveryOpen) "Open for SVNIRTAR" else "Currently Closed",
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "Phone: ${managedHotel.phone} • ₹${managedHotel.deliveryFeeInr} fee • ${managedHotel.prepTimeLabel}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.88f)
                                            )
                                            Text(
                                                text = if (managedHotel.upiId.isNotBlank()) "UPI: ${managedHotel.upiId}"
                                                else "Add UPI ID in Edit Shop to accept online payments",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.9f)
                                            )
                                        }
                                        Switch(
                                            checked = managedHotel.deliveryOpen,
                                            onCheckedChange = { onToggleOpen(managedHotel.hotelId, it) },
                                            modifier = Modifier.testTag("hotel_open_switch")
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { isEditingProfile = true },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("edit_hotel_profile_button")
                                        ) {
                                            Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Edit Shop Details")
                                        }
                                        OutlinedButton(
                                            onClick = onSwitchToStudentMode,
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Student View")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // KPI Summary
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HotelKpiCard("Active", "$activeCount", Modifier.weight(1f))
                            HotelKpiCard("Delivered", "$deliveredCount", Modifier.weight(1f))
                            HotelKpiCard("Revenue", "₹$totalRevenueInr", Modifier.weight(1f))
                        }
                    }

                    // Incoming Orders Filter Row
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Incoming Orders",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                HotelOrderFilter.entries.forEach { f ->
                                    FilterChip(
                                        selected = orderFilter == f,
                                        onClick = { orderFilter = f },
                                        label = { Text(f.label) },
                                        modifier = Modifier.testTag("hotel_filter_${f.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    if (filteredOrders.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.ReceiptLong,
                                        null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = if (orderFilter == HotelOrderFilter.ACTIVE) {
                                            "No active orders right now"
                                        } else {
                                            "No orders in this list"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "New SVNIRTAR student delivery orders will appear here live.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredOrders, key = { it.id }) { order ->
                            IncomingOrderCard(
                                order = order,
                                onCallStudent = { DeliveryActions.openDialer(context, order.studentPhone) },
                                onWhatsAppStudent = {
                                    val msg = "Namaskar ${order.studentName}, this is ${order.hotelName} regarding your order: ${order.itemsSummary} (₹${order.totalInr}) to ${order.hostelAddress}."
                                    DeliveryActions.sendWhatsAppOrder(context, order.studentPhone, msg)
                                },
                                onUpdateStatus = { newStatus -> onUpdateOrderStatus(order.id, newStatus) },
                                onConfirmPaid = { onUpdatePaymentStatus(order.id, PaymentStatus.CONFIRMED) }
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HotelSetupFormCard(
    existingHotel: OlatpurHotel?,
    availableHotels: List<OlatpurHotel>,
    ownerUid: String,
    isSubmitting: Boolean,
    onCancel: (() -> Unit)?,
    onSave: (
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
        upiId: String
    ) -> Unit
) {
    val claimablePresets = availableHotels.filter {
        it.ownerUid.isBlank() || it.ownerUid == ownerUid
    }.ifEmpty { OlatpurHotels.defaults }

    var selectedHotelId by remember(existingHotel) {
        mutableStateOf(existingHotel?.hotelId ?: claimablePresets.first().hotelId)
    }
    var name by remember(existingHotel) {
        mutableStateOf(existingHotel?.name ?: claimablePresets.first().name)
    }
    var phone by remember(existingHotel) {
        mutableStateOf(existingHotel?.phone ?: claimablePresets.first().phone)
    }
    var feeText by remember(existingHotel) {
        mutableStateOf((existingHotel?.deliveryFeeInr ?: 10).toString())
    }
    var minOrderText by remember(existingHotel) {
        mutableStateOf((existingHotel?.minOrderInr ?: 50).toString())
    }
    var prepTime by remember(existingHotel) {
        mutableStateOf(existingHotel?.prepTimeLabel ?: "25–35 min")
    }
    var specialty by remember(existingHotel) {
        mutableStateOf(existingHotel?.specialty ?: "Student veg/non-veg thali & hostel delivery")
    }
    var upiId by remember(existingHotel) { mutableStateOf(existingHotel?.upiId.orEmpty()) }
    var vegAvailable by remember(existingHotel) { mutableStateOf(existingHotel?.vegAvailable ?: true) }
    var nonVegAvailable by remember(existingHotel) { mutableStateOf(existingHotel?.nonVegAvailable ?: true) }
    var deliveryOpen by remember(existingHotel) { mutableStateOf(existingHotel?.deliveryOpen ?: true) }

    val canSave = name.trim().length >= 2 && DeliveryActions.cleanDigits(phone).length == 10 && !isSubmitting

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Storefront, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Column {
                    Text(
                        text = if (existingHotel == null) "Claim or Register Your Hotel" else "Edit Shop Profile",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Connect directly with SVNIRTAR Olatpur hostel students.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (existingHotel == null) {
                Text(
                    text = "Quick Select Olatpur Restaurant",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    claimablePresets.forEach { preset ->
                        FilterChip(
                            selected = selectedHotelId == preset.hotelId,
                            onClick = {
                                selectedHotelId = preset.hotelId
                                name = preset.name
                                phone = preset.phone
                                feeText = preset.deliveryFeeInr.toString()
                                minOrderText = preset.minOrderInr.toString()
                                prepTime = preset.prepTimeLabel
                                specialty = preset.specialty
                            },
                            label = { Text(preset.name) },
                            modifier = Modifier.testTag("claim_hotel_${preset.hotelId}")
                        )
                    }
                    FilterChip(
                        selected = selectedHotelId.startsWith("custom_"),
                        onClick = {
                            selectedHotelId = "custom_${ownerUid.take(10)}"
                            name = ""
                            phone = ""
                        },
                        label = { Text("+ New Olatpur Shop") }
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Hotel / Restaurant Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("hotel_name_input")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(10) },
                label = { Text("10-digit Delivery Phone Number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("hotel_phone_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Delivery Fee ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = minOrderText,
                    onValueChange = { minOrderText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Min Order ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = prepTime,
                onValueChange = { prepTime = it },
                label = { Text("Est. Delivery Time") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = specialty,
                onValueChange = { specialty = it },
                label = { Text("Specialty Dishes") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it.trim() },
                label = { Text("Business UPI ID (for Online Payments)") },
                placeholder = { Text("e.g. aryanhotels@okaxis") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("hotel_upi_input")
            )

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { vegAvailable = !vegAvailable }
                ) {
                    Checkbox(checked = vegAvailable, onCheckedChange = { vegAvailable = it })
                    Text("Veg", style = MaterialTheme.typography.bodyMedium)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { nonVegAvailable = !nonVegAvailable }
                ) {
                    Checkbox(checked = nonVegAvailable, onCheckedChange = { nonVegAvailable = it })
                    Text("Non-Veg", style = MaterialTheme.typography.bodyMedium)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Open for delivery right now", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Switch(checked = deliveryOpen, onCheckedChange = { deliveryOpen = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onCancel != null) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Text("Cancel")
                    }
                }
                Button(
                    onClick = {
                        val finalId = if (selectedHotelId.startsWith("custom_")) {
                            name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").take(40).ifBlank { "shop_${ownerUid.take(8)}" }
                        } else {
                            selectedHotelId
                        }
                        onSave(
                            finalId,
                            name.trim(),
                            DeliveryActions.cleanDigits(phone),
                            deliveryOpen,
                            feeText.toIntOrNull()?.coerceIn(0, 100) ?: 10,
                            minOrderText.toIntOrNull()?.coerceIn(0, 1000) ?: 50,
                            prepTime.trim().ifBlank { "25–35 min" },
                            vegAvailable,
                            nonVegAvailable,
                            specialty.trim(),
                            upiId.trim()
                        )
                    },
                    enabled = canSave,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("save_hotel_profile_button")
                ) {
                    Text(if (isSubmitting) "Saving..." else "Save & Go Live", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun HotelKpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun IncomingOrderCard(
    order: DeliveryOrderDoc,
    onCallStudent: () -> Unit,
    onWhatsAppStudent: () -> Unit,
    onUpdateStatus: (OrderStatus) -> Unit,
    onConfirmPaid: () -> Unit
) {
    val status = OrderStatus.safeParse(order.status)
    val payStatus = PaymentStatus.safeParse(order.paymentStatus)
    val timeLabel = remember(order.createdAt) {
        val millis = order.createdAt?.toDate()?.time ?: System.currentTimeMillis()
        SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(millis))
    }

    val statusColor = when (status) {
        OrderStatus.PLACED -> Color(0xFFB45309)
        OrderStatus.ACCEPTED -> Color(0xFF1D4ED8)
        OrderStatus.OUT_FOR_DELIVERY -> Color(0xFF7C3AED)
        OrderStatus.DELIVERED -> Color(0xFF15803D)
        OrderStatus.CANCELLED -> Color(0xFFB91C1C)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("$timeLabel • ${order.paymentMode.replace('_', ' ')}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = order.itemsSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Text(
                        text = "₹${order.totalInr}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.LocationOn, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Text(order.hostelAddress, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            }

            if (order.notes.isNotBlank()) {
                Text(
                    text = "Note: ${order.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Payment Verification Row for Hotel Owner
            if (status != OrderStatus.CANCELLED) {
                val pBg = when (payStatus) {
                    PaymentStatus.UNPAID -> MaterialTheme.colorScheme.surfaceContainerHigh
                    PaymentStatus.PAID_CLAIMED -> Color(0xFFFEF3C7)
                    PaymentStatus.CONFIRMED -> Color(0xFFDCFCE7)
                }
                val pFg = when (payStatus) {
                    PaymentStatus.UNPAID -> MaterialTheme.colorScheme.onSurfaceVariant
                    PaymentStatus.PAID_CLAIMED -> Color(0xFF92400E)
                    PaymentStatus.CONFIRMED -> Color(0xFF166534)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(8.dp), color = pBg) {
                        Text(
                            text = "Payment: ${payStatus.label}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = pFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (payStatus != PaymentStatus.CONFIRMED) {
                        TextButton(
                            onClick = onConfirmPaid,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Confirm Paid", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Call & WhatsApp student
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCallStudent,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Call, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Call ${order.studentPhone.takeLast(4)}")
                }
                OutlinedButton(
                    onClick = onWhatsAppStudent,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("WhatsApp")
                }
            }

            // Order status action buttons
            if (!status.terminal) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (status) {
                        OrderStatus.PLACED -> {
                            TextButton(
                                onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Decline")
                            }
                            Button(
                                onClick = { onUpdateStatus(OrderStatus.ACCEPTED) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("accept_order_${order.id}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Accept Order", fontWeight = FontWeight.Bold)
                            }
                        }

                        OrderStatus.ACCEPTED -> {
                            Button(
                                onClick = { onUpdateStatus(OrderStatus.OUT_FOR_DELIVERY) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dispatch_order_${order.id}")
                            ) {
                                Icon(Icons.Rounded.DeliveryDining, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Out for Delivery", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onUpdateStatus(OrderStatus.DELIVERED) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Delivered")
                            }
                        }

                        OrderStatus.OUT_FOR_DELIVERY -> {
                            Button(
                                onClick = { onUpdateStatus(OrderStatus.DELIVERED) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("deliver_order_${order.id}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Mark Delivered", fontWeight = FontWeight.Bold)
                            }
                        }

                        else -> Unit
                    }
                }
            }
        }
    }
}

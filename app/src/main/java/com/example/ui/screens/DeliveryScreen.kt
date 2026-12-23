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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DeliveryActions
import com.example.data.DeliveryOrderDoc
import com.example.data.OlatpurHotel
import com.example.data.OlatpurHotels
import com.example.data.OrderDietType
import com.example.data.OrderStatus
import com.example.data.PaymentMode
import com.example.data.PaymentStatus
import com.example.ui.viewmodel.DeliveryUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryScreen(
    state: DeliveryUiState,
    userName: String,
    isGuestMode: Boolean,
    onPlaceOrder: (
        hotel: OlatpurHotel,
        studentName: String,
        studentPhone: String,
        hostelAddress: String,
        itemsSummary: String,
        dietType: OrderDietType,
        totalInr: Int,
        paymentMode: PaymentMode,
        notes: String
    ) -> Unit,
    onCancelOrder: (String) -> Unit,
    onUpdatePaymentStatus: (String, PaymentStatus) -> Unit,
    onDismissConfirmation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showOrdersTab by remember { mutableStateOf(false) }
    var activeCheckoutHotel by remember { mutableStateOf<OlatpurHotel?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Olatpur Home Delivery",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "SVNIRTAR campus & hostels • Direct local restaurant orders",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Hero Campus Delivery Banner
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    Color(0xFF194531)
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.DeliveryDining,
                                    contentDescription = "SVNIRTAR delivery",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${state.hotels.size} Olatpur Hotels Ready",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (isGuestMode) {
                                    "Call, WhatsApp or SMS directly. Sign in with Google for live order tracking."
                                } else {
                                    "Place orders in-app with live status, or call / WhatsApp directly."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }
        }

        // Post-order quick send confirmation banner
        if (state.lastPlacedOrderMessage != null && state.lastPlacedHotelPhone != null) {
            item {
                val msg = state.lastPlacedOrderMessage
                val phone = state.lastPlacedHotelPhone
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Order Ready! Confirm Fast:",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = onDismissConfirmation,
                                modifier = Modifier.testTag("dismiss_order_banner")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { DeliveryActions.sendWhatsAppOrder(context, phone, msg) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("confirm_whatsapp_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Chat, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("WhatsApp")
                            }
                            OutlinedButton(
                                onClick = { DeliveryActions.sendSmsOrder(context, phone, msg) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("confirm_sms_button")
                            ) {
                                Icon(Icons.Rounded.Sms, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("SMS")
                            }
                            OutlinedButton(
                                onClick = { DeliveryActions.openDialer(context, phone) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("confirm_call_button")
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = "Call hotel", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Toggle: Hotels vs My Orders
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (!showOrdersTab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showOrdersTab = false }
                        .testTag("delivery_tab_hotels")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Storefront,
                            null,
                            tint = if (!showOrdersTab) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Hotels (${state.hotels.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (!showOrdersTab) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (showOrdersTab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showOrdersTab = true }
                        .testTag("delivery_tab_orders")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.ReceiptLong,
                            null,
                            tint = if (showOrdersTab) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "My Orders (${state.myOrders.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (showOrdersTab) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (!showOrdersTab) {
            items(state.hotels, key = { it.hotelId }) { hotel ->
                HotelDirectoryCard(
                    hotel = hotel,
                    onCall = { DeliveryActions.openDialer(context, hotel.phone) },
                    onWhatsApp = {
                        val starterMsg = DeliveryActions.buildOrderMessage(
                            hotelName = hotel.name,
                            studentName = userName,
                            studentPhone = state.savedStudentPhone.ifBlank { "My Number" },
                            hostelAddress = state.savedHostelAddress,
                            itemsSummary = "Please share today's veg/non-veg menu",
                            totalInr = 0,
                            paymentMode = PaymentMode.CASH_ON_DELIVERY,
                            notes = "Calling from SVNIRTAR OdiBite app"
                        ).replace("• Total: ₹0 (Cash on delivery)\n", "")
                        DeliveryActions.sendWhatsAppOrder(context, hotel.phone, starterMsg)
                    },
                    onOrder = { activeCheckoutHotel = hotel }
                )
            }
        } else {
            if (state.myOrders.isEmpty()) {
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
                                Icons.Rounded.DeliveryDining,
                                null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No delivery orders yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Pick any Olatpur hotel to place your first SVNIRTAR hostel delivery order.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(state.myOrders, key = { it.id }) { order ->
                    StudentOrderCard(
                        order = order,
                        isGuestMode = isGuestMode,
                        onCallHotel = { DeliveryActions.openDialer(context, order.hotelPhone) },
                        onWhatsAppHotel = {
                            val msg = "Hi ${order.hotelName}, checking status of my SVNIRTAR order: ${order.itemsSummary} (₹${order.totalInr}) to ${order.hostelAddress}."
                            DeliveryActions.sendWhatsAppOrder(context, order.hotelPhone, msg)
                        },
                        onPayUpi = {
                            DeliveryActions.openUpiPayment(
                                context = context,
                                upiId = order.hotelUpiId,
                                payeeName = order.hotelName,
                                amountInr = order.totalInr.toInt(),
                                transactionNote = "Order: ${order.itemsSummary.take(40)}"
                            )
                        },
                        onMarkPaid = { onUpdatePaymentStatus(order.id, PaymentStatus.PAID_CLAIMED) },
                        onCancel = { onCancelOrder(order.id) }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    activeCheckoutHotel?.let { hotel ->
        OrderCheckoutSheet(
            hotel = hotel,
            defaultName = userName,
            defaultPhone = state.savedStudentPhone,
            defaultAddress = state.savedHostelAddress,
            isSubmitting = state.isSubmitting,
            onDismiss = { activeCheckoutHotel = null },
            onConfirmOrder = { sName, sPhone, address, summary, diet, total, payMode, notes ->
                onPlaceOrder(hotel, sName, sPhone, address, summary, diet, total, payMode, notes)
                activeCheckoutHotel = null
                showOrdersTab = true
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HotelDirectoryCard(
    hotel: OlatpurHotel,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onOrder: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hotel_card_${hotel.hotelId}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Name + Open/Closed badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = hotel.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = hotel.specialty,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (hotel.deliveryOpen) Color(0xFFDCFCE7) else Color(0xFFFEE2E2)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (hotel.deliveryOpen) Color(0xFF15803D) else Color(0xFFB91C1C))
                        )
                        Text(
                            text = if (hotel.deliveryOpen) "Open" else "Closed",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (hotel.deliveryOpen) Color(0xFF166534) else Color(0xFF991B1B)
                        )
                    }
                }
            }

            // Meta Chips: Phone, Time, Fee, Veg/Non-Veg
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onCall() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Call,
                            contentDescription = "Call ${hotel.name}",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = hotel.phone,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                MetaPill(Icons.Rounded.Schedule, hotel.prepTimeLabel)
                MetaPill(Icons.Rounded.DeliveryDining, "₹${hotel.deliveryFeeInr} fee • Min ₹${hotel.minOrderInr}")
                if (hotel.vegAvailable && hotel.nonVegAvailable) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "Veg & Non-Veg",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Sample menu preview (top 3 items)
            if (hotel.menuItems.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        hotel.menuItems.take(3).forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (item.veg) Color(0xFF15803D) else Color(0xFFB91C1C))
                                    )
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "₹${item.priceInr}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCall,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("call_hotel_${hotel.hotelId}")
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Call", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onWhatsApp,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .heightIn(min = 48.dp)
                        .testTag("whatsapp_hotel_${hotel.hotelId}")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("WhatsApp", maxLines = 1)
                }
                Button(
                    onClick = onOrder,
                    enabled = hotel.deliveryOpen,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .heightIn(min = 48.dp)
                        .testTag("order_hotel_${hotel.hotelId}")
                ) {
                    Text(if (hotel.deliveryOpen) "Order" else "Closed", maxLines = 1, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MetaPill(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StudentOrderCard(
    order: DeliveryOrderDoc,
    isGuestMode: Boolean,
    onCallHotel: () -> Unit,
    onWhatsAppHotel: () -> Unit,
    onPayUpi: () -> Unit,
    onMarkPaid: () -> Unit,
    onCancel: () -> Unit
) {
    val status = OrderStatus.safeParse(order.status)
    val payStatus = PaymentStatus.safeParse(order.paymentStatus)
    val badgeBg = when (status) {
        OrderStatus.PLACED -> MaterialTheme.colorScheme.secondaryContainer
        OrderStatus.ACCEPTED -> Color(0xFFDBEAFE)
        OrderStatus.OUT_FOR_DELIVERY -> Color(0xFFFEF3C7)
        OrderStatus.DELIVERED -> Color(0xFFDCFCE7)
        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer
    }
    val badgeFg = when (status) {
        OrderStatus.PLACED -> MaterialTheme.colorScheme.onSecondaryContainer
        OrderStatus.ACCEPTED -> Color(0xFF1E40AF)
        OrderStatus.OUT_FOR_DELIVERY -> Color(0xFF92400E)
        OrderStatus.DELIVERED -> Color(0xFF166534)
        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.onErrorContainer
    }
    val timeLabel = remember(order.createdAt) {
        val millis = order.createdAt?.toDate()?.time ?: System.currentTimeMillis()
        SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(millis))
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.hotelName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = timeLabel + if (isGuestMode) " • Saved locally" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Text(
                text = order.itemsSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.LocationOn, null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = order.hostelAddress,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "₹${order.totalInr}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            // Online Payment Status & UPI Pay Row
            if (status != OrderStatus.CANCELLED) {
                val payBg = when (payStatus) {
                    PaymentStatus.UNPAID -> MaterialTheme.colorScheme.surfaceContainerHigh
                    PaymentStatus.PAID_CLAIMED -> Color(0xFFFEF3C7)
                    PaymentStatus.CONFIRMED -> Color(0xFFDCFCE7)
                }
                val payFg = when (payStatus) {
                    PaymentStatus.UNPAID -> MaterialTheme.colorScheme.onSurfaceVariant
                    PaymentStatus.PAID_CLAIMED -> Color(0xFF92400E)
                    PaymentStatus.CONFIRMED -> Color(0xFF166534)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(8.dp), color = payBg) {
                        Text(
                            text = payStatus.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = payFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (payStatus == PaymentStatus.UNPAID) {
                        OutlinedButton(
                            onClick = onPayUpi,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Payment, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pay UPI", style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(
                            onClick = onMarkPaid,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("I Paid", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onCallHotel,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Call, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Call")
                }
                TextButton(
                    onClick = onWhatsAppHotel,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("WhatsApp")
                }
                Spacer(Modifier.weight(1f))
                if (status == OrderStatus.PLACED) {
                    TextButton(
                        onClick = onCancel,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("cancel_order_${order.id}")
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun OrderCheckoutSheet(
    hotel: OlatpurHotel,
    defaultName: String,
    defaultPhone: String,
    defaultAddress: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirmOrder: (
        studentName: String,
        studentPhone: String,
        hostelAddress: String,
        itemsSummary: String,
        dietType: OrderDietType,
        totalInr: Int,
        paymentMode: PaymentMode,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val quantities = remember(hotel.hotelId) { mutableStateMapOf<String, Int>() }
    var customItemText by remember { mutableStateOf("") }
    var customItemPrice by remember { mutableIntStateOf(60) }
    var studentName by remember { mutableStateOf(defaultName) }
    var studentPhone by remember { mutableStateOf(defaultPhone) }
    var hostelAddress by remember { mutableStateOf(defaultAddress) }
    var paymentMode by remember { mutableStateOf(PaymentMode.CASH_ON_DELIVERY) }
    var notes by remember { mutableStateOf("") }

    val selectedItems = hotel.menuItems.filter { (quantities[it.id] ?: 0) > 0 }
    val menuSubtotal = selectedItems.sumOf { (quantities[it.id] ?: 0) * it.priceInr }
    val hasCustom = customItemText.trim().length >= 3
    val itemsSubtotal = menuSubtotal + if (hasCustom) customItemPrice else 0
    val grandTotal = if (itemsSubtotal > 0) itemsSubtotal + hotel.deliveryFeeInr else 0
    val canSubmit = itemsSubtotal > 0 && DeliveryActions.cleanDigits(studentPhone).length == 10 && hostelAddress.trim().length >= 3 && !isSubmitting

    val dietType = when {
        selectedItems.isEmpty() -> OrderDietType.VEG
        selectedItems.all { it.veg } -> OrderDietType.VEG
        selectedItems.none { it.veg } -> OrderDietType.NON_VEG
        else -> OrderDietType.MIXED
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Order from ${hotel.name}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Mobile: ${hotel.phone} • Delivery fee ₹${hotel.deliveryFeeInr} • ${hotel.prepTimeLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Menu items picker
            Text(
                text = "Select Dishes",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            hotel.menuItems.forEach { item ->
                val qty = quantities[item.id] ?: 0
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (qty > 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (item.veg) Color(0xFF15803D) else Color(0xFFB91C1C))
                                )
                                Text(item.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                text = "₹${item.priceInr} • ${item.portionNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (qty > 0) {
                                IconButton(
                                    onClick = { quantities[item.id] = (qty - 1).coerceAtLeast(0) },
                                    modifier = Modifier.testTag("qty_minus_${item.id}")
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease ${item.name}")
                                }
                                Text(
                                    text = "$qty",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = { quantities[item.id] = (qty + 1).coerceAtMost(15) },
                                modifier = Modifier.testTag("qty_plus_${item.id}")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add ${item.name}")
                            }
                        }
                    }
                }
            }

            // Optional custom request
            OutlinedTextField(
                value = customItemText,
                onValueChange = { customItemText = it },
                label = { Text("Or type custom item (optional)") },
                placeholder = { Text("e.g., 2x Fish Curry Rice") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (hasCustom) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Approx ₹ for custom item:", style = MaterialTheme.typography.labelMedium)
                    listOf(50, 80, 120).forEach { price ->
                        FilterChip(
                            selected = customItemPrice == price,
                            onClick = { customItemPrice = price },
                            label = { Text("₹$price") }
                        )
                    }
                }
            }

            HorizontalDivider()

            // SVNIRTAR Hostel Address Quick Pick
            Text(
                text = "SVNIRTAR Delivery Address",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OlatpurHotels.hostelAddressPresets.forEach { preset ->
                    FilterChip(
                        selected = hostelAddress.startsWith(preset),
                        onClick = { hostelAddress = preset },
                        label = { Text(preset.removePrefix("SVNIRTAR "), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            OutlinedTextField(
                value = hostelAddress,
                onValueChange = { hostelAddress = it },
                label = { Text("Hostel / Block / Room No.") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("checkout_address_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = studentName,
                    onValueChange = { studentName = it },
                    label = { Text("Your Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = studentPhone,
                    onValueChange = { studentPhone = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("10-digit Mobile") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("checkout_phone_input")
                )
            }

            // Payment mode
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PaymentMode.entries.forEach { mode ->
                    FilterChip(
                        selected = paymentMode == mode,
                        onClick = { paymentMode = mode },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Note for kitchen / delivery (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Total & Submit
            Button(
                onClick = {
                    val summaryParts = buildList {
                        selectedItems.forEach { item ->
                            val q = quantities[item.id] ?: 0
                            add("${q}x ${item.name}")
                        }
                        if (hasCustom) add(customItemText.trim())
                    }
                    onConfirmOrder(
                        studentName.trim().ifBlank { "Student" },
                        DeliveryActions.cleanDigits(studentPhone),
                        hostelAddress.trim(),
                        summaryParts.joinToString(", "),
                        dietType,
                        grandTotal,
                        paymentMode,
                        notes.trim()
                    )
                },
                enabled = canSubmit,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("place_order_submit_button")
            ) {
                Text(
                    text = if (grandTotal > 0) "Place Delivery Order • ₹$grandTotal"
                    else "Select an item to order",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

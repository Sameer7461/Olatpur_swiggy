package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object DeliveryActions {

    fun cleanDigits(rawPhone: String): String =
        rawPhone.filter { it.isDigit() }.takeLast(10)

    fun openDialer(context: Context, phone: String) {
        val digits = cleanDigits(phone)
        if (digits.length != 10) {
            Toast.makeText(context, "Invalid mobile number", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Call $digits from your phone dialer", Toast.LENGTH_LONG).show()
        }
    }

    fun sendSmsOrder(context: Context, phone: String, message: String) {
        val digits = cleanDigits(phone)
        if (digits.length != 10) {
            Toast.makeText(context, "Invalid mobile number", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$digits")).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            openDialer(context, digits)
        }
    }

    fun sendWhatsAppOrder(context: Context, phone: String, message: String) {
        val digits = cleanDigits(phone)
        if (digits.length != 10) {
            Toast.makeText(context, "Invalid mobile number", Toast.LENGTH_SHORT).show()
            return
        }
        val encoded = Uri.encode(message)
        val uri = Uri.parse("https://wa.me/91$digits?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "WhatsApp unavailable, opening SMS instead", Toast.LENGTH_SHORT).show()
            sendSmsOrder(context, digits, message)
        }
    }

    fun buildOrderMessage(
        hotelName: String,
        studentName: String,
        studentPhone: String,
        hostelAddress: String,
        itemsSummary: String,
        totalInr: Int,
        paymentMode: PaymentMode,
        notes: String
    ): String = buildString {
        appendLine("Namaskar $hotelName,")
        appendLine("SVNIRTAR Olatpur Home Delivery Order:")
        appendLine("• Items: $itemsSummary")
        appendLine("• Total: ₹$totalInr (${paymentMode.label})")
        appendLine("• Drop: $hostelAddress")
        appendLine("• Student: $studentName ($studentPhone)")
        if (notes.isNotBlank()) {
            appendLine("• Note: ${notes.trim()}")
        }
    }.trim()

    fun isValidUpiId(upiId: String): Boolean {
        val trimmed = upiId.trim()
        return trimmed.length in 5..80 && trimmed.contains('@') && !trimmed.contains(' ')
    }

    fun openUpiPayment(
        context: Context,
        upiId: String,
        payeeName: String,
        amountInr: Int,
        transactionNote: String
    ): Boolean {
        val cleanUpi = upiId.trim()
        if (!isValidUpiId(cleanUpi)) {
            Toast.makeText(
                context,
                "Add a valid UPI ID (example: hotel@okaxis) or pay using the hotel's mobile number in GPay/PhonePe.",
                Toast.LENGTH_LONG
            ).show()
            return false
        }
        val uri = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", cleanUpi)
            .appendQueryParameter("pn", payeeName.trim().take(60))
            .appendQueryParameter("am", amountInr.coerceAtLeast(1).toString())
            .appendQueryParameter("cu", "INR")
            .appendQueryParameter("tn", transactionNote.trim().take(60))
            .build()
        val intent = Intent(Intent.ACTION_VIEW, uri)
        val chooser = Intent.createChooser(intent, "Pay ₹$amountInr via UPI").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "No UPI app found. Pay ₹$amountInr to $cleanUpi in GPay, PhonePe, or Paytm.",
                Toast.LENGTH_LONG
            ).show()
            false
        }
    }
}

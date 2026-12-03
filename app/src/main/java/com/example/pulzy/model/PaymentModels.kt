package com.example.pulzy.model

import java.util.Date

enum class PaymentStatus { REGISTERED, CONFIRMED, REJECTED }
data class Payment(
    val id: String,
    val reservationId: String,
    val payerId: String,
    val reference: String,
    val amountCents: Int,
    val status: PaymentStatus = PaymentStatus.REGISTERED
)
data class PaymentReceipt(
    val id: String,
    val paymentId: String,
    val reservationId: String,
    val reference: String,
    val amountCents: Int,
    val issuedAt: Date
)

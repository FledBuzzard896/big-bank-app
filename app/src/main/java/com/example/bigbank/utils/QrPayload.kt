package com.example.bigbank.utils

import android.net.Uri

data class QrPaymentPayload(
    val serviceName: String,
    val details: String,
    val amount: String
)

object QrPayloadCodec {
    fun encode(payload: QrPaymentPayload): String {
        return Uri.Builder()
            .scheme("bigbank")
            .authority("pay")
            .appendQueryParameter("service", payload.serviceName)
            .appendQueryParameter("details", payload.details)
            .appendQueryParameter("amount", payload.amount)
            .build()
            .toString()
    }

    fun decode(raw: String): QrPaymentPayload? {
        val uri = Uri.parse(raw)
        if (uri.scheme != "bigbank" || uri.host != "pay") return null

        val service = uri.getQueryParameter("service") ?: return null
        val details = uri.getQueryParameter("details") ?: ""
        val amount = uri.getQueryParameter("amount") ?: ""

        return QrPaymentPayload(
            serviceName = service,
            details = details,
            amount = amount
        )
    }
}
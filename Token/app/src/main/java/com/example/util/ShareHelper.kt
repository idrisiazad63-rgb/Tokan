package com.example.util

import android.content.Context
import android.content.Intent
import com.example.data.QueueToken

object ShareHelper {
    fun shareTokenWithFamily(context: Context, token: QueueToken, isHindi: Boolean) {
        val text = if (isHindi) {
            """
            SmartToken 360 - डिजिटल टोकन विवरण
            केंद्र: ${token.businessName}
            टोकन नंबर: ${token.tokenCode}
            सेवा: ${token.serviceName}
            समय स्लॉट: ${token.slotLabel}
            काउंटर: ${token.counterNumber}
            स्थिति: ${token.statusEnum.labelHi}
            अनुमानित प्रतीक्षा: ~${token.estimatedWaitMinutes} मिनट (अनुमान है, गारंटी नहीं)
            """.trimIndent()
        } else {
            """
            SmartToken 360 - Digital Token Details
            Place: ${token.businessName}
            Token No: ${token.tokenCode}
            Service: ${token.serviceName}
            Slot: ${token.slotLabel}
            Counter: ${token.counterNumber}
            Status: ${token.statusEnum.labelEn}
            Est. Wait: ~${token.estimatedWaitMinutes} min (estimate, not guaranteed)
            """.trimIndent()
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "SmartToken 360: ${token.tokenCode}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Token with Family"))
    }
}

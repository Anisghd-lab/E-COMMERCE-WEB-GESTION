package com.novastore.admin.agent

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import com.novastore.admin.data.Order
import java.net.URLEncoder

object WhatsAppAgent {

    fun formatAlgerianPhone(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        return if (digits.startsWith("0")) {
            "213" + digits.substring(1)
        } else if (digits.startsWith("213")) {
            digits
        } else {
            "213$digits"
        }
    }

    fun buildConfirmationMessage(order: Order): String {
        val totalFormatted = String.format("%,d", order.totalPriceDA).replace(',', ' ')
        return """
Salam ${order.customerName} !
Ici le service confirmation officiel de NOVA STORE Algérie. 🇩🇿

Nous confirmons la réception de votre commande :
📦 Articles : Commande #${order.id.take(8)}
💵 Montant total : $totalFormatted DA (Paiement à la livraison)
🚚 Destination : ${order.wilaya}${if (!order.commune.isNullOrBlank()) " (${order.commune})" else ""}
📍 Adresse : ${order.address}
⚡ Délai : Livraison Express 69 Wilayas en 24h à 48h.

Pouvez-vous nous confirmer votre commande et votre disponibilité pour la réception du colis ?
Répondez simplement par "OUI" pour valider l'expédition immédiate.
Merci de votre confiance !
        """.trimIndent()
    }

    fun isWhatsAppInstalled(context: Context): Boolean {
        val pm = context.packageManager
        val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in packages) {
            try {
                pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES)
                return true
            } catch (_: PackageManager.NameNotFoundException) {
            }
        }
        return false
    }

    fun launchWhatsAppConfirmation(
        context: Context,
        order: Order,
        onNoWhatsApp: () -> Unit
    ) {
        val intlPhone = formatAlgerianPhone(order.customerPhone)
        val text = buildConfirmationMessage(order)
        val encodedText = URLEncoder.encode(text, "UTF-8")
        val uri = Uri.parse("https://api.whatsapp.com/send?phone=$intlPhone&text=$encodedText")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        if (isWhatsAppInstalled(context)) {
            try {
                intent.setPackage("com.whatsapp")
                context.startActivity(intent)
            } catch (_: Exception) {
                try {
                    intent.setPackage("com.whatsapp.w4b")
                    context.startActivity(intent)
                } catch (_: Exception) {
                    onNoWhatsApp()
                }
            }
        } else {
            // WhatsApp is not installed on device or customer not registered
            onNoWhatsApp()
        }
    }

    fun callCustomer(context: Context, phoneNumber: String) {
        val clean = phoneNumber.filter { it.isDigit() }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }
}

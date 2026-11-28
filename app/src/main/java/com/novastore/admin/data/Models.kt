package com.novastore.admin.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class Product(
    val id: String,
    val slug: String? = null,
    val title: String,
    @SerialName("anime_badge") val badge: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("price_da") val priceDA: Int = 0,
    @SerialName("original_price_da") val originalPriceDA: Int = 0,
    @SerialName("stock_quantity") val stockQuantity: Int = 0,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("hoodie_color") val hoodieColor: String? = null,
    @SerialName("accent_color") val accentColor: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("display_order") val displayOrder: Int = 0
)

@Serializable
data class OrderItem(
    val title: String = "",
    val variant: String = "Standard",
    val quantity: Int = 1,
    @SerialName("priceDA") val priceDA: Int = 0
)

@Serializable
data class Order(
    val id: String,
    @SerialName("customer_name") val customerName: String,
    @SerialName("customer_phone") val customerPhone: String,
    val wilaya: String,
    val commune: String? = null,
    val address: String,
    val items: JsonElement? = null,
    @SerialName("total_price_da") val totalPriceDA: Int = 0,
    val status: String = "pending",
    @SerialName("whatsapp_status") val whatsappStatus: String = "pending",
    @SerialName("call_required") val callRequired: Boolean = false,
    @SerialName("agent_notes") val agentNotes: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

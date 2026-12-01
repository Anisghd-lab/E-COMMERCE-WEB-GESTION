package com.novastore.admin.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class StoreSettings(
    val id: String,
    @SerialName("store_name") val storeName: String = "NOVA_STORE",
    @SerialName("primary_color") val primaryColor: String = "#38bdf8",
    @SerialName("bg_depth_color") val bgDepthColor: String = "#03131e",
    @SerialName("whatsapp_phone") val whatsappPhone: String = "213550000000",
    @SerialName("r2_public_url") val r2PublicUrl: String = ""
)

@Serializable
data class Product(
    val id: String,
    val slug: String? = null,
    @SerialName("category_slug") val categorySlug: String = "hightech",
    val badge: String = "NOUVEAU",
    val title: String,
    val description: String? = null,
    @SerialName("price_da") val priceDA: Int = 0,
    @SerialName("original_price_da") val originalPriceDA: Int = 0,
    @SerialName("stock_quantity") val stockQuantity: Int = 0,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("gallery_urls") val galleryUrls: JsonElement? = null,
    @SerialName("accent_color") val accentColor: String? = "#38bdf8",
    @SerialName("is_featured") val isFeatured: Boolean = false,
    @SerialName("is_flash_sale") val isFlashSale: Boolean = false,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("display_order") val displayOrder: Int = 0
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

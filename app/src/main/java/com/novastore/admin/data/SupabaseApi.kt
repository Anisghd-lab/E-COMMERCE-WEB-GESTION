package com.novastore.admin.data

import com.novastore.admin.config.ClientConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import java.util.concurrent.TimeUnit

object SupabaseApi {
    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val mediaTypeJson = "application/json; charset=utf-8".toMediaType()

    private fun baseReq(path: String): Request.Builder = Request.Builder()
        .url("${ClientConfig.SUPABASE_URL.trimEnd('/')}/rest/v1/$path")
        .header("apikey", ClientConfig.SUPABASE_ANON_KEY)
        .header("Authorization", "Bearer ${ClientConfig.SUPABASE_ANON_KEY}")

    suspend fun getProducts(): Result<List<Product>> = withContext(Dispatchers.IO) {
        try {
            val res = client.newCall(
                baseReq("products?select=*&order=display_order.asc,created_at.desc").get().build()
            ).execute()
            if (!res.isSuccessful) {
                return@withContext Result.failure(Exception("HTTP ${res.code}: ${res.message}"))
            }
            val body = res.body?.string() ?: "[]"
            Result.success(jsonParser.decodeFromString<List<Product>>(body))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProduct(
        productId: String,
        newPriceDA: Int,
        newOrigPriceDA: Int,
        newStock: Int,
        imageUrl: String? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val payload = buildJsonObject {
                put("price_da", newPriceDA)
                put("original_price_da", newOrigPriceDA)
                put("stock_quantity", newStock)
                if (!imageUrl.isNullOrBlank()) {
                    put("image_url", imageUrl)
                    put("photo_url", imageUrl)
                }
            }.toString()

            val res = client.newCall(
                baseReq("products?id=eq.$productId")
                    .header("Prefer", "return=minimal")
                    .patch(payload.toRequestBody(mediaTypeJson))
                    .build()
            ).execute()
            Result.success(res.isSuccessful)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createProduct(
        title: String,
        badge: String,
        categorySlug: String,
        description: String,
        priceDA: Int,
        origPriceDA: Int,
        stock: Int,
        imageUrl: String?
    ): Result<Product> = withContext(Dispatchers.IO) {
        try {
            val slug = title.lowercase()
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-') + "-" + UUID.randomUUID().toString().take(4)

            val payload = buildJsonObject {
                put("slug", slug)
                put("category_slug", categorySlug)
                put("badge", badge.ifBlank { "NOUVEAU PRODUIT" })
                put("title", title)
                put("description", description)
                put("price_da", priceDA)
                put("original_price_da", origPriceDA.coerceAtLeast(priceDA))
                put("stock_quantity", stock)
                put("is_active", true)
                put("is_featured", false)
                if (!imageUrl.isNullOrBlank()) {
                    put("image_url", imageUrl)
                    put("photo_url", imageUrl)
                }
            }.toString()

            val res = client.newCall(
                baseReq("products")
                    .header("Prefer", "return=representation")
                    .post(payload.toRequestBody(mediaTypeJson))
                    .build()
            ).execute()
            val bodyStr = res.body?.string() ?: "[]"
            if (!res.isSuccessful) {
                return@withContext Result.failure(Exception("HTTP ${res.code}: $bodyStr"))
            }
            val created = jsonParser.decodeFromString<List<Product>>(bodyStr).firstOrNull()
                ?: return@withContext Result.failure(Exception("Produit créé mais non retourné"))
            Result.success(created)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getStoreSettings(): Result<StoreSettings?> = withContext(Dispatchers.IO) {
        try {
            val res = client.newCall(baseReq("store_settings?select=*&limit=1").get().build()).execute()
            if (!res.isSuccessful) return@withContext Result.success(null)
            val body = res.body?.string() ?: "[]"
            Result.success(jsonParser.decodeFromString<List<StoreSettings>>(body).firstOrNull())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateStoreSettings(
        settingsId: String,
        storeName: String,
        primaryColor: String,
        whatsappPhone: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val payload = buildJsonObject {
                put("store_name", storeName)
                put("primary_color", primaryColor)
                put("whatsapp_phone", whatsappPhone)
            }.toString()

            val res = client.newCall(
                baseReq("store_settings?id=eq.$settingsId")
                    .header("Prefer", "return=minimal")
                    .patch(payload.toRequestBody(mediaTypeJson))
                    .build()
            ).execute()
            Result.success(res.isSuccessful)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getOrders(): Result<List<Order>> = withContext(Dispatchers.IO) {
        try {
            val res = client.newCall(
                baseReq("orders?select=*&order=created_at.desc").get().build()
            ).execute()
            if (!res.isSuccessful) {
                return@withContext Result.failure(Exception("HTTP ${res.code}: ${res.message}"))
            }
            val body = res.body?.string() ?: "[]"
            Result.success(jsonParser.decodeFromString<List<Order>>(body))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, status: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val payload = buildJsonObject { put("status", status) }.toString()
            val res = client.newCall(
                baseReq("orders?id=eq.$orderId")
                    .header("Prefer", "return=minimal")
                    .patch(payload.toRequestBody(mediaTypeJson))
                    .build()
            ).execute()
            Result.success(res.isSuccessful)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun flagOrderNoWhatsApp(orderId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val payload = buildJsonObject {
                put("whatsapp_status", "no_whatsapp")
                put("call_required", true)
                put("agent_notes", "Client non inscrit sur WhatsApp -> Appel téléphonique requis")
            }.toString()

            val res = client.newCall(
                baseReq("orders?id=eq.$orderId")
                    .header("Prefer", "return=minimal")
                    .patch(payload.toRequestBody(mediaTypeJson))
                    .build()
            ).execute()
            Result.success(res.isSuccessful)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

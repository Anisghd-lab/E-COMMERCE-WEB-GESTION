package com.novastore.admin.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

object SupabaseApi {
    private const val SUPABASE_URL = "https://hihqkfltbirmgueaiiby.supabase.co"
    private const val ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImhpaHFrZmx0YmlybWd1ZWFpaWJ5Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTU4ODQzNzMsImV4cCI6MjExMTQ2MDM3M30.q5Q3v07i4INLV7rsMempZzL485qKESLcjBss1rFz_l4"

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val mediaTypeJson = "application/json; charset=utf-8".toMediaType()

    suspend fun getProducts(): Result<List<Product>> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("$SUPABASE_URL/rest/v1/products?select=*&order=display_order.asc")
                .header("apikey", ANON_KEY)
                .header("Authorization", "Bearer $ANON_KEY")
                .get()
                .build()

            val res = client.newCall(req).execute()
            if (!res.isSuccessful) {
                return@withContext Result.failure(Exception("HTTP ${res.code}: ${res.message}"))
            }
            val body = res.body?.string() ?: "[]"
            val list = jsonParser.decodeFromString<List<Product>>(body)
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProduct(
        productId: String,
        newPriceDA: Int,
        newOrigPriceDA: Int,
        newStock: Int
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val payload = buildJsonObject {
                put("price_da", newPriceDA)
                put("original_price_da", newOrigPriceDA)
                put("stock_quantity", newStock)
            }.toString()

            val req = Request.Builder()
                .url("$SUPABASE_URL/rest/v1/products?id=eq.$productId")
                .header("apikey", ANON_KEY)
                .header("Authorization", "Bearer $ANON_KEY")
                .header("Prefer", "return=minimal")
                .patch(payload.toRequestBody(mediaTypeJson))
                .build()

            val res = client.newCall(req).execute()
            Result.success(res.isSuccessful)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getOrders(): Result<List<Order>> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("$SUPABASE_URL/rest/v1/orders?select=*&order=created_at.desc")
                .header("apikey", ANON_KEY)
                .header("Authorization", "Bearer $ANON_KEY")
                .get()
                .build()

            val res = client.newCall(req).execute()
            if (!res.isSuccessful) {
                return@withContext Result.failure(Exception("HTTP ${res.code}: ${res.message}"))
            }
            val body = res.body?.string() ?: "[]"
            val list = jsonParser.decodeFromString<List<Order>>(body)
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        orderId: String,
        status: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val payload = buildJsonObject {
                put("status", status)
            }.toString()

            val req = Request.Builder()
                .url("$SUPABASE_URL/rest/v1/orders?id=eq.$orderId")
                .header("apikey", ANON_KEY)
                .header("Authorization", "Bearer $ANON_KEY")
                .header("Prefer", "return=minimal")
                .patch(payload.toRequestBody(mediaTypeJson))
                .build()

            val res = client.newCall(req).execute()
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

            val req = Request.Builder()
                .url("$SUPABASE_URL/rest/v1/orders?id=eq.$orderId")
                .header("apikey", ANON_KEY)
                .header("Authorization", "Bearer $ANON_KEY")
                .header("Prefer", "return=minimal")
                .patch(payload.toRequestBody(mediaTypeJson))
                .build()

            val res = client.newCall(req).execute()
            Result.success(res.isSuccessful)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

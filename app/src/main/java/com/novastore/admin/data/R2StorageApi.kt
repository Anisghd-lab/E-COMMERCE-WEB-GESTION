package com.novastore.admin.data

import android.content.Context
import android.net.Uri
import com.novastore.admin.config.ClientConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import java.util.concurrent.TimeUnit

@Serializable
data class R2UploadResponse(
    val success: Boolean = false,
    val key: String = "",
    val url: String = "",
    val workerUrl: String = "",
    val error: String? = null
)

object R2StorageApi {
    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    /**
     * Téléverse une photo sélectionnée depuis le téléphone vers le bucket Cloudflare R2 (10 Go)
     * via le Worker sécurisé et retourne directement son URL publique CDN.
     */
    suspend fun uploadImageFromUri(
        context: Context,
        uri: Uri,
        folder: String = "products"
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(uri) ?: "image/jpeg"
            val ext = when {
                mimeType.contains("webp") -> "webp"
                mimeType.contains("png") -> "png"
                else -> "jpg"
            }

            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(Exception("Impossible de lire l'image sélectionnée"))

            val key = "$folder/${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(8)}.$ext"
            val url = "${ClientConfig.R2_WORKER_URL.trimEnd('/')}/upload?key=$key"

            val req = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer ${ClientConfig.R2_UPLOAD_TOKEN}")
                .header("X-Filename", "upload.$ext")
                .post(bytes.toRequestBody(mimeType.toMediaTypeOrNull()))
                .build()

            val res = client.newCall(req).execute()
            val bodyStr = res.body?.string() ?: "{}"
            if (!res.isSuccessful) {
                return@withContext Result.failure(Exception("Erreur R2 HTTP ${res.code}: $bodyStr"))
            }

            val parsed = jsonParser.decodeFromString<R2UploadResponse>(bodyStr)
            if (parsed.success && parsed.url.isNotBlank()) {
                Result.success(parsed.url)
            } else {
                Result.failure(Exception(parsed.error ?: "Réponse R2 invalide"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

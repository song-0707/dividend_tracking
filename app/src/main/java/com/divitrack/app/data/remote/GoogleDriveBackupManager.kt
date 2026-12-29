package com.divitrack.app.data.remote

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class DriveBackupMetadata(
    val fileId: String,
    val name: String,
    val modifiedTime: String,
    val sizeBytes: Long
)

sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String, val accountEmail: String?) : DriveAuthOutcome
    data class NeedsConsent(val intentSender: IntentSender) : DriveAuthOutcome
    data class Error(val message: String, val isOAuthConfigError: Boolean = false) : DriveAuthOutcome
}

class GoogleDriveBackupManager(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class DriveFileListResponse(
        val files: List<DriveFileItem> = emptyList()
    )

    @Serializable
    private data class DriveFileItem(
        val id: String = "",
        val name: String = "",
        val modifiedTime: String = "",
        val size: String? = null
    )

    @Serializable
    private data class UserInfoResponse(
        val email: String? = null
    )

    companion object {
        const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
        const val EMAIL_SCOPE = "https://www.googleapis.com/auth/userinfo.email"
        const val BACKUP_FILE_NAME = "divitrack_backup.json"
    }

    suspend fun requestAuthorization(): DriveAuthOutcome = withContext(Dispatchers.IO) {
        try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DRIVE_APPDATA_SCOPE), Scope(EMAIL_SCOPE)))
                .build()
            val result = Identity.getAuthorizationClient(context)
                .authorize(request)
                .await()

            if (result.hasResolution()) {
                val pendingIntent = result.pendingIntent
                if (pendingIntent != null) {
                    DriveAuthOutcome.NeedsConsent(pendingIntent.intentSender)
                } else {
                    DriveAuthOutcome.Error("Authorization resolution unavailable")
                }
            } else {
                val token = result.accessToken
                if (token.isNullOrBlank()) {
                    DriveAuthOutcome.Error("Empty Google OAuth access token")
                } else {
                    val email = fetchUserEmailOrNull(token)
                    DriveAuthOutcome.Authorized(accessToken = token, accountEmail = email)
                }
            }
        } catch (e: ApiException) {
            // Status code 10 (DEVELOPER_ERROR) typically indicates missing OAuth Client ID / SHA-1 config
            val isConfigError = e.statusCode == 10 || e.statusCode == 12500
            DriveAuthOutcome.Error(
                message = "Google Play Services Auth error (${e.statusCode}): ${e.localizedMessage ?: "Configuration required"}",
                isOAuthConfigError = isConfigError
            )
        } catch (e: Exception) {
            DriveAuthOutcome.Error(e.localizedMessage ?: "Failed to authorize Google Drive")
        }
    }

    suspend fun handleAuthorizationIntent(data: Intent?): DriveAuthOutcome = withContext(Dispatchers.IO) {
        if (data == null) {
            return@withContext DriveAuthOutcome.Error("Authorization canceled")
        }
        try {
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (token.isNullOrBlank()) {
                DriveAuthOutcome.Error("No access token granted")
            } else {
                val email = fetchUserEmailOrNull(token)
                DriveAuthOutcome.Authorized(accessToken = token, accountEmail = email)
            }
        } catch (e: ApiException) {
            val isConfigError = e.statusCode == 10 || e.statusCode == 12500
            DriveAuthOutcome.Error(
                message = "Google Auth error (${e.statusCode}): ${e.localizedMessage ?: "Unknown error"}",
                isOAuthConfigError = isConfigError
            )
        } catch (e: Exception) {
            DriveAuthOutcome.Error(e.localizedMessage ?: "Failed to parse authorization result")
        }
    }

    suspend fun getLatestBackupMetadata(accessToken: String): Result<DriveBackupMetadata?> = withContext(Dispatchers.IO) {
        runCatching {
            val query = "name='$BACKUP_FILE_NAME' and trashed=false"
            val encodedQuery = java.net.URLEncoder.encode(query, "UTF-8")
            val url = "https://www.googleapis.com/drive/v3/files" +
                "?spaces=appDataFolder" +
                "&q=$encodedQuery" +
                "&fields=files(id,name,modifiedTime,size)" +
                "&orderBy=modifiedTime+desc" +
                "&pageSize=1"

            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $accessToken")
                .header("Accept", "application/json")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Drive list failed: HTTP ${response.code} ${response.body?.string().orEmpty()}")
                }
                val body = response.body?.string().orEmpty()
                val parsed = json.decodeFromString<DriveFileListResponse>(body)
                val first = parsed.files.firstOrNull() ?: return@runCatching null
                DriveBackupMetadata(
                    fileId = first.id,
                    name = first.name,
                    modifiedTime = first.modifiedTime,
                    sizeBytes = first.size?.toLongOrNull() ?: 0L
                )
            }
        }
    }

    suspend fun uploadBackupJson(accessToken: String, payloadJson: String): Result<DriveBackupMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = getLatestBackupMetadata(accessToken).getOrNull()
            if (existing != null) {
                updateExistingFile(accessToken, existing.fileId, payloadJson)
            } else {
                createNewAppDataFile(accessToken, payloadJson)
            }
        }
    }

    suspend fun downloadBackupJson(accessToken: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = getLatestBackupMetadata(accessToken).getOrThrow()
                ?: error("NO_BACKUP_FOUND")

            val url = "https://www.googleapis.com/drive/v3/files/${existing.fileId}?alt=media"
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Drive download failed: HTTP ${response.code}")
                }
                response.body?.string() ?: error("Empty backup payload")
            }
        }
    }

    private fun updateExistingFile(
        accessToken: String,
        fileId: String,
        payloadJson: String
    ): DriveBackupMetadata {
        val url = "https://www.googleapis.com/upload/drive/v3/files/$fileId" +
            "?uploadType=media&fields=id,name,modifiedTime,size"
        val body = payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType())

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .patch(body)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Drive update failed: HTTP ${response.code} ${response.body?.string().orEmpty()}")
            }
            val item = json.decodeFromString<DriveFileItem>(response.body?.string().orEmpty())
            return DriveBackupMetadata(
                fileId = item.id,
                name = item.name,
                modifiedTime = item.modifiedTime,
                sizeBytes = item.size?.toLongOrNull() ?: payloadJson.toByteArray().size.toLong()
            )
        }
    }

    private fun createNewAppDataFile(
        accessToken: String,
        payloadJson: String
    ): DriveBackupMetadata {
        val boundary = "divitrack_boundary_${System.currentTimeMillis()}"
        val metadataJson = """{"name":"$BACKUP_FILE_NAME","parents":["appDataFolder"],"mimeType":"application/json"}"""

        val multipartBody = buildString {
            append("--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadataJson)
            append("\r\n--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(payloadJson)
            append("\r\n--$boundary--")
        }

        val url = "https://www.googleapis.com/upload/drive/v3/files" +
            "?uploadType=multipart&fields=id,name,modifiedTime,size"
        val body = multipartBody.toRequestBody("multipart/related; boundary=$boundary".toMediaType())

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Drive create failed: HTTP ${response.code} ${response.body?.string().orEmpty()}")
            }
            val item = json.decodeFromString<DriveFileItem>(response.body?.string().orEmpty())
            return DriveBackupMetadata(
                fileId = item.id,
                name = item.name,
                modifiedTime = item.modifiedTime,
                sizeBytes = item.size?.toLongOrNull() ?: payloadJson.toByteArray().size.toLong()
            )
        }
    }

    private fun fetchUserEmailOrNull(accessToken: String): String? {
        return runCatching {
            val request = Request.Builder()
                .url("https://www.googleapis.com/oauth2/v2/userinfo")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                json.decodeFromString<UserInfoResponse>(resp.body?.string().orEmpty()).email
            }
        }.getOrNull()
    }
}

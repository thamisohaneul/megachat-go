package com.example.backup

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

class DriveAuthExpiredException(message: String = "Google Drive authorization expired. Please reconnect.") : Exception(message)
class DriveQuotaExceededException(message: String = "Google Drive storage is full.") : Exception(message)

data class DriveAccountInfo(
    val email: String,
    val displayName: String,
    val avatarUrl: String
)

data class DriveBackupFileMeta(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val modifiedTime: String
)

sealed class DriveAuthInitResult {
    data class Authorized(val accessToken: String) : DriveAuthInitResult()
    data class NeedsResolution(val pendingIntent: android.app.PendingIntent) : DriveAuthInitResult()
    data class Failed(val message: String) : DriveAuthInitResult()
}

object GoogleDriveAppDataClient {
    private const val TAG = "GoogleDriveAppData"
    const val SCOPE_DRIVE_APPDATA = "https://www.googleapis.com/auth/drive.appdata"
    const val BACKUP_FILE_NAME = "backup.enc"
    private const val BACKUP_TEMP_NAME = "backup.enc.tmp"

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun buildAuthorizationRequest(): AuthorizationRequest {
        return AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(SCOPE_DRIVE_APPDATA)))
            .build()
    }

    suspend fun requestDriveAuthorization(activity: Activity): DriveAuthInitResult {
        return suspendCancellableCoroutine { cont ->
            runCatching {
                Identity.getAuthorizationClient(activity)
                    .authorize(buildAuthorizationRequest())
                    .addOnSuccessListener { result ->
                        if (!cont.isActive) return@addOnSuccessListener
                        val pending = result.pendingIntent
                        val token = result.accessToken
                        when {
                            result.hasResolution() && pending != null ->
                                cont.resume(DriveAuthInitResult.NeedsResolution(pending))
                            !token.isNullOrBlank() ->
                                cont.resume(DriveAuthInitResult.Authorized(token))
                            else ->
                                cont.resume(DriveAuthInitResult.Failed("Google Drive permission was not granted"))
                        }
                    }
                    .addOnFailureListener { e ->
                        if (!cont.isActive) return@addOnFailureListener
                        Log.w(TAG, "Drive authorize failed: ${e.message}", e)
                        cont.resume(
                            DriveAuthInitResult.Failed(
                                e.localizedMessage?.takeIf { it.isNotBlank() }
                                    ?: "Could not connect Google Drive on this device"
                            )
                        )
                    }
            }.onFailure { e ->
                if (cont.isActive) {
                    cont.resume(DriveAuthInitResult.Failed(e.localizedMessage ?: "Google Play Services unavailable"))
                }
            }
        }
    }

    suspend fun clearCachedToken(context: Context, accessToken: String) = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) return@withContext
        runCatching {
            @Suppress("DEPRECATION")
            GoogleAuthUtil.clearToken(context.applicationContext, accessToken)
        }
        runCatching {
            val formBody = "token=${java.net.URLEncoder.encode(accessToken, "UTF-8")}"
                .toRequestBody("application/x-www-form-urlencoded".toMediaType())
            val req = Request.Builder()
                .url("https://oauth2.googleapis.com/revoke")
                .post(formBody)
                .build()
            httpClient.newCall(req).execute().close()
        }
        Unit
    }

    suspend fun fetchDriveUserProfile(accessToken: String): Result<DriveAccountInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/about?fields=user(emailAddress,displayName,photoLink)")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.code == 401) throw DriveAuthExpiredException()
                if (!resp.isSuccessful) error("Failed to verify Google account (HTTP ${resp.code})")
                val root = json.parseToJsonElement(body).jsonObject
                val userObj = root["user"]?.jsonObject ?: error("Missing Google user profile")
                val email = userObj["emailAddress"]?.jsonPrimitive?.content.orEmpty().trim()
                val name = userObj["displayName"]?.jsonPrimitive?.content.orEmpty().trim()
                val photo = userObj["photoLink"]?.jsonPrimitive?.content.orEmpty().trim()
                if (email.isBlank()) error("Could not read Google account email")
                DriveAccountInfo(email = email, displayName = name, avatarUrl = photo)
            }
        }
    }

    suspend fun findAppDataBackupFiles(accessToken: String, fileName: String = BACKUP_FILE_NAME): Result<List<DriveBackupFileMeta>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val query = java.net.URLEncoder.encode("name='$fileName' and trashed=false", "UTF-8")
                val url = "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$query&fields=files(id,name,size,modifiedTime)"
                val req = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (resp.code == 401) throw DriveAuthExpiredException()
                    if (!resp.isSuccessful) error("Could not check Google Drive backups (HTTP ${resp.code})")
                    val arr = json.parseToJsonElement(body).jsonObject["files"]?.jsonArray ?: return@runCatching emptyList()
                    arr.mapNotNull { el ->
                        val obj = el.jsonObject
                        val id = obj["id"]?.jsonPrimitive?.content.orEmpty()
                        if (id.isBlank()) null else DriveBackupFileMeta(
                            id = id,
                            name = obj["name"]?.jsonPrimitive?.content.orEmpty(),
                            sizeBytes = obj["size"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L,
                            modifiedTime = obj["modifiedTime"]?.jsonPrimitive?.content.orEmpty()
                        )
                    }
                }
            }
        }

    suspend fun uploadAppDataBackup(
        accessToken: String,
        encryptedBytes: ByteArray,
        onProgress: ((uploaded: Long, total: Long) -> Unit)? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            // 1. Clean any leftover temp files first
            findAppDataBackupFiles(accessToken, BACKUP_TEMP_NAME).getOrNull()?.forEach { temp ->
                deleteFileById(accessToken, temp.id)
            }

            // 2. Upload safely to backup.enc.tmp inside appDataFolder
            val boundary = "megachat_drive_${System.currentTimeMillis()}"
            val metaJson = """{"name":"$BACKUP_TEMP_NAME","parents":["appDataFolder"]}"""
            val bodyBytesPrefix = (
                "--$boundary\r\n" +
                    "Content-Type: application/json; charset=UTF-8\r\n\r\n" +
                    metaJson + "\r\n" +
                    "--$boundary\r\n" +
                    "Content-Type: application/octet-stream\r\n\r\n"
                ).toByteArray(Charsets.UTF_8)
            val bodyBytesSuffix = "\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8)
            val totalLen = bodyBytesPrefix.size.toLong() + encryptedBytes.size.toLong() + bodyBytesSuffix.size.toLong()

            val streamingBody = object : RequestBody() {
                override fun contentType() = "multipart/related; boundary=$boundary".toMediaType()
                override fun contentLength(): Long = totalLen
                override fun writeTo(sink: BufferedSink) {
                    sink.write(bodyBytesPrefix)
                    var offset = 0
                    val chunkSize = 32 * 1024
                    val total = encryptedBytes.size.toLong()
                    while (offset < encryptedBytes.size) {
                        val len = minOf(chunkSize, encryptedBytes.size - offset)
                        sink.write(encryptedBytes, offset, len)
                        offset += len
                        onProgress?.invoke(offset.toLong(), total)
                    }
                    sink.write(bodyBytesSuffix)
                }
            }

            val uploadReq = Request.Builder()
                .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,size")
                .header("Authorization", "Bearer $accessToken")
                .post(streamingBody)
                .build()

            val uploadedFileId = httpClient.newCall(uploadReq).execute().use { resp ->
                val respBody = resp.body?.string().orEmpty()
                when {
                    resp.code == 401 -> throw DriveAuthExpiredException()
                    resp.code == 507 || respBody.contains("storageQuotaExceeded", ignoreCase = true) || respBody.contains("quotaExceeded", ignoreCase = true) ->
                        throw DriveQuotaExceededException("Your Google Drive storage is full.")
                    !resp.isSuccessful -> error("Google Drive upload failed (HTTP ${resp.code})")
                }
                val root = json.parseToJsonElement(respBody).jsonObject
                root["id"]?.jsonPrimitive?.content.orEmpty().ifBlank {
                    error("Missing Google Drive file ID after upload")
                }
            }

            // 3. Remove previous final backup.enc and promote backup.enc.tmp -> backup.enc
            val existingOriginals = findAppDataBackupFiles(accessToken, BACKUP_FILE_NAME).getOrNull().orEmpty()
            existingOriginals.forEach { old ->
                deleteFileById(accessToken, old.id)
            }
            renameDriveFile(accessToken, uploadedFileId, BACKUP_FILE_NAME)
            uploadedFileId
        }
    }

    suspend fun downloadAppDataBackup(
        accessToken: String,
        onProgress: ((downloaded: Long, total: Long) -> Unit)? = null
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val files = findAppDataBackupFiles(accessToken, BACKUP_FILE_NAME).getOrThrow()
            val target = files.maxByOrNull { it.modifiedTime }
                ?: error("No backup found in this Google Drive account")
            val req = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files/${target.id}?alt=media")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.code == 401) throw DriveAuthExpiredException()
                if (!resp.isSuccessful) error("Google Drive download failed (HTTP ${resp.code})")
                val body = resp.body ?: error("Empty Google Drive backup response")
                val total = target.sizeBytes.takeIf { it > 0L } ?: body.contentLength().coerceAtLeast(0L)
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var readTotal = 0L
                body.byteStream().use { input ->
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        readTotal += n
                        onProgress?.invoke(readTotal, total)
                    }
                }
                out.toByteArray()
            }
        }
    }

    suspend fun deleteAppDataBackup(accessToken: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val finals = findAppDataBackupFiles(accessToken, BACKUP_FILE_NAME).getOrThrow()
            val temps = findAppDataBackupFiles(accessToken, BACKUP_TEMP_NAME).getOrNull().orEmpty()
            (finals + temps).forEach { file ->
                deleteFileById(accessToken, file.id)
            }
            true
        }
    }

    private fun renameDriveFile(accessToken: String, fileId: String, newName: String) {
        val payload = """{"name":"$newName"}""".toRequestBody("application/json; charset=UTF-8".toMediaType())
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId")
            .header("Authorization", "Bearer $accessToken")
            .patch(payload)
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (resp.code == 401) throw DriveAuthExpiredException()
            if (!resp.isSuccessful) error("Failed to finalize Google Drive backup (HTTP ${resp.code})")
        }
    }

    private fun deleteFileById(accessToken: String, fileId: String) {
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId")
            .header("Authorization", "Bearer $accessToken")
            .delete()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (resp.code == 401) throw DriveAuthExpiredException()
        }
    }
}

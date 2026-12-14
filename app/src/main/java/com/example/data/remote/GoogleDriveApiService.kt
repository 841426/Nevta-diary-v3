package com.example.data.remote

import com.example.data.model.DriveCreateResult
import com.example.data.model.DriveDiaryFileSummary
import com.example.data.model.DriveDiaryLedger
import com.example.data.model.DriveDownloadResult
import com.example.data.model.DriveListResult
import com.example.data.model.DriveUploadResult
import com.example.data.model.NevtaEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class GoogleDriveApiService {

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val DRIVE_FILES_BASE = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_BASE = "https://www.googleapis.com/upload/drive/v3/files"
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun createDiaryFile(
        accessToken: String,
        diaryName: String,
        ownerEmail: String,
        initialEntries: List<NevtaEntry> = emptyList()
    ): DriveCreateResult = withContext(Dispatchers.IO) {
        val cleanDiaryName = diaryName.trim().ifEmpty { "NevtaDiary" }
        val safeFileSuffix = cleanDiaryName
            .replace(Regex("[^a-zA-Z0-9\\u0900-\\u097F_-]+"), "_")
            .trim('_')
            .ifEmpty { "Family" }
        val fileName = "NevtaDiary_${safeFileSuffix}.json"

        val metadataJson = JSONObject().apply {
            put("name", fileName)
            put("mimeType", "application/json")
            put("description", "Nevta Diary shared family ledger")
        }.toString()

        val initialLedger = DriveDiaryLedger(
            schemaVersion = 1,
            diaryName = cleanDiaryName,
            createdByEmail = ownerEmail,
            updatedAt = System.currentTimeMillis(),
            entries = initialEntries
        )
        val contentJson = DiaryMerger.toJsonString(initialLedger)

        val multipartBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addPart(metadataJson.toRequestBody(JSON_MEDIA_TYPE))
            .addPart(contentJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val request = Request.Builder()
            .url("$DRIVE_UPLOAD_BASE?uploadType=multipart&fields=id,name")
            .header("Authorization", "Bearer $accessToken")
            .post(multipartBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                when {
                    response.code == 401 -> DriveCreateResult.Unauthorized
                    !response.isSuccessful -> DriveCreateResult.Error(
                        extractGoogleError(body, "Drive HTTP ${response.code}")
                    )
                    else -> {
                        val json = JSONObject(body)
                        val fileId = json.optString("id", "").trim()
                        if (fileId.isEmpty()) {
                            DriveCreateResult.Error("Drive did not return a file ID")
                        } else {
                            DriveCreateResult.Success(fileId = fileId, diaryName = cleanDiaryName)
                        }
                    }
                }
            }
        } catch (e: IOException) {
            DriveCreateResult.Error(e.localizedMessage ?: "Network error", isNetworkError = true)
        } catch (e: Exception) {
            DriveCreateResult.Error(e.localizedMessage ?: "Drive create error")
        }
    }

    suspend fun grantAnyoneWriterPermission(
        accessToken: String,
        fileId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("role", "writer")
            put("type", "anyone")
        }.toString()

        val request = Request.Builder()
            .url("$DRIVE_FILES_BASE/$fileId/permissions")
            .header("Authorization", "Bearer $accessToken")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                when {
                    response.code == 401 -> Result.failure(UnauthorizedException())
                    response.isSuccessful -> Result.success(Unit)
                    else -> Result.failure(
                        IllegalStateException(extractGoogleError(body, "Permission error HTTP ${response.code}"))
                    )
                }
            }
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchFileName(
        accessToken: String,
        fileId: String
    ): String? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$DRIVE_FILES_BASE/$fileId?fields=id,name")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val json = JSONObject(response.body?.string().orEmpty())
                val rawName = json.optString("name", "").trim()
                rawName.removePrefix("NevtaDiary_").removeSuffix(".json").replace('_', ' ').trim()
                    .ifEmpty { rawName }
            }
        }.getOrNull()
    }

    suspend fun downloadDiaryLedger(
        accessToken: String,
        fileId: String,
        fallbackDiaryName: String = ""
    ): DriveDownloadResult = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$DRIVE_FILES_BASE/$fileId?alt=media")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                when (response.code) {
                    401 -> DriveDownloadResult.Unauthorized
                    403, 404 -> DriveDownloadResult.ForbiddenOrNotOpened
                    else -> {
                        if (!response.isSuccessful) {
                            DriveDownloadResult.Error(extractGoogleError(body, "Drive HTTP ${response.code}"))
                        } else {
                            val ledger = DiaryMerger.fromJsonString(body, fallbackDiaryName)
                            val resolvedName = ledger.diaryName.ifBlank {
                                fetchFileName(accessToken, fileId).orEmpty()
                            }
                            DriveDownloadResult.Success(
                                diaryName = resolvedName,
                                ledger = ledger.copy(diaryName = resolvedName)
                            )
                        }
                    }
                }
            }
        } catch (e: IOException) {
            DriveDownloadResult.Error(e.localizedMessage ?: "Network error", isNetworkError = true)
        } catch (e: Exception) {
            DriveDownloadResult.Error(e.localizedMessage ?: "Drive download error")
        }
    }

    /**
     * Fallback download for link-shared family diaries (when the host granted `anyone` permission
     * via Share QR + PIN). Google's `drive.file` scope blocks another user's OAuth token from
     * calling `files.get` on a file created by the host, so downloading the shared JSON directly
     * via Google Drive's export endpoint allows instant 1-tap family joining without extra Cloud setup.
     */
    suspend fun downloadSharedPublicDiaryLedger(
        fileId: String,
        fallbackDiaryName: String = ""
    ): DriveDownloadResult = withContext(Dispatchers.IO) {
        val cleanId = fileId.trim()
        if (cleanId.isEmpty()) {
            return@withContext DriveDownloadResult.Error("Invalid shared diary ID")
        }
        val encodedId = URLEncoder.encode(cleanId, "UTF-8")
        val candidateUrls = listOf(
            "https://drive.usercontent.google.com/download?id=$encodedId&export=download&confirm=t",
            "https://drive.google.com/uc?export=download&id=$encodedId"
        )

        var sawForbiddenOrNotFound = false
        var lastErrorMessage: String? = null
        var sawNetworkError = false

        for (url in candidateUrls) {
            val request = Request.Builder()
                .url(url)
                .get()
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    val trimmed = body.trimStart()
                    when {
                        response.isSuccessful && trimmed.startsWith("{") -> {
                            val ledger = DiaryMerger.fromJsonString(trimmed, fallbackDiaryName)
                            val resolvedName = ledger.diaryName.ifBlank { fallbackDiaryName }
                            return@withContext DriveDownloadResult.Success(
                                diaryName = resolvedName,
                                ledger = ledger.copy(diaryName = resolvedName)
                            )
                        }
                        response.code == 403 || response.code == 404 -> {
                            sawForbiddenOrNotFound = true
                        }
                        response.isSuccessful -> {
                            // HTML login/interstitial page means public link sharing is not active yet
                            sawForbiddenOrNotFound = true
                        }
                        else -> {
                            lastErrorMessage = extractGoogleError(body, "Drive HTTP ${response.code}")
                        }
                    }
                }
            } catch (e: IOException) {
                sawNetworkError = true
                lastErrorMessage = e.localizedMessage ?: "Network error"
            } catch (e: Exception) {
                lastErrorMessage = e.localizedMessage ?: "Shared diary download error"
            }
        }

        val finalError = lastErrorMessage
        when {
            sawForbiddenOrNotFound -> DriveDownloadResult.ForbiddenOrNotOpened
            finalError != null -> DriveDownloadResult.Error(finalError, isNetworkError = sawNetworkError)
            else -> DriveDownloadResult.ForbiddenOrNotOpened
        }
    }

    suspend fun uploadDiaryLedger(
        accessToken: String,
        fileId: String,
        ledger: DriveDiaryLedger
    ): DriveUploadResult = withContext(Dispatchers.IO) {
        val jsonBody = DiaryMerger.toJsonString(ledger)
        val request = Request.Builder()
            .url("$DRIVE_UPLOAD_BASE/$fileId?uploadType=media")
            .header("Authorization", "Bearer $accessToken")
            .patch(jsonBody.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                when (response.code) {
                    401 -> DriveUploadResult.Unauthorized
                    403, 404 -> DriveUploadResult.ForbiddenOrNotOpened
                    else -> {
                        if (!response.isSuccessful) {
                            DriveUploadResult.Error(extractGoogleError(body, "Drive HTTP ${response.code}"))
                        } else {
                            DriveUploadResult.Success
                        }
                    }
                }
            }
        } catch (e: IOException) {
            DriveUploadResult.Error(e.localizedMessage ?: "Network error", isNetworkError = true)
        } catch (e: Exception) {
            DriveUploadResult.Error(e.localizedMessage ?: "Drive upload error")
        }
    }

    suspend fun listAppDiaryFiles(
        accessToken: String
    ): DriveListResult = withContext(Dispatchers.IO) {
        val query = "trashed = false and mimeType = 'application/json'"
        val encodedQ = URLEncoder.encode(query, "UTF-8")
        val encodedOrder = URLEncoder.encode("modifiedTime desc", "UTF-8")
        val encodedFields = URLEncoder.encode("files(id,name,modifiedTime,description)", "UTF-8")
        val url = "$DRIVE_FILES_BASE?q=$encodedQ&orderBy=$encodedOrder&fields=$encodedFields&pageSize=25&spaces=drive"

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                when {
                    response.code == 401 -> DriveListResult.Unauthorized
                    !response.isSuccessful -> DriveListResult.Error(
                        extractGoogleError(body, "Drive HTTP ${response.code}")
                    )
                    else -> {
                        val root = JSONObject(body)
                        val arr = root.optJSONArray("files")
                        val results = buildList {
                            if (arr != null) {
                                for (i in 0 until arr.length()) {
                                    val obj = arr.optJSONObject(i) ?: continue
                                    val id = obj.optString("id", "").trim()
                                    val rawName = obj.optString("name", "").trim()
                                    val desc = obj.optString("description", "").trim()
                                    if (id.isEmpty() || rawName.isEmpty()) continue
                                    val isNevtaFile = rawName.startsWith("NevtaDiary_", ignoreCase = true) ||
                                        desc.contains("Nevta Diary", ignoreCase = true)
                                    if (!isNevtaFile) continue

                                    val displayName = rawName
                                        .removePrefix("NevtaDiary_")
                                        .removeSuffix(".json")
                                        .replace('_', ' ')
                                        .trim()
                                        .ifEmpty { rawName }
                                    val modifiedMs = parseDriveTimestamp(obj.optString("modifiedTime", ""))
                                    add(
                                        DriveDiaryFileSummary(
                                            fileId = id,
                                            diaryName = displayName,
                                            fileName = rawName,
                                            modifiedTimeMs = modifiedMs
                                        )
                                    )
                                }
                            }
                        }
                        DriveListResult.Success(results)
                    }
                }
            }
        } catch (e: IOException) {
            DriveListResult.Error(e.localizedMessage ?: "Network error", isNetworkError = true)
        } catch (e: Exception) {
            DriveListResult.Error(e.localizedMessage ?: "Drive list error")
        }
    }

    private fun parseDriveTimestamp(isoString: String): Long {
        if (isoString.isBlank()) return 0L
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(isoString.trim())?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return 0L
    }

    private fun extractGoogleError(rawBody: String, fallback: String): String {
        return runCatching {
            val root = JSONObject(rawBody)
            root.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() } ?: fallback
        }.getOrDefault(fallback)
    }

    class UnauthorizedException : IllegalStateException("OAuth token expired or unauthorized")
}

package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentSender
import android.content.MutableContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Base64
import android.util.Log
import java.security.MessageDigest
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.BuildConfig
import com.example.data.model.GoogleUserSession
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

sealed interface SignInOutcome {
    data class Success(val session: GoogleUserSession) : SignInOutcome
    data object Cancelled : SignInOutcome
    data class Error(val message: String) : SignInOutcome
}

sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome
    data class NeedsResolution(val intentSender: IntentSender) : DriveAuthOutcome
    data class Error(val message: String) : DriveAuthOutcome
}

class GoogleAuthManager(private val appContext: Context) {

    companion object {
        /**
         * Strictly limited to the non-sensitive drive.file OAuth scope.
         * Never requests full drive or spreadsheets scopes.
         */
        const val DRIVE_FILE_SCOPE_URI = "https://www.googleapis.com/auth/drive.file"
        private val DRIVE_FILE_SCOPE = Scope(DRIVE_FILE_SCOPE_URI)
        private val PROFILE_AND_DRIVE_SCOPES = listOf(
            DRIVE_FILE_SCOPE,
            Scope("openid"),
            Scope("email"),
            Scope("profile")
        )
        private const val USERINFO_URL = "https://www.googleapis.com/oauth2/v3/userinfo"
        private const val TAG = "GoogleAuthManager"
    }

    private val tokenStore = SecureTokenStore(appContext)
    private val credentialManager = CredentialManager.create(appContext)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val _session = MutableStateFlow(tokenStore.loadSession())
    val session: StateFlow<GoogleUserSession> = _session.asStateFlow()

    suspend fun signInWithGoogle(activityContext: Context): SignInOutcome {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (webClientId.isEmpty()) {
            return SignInOutcome.Error("OAuth Web Client ID is not configured")
        }

        val activity = activityContext.findActivity()
            ?: return SignInOutcome.Error("An active screen is required for Google Sign-In")
        val mutableContext = MutableContextWrapper(activity)
        val nonce = generateSecureNonce()

        // Prefer explicit Sign in with Google button flow so user can pick/re-auth any account
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = webClientId)
            .setNonce(nonce)
            .build()

        val primaryRequest = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val result = credentialManager.getCredential(
                context = mutableContext,
                request = primaryRequest
            )
            extractGoogleSession(result.credential)
        } catch (e: GetCredentialCancellationException) {
            if (isPureUserCancellation(e)) {
                handleCancellation(e)
            } else {
                Log.w(TAG, "Primary Google Sign-In returned non-user cancellation (${e.errorMessage}); retrying bottom sheet", e)
                signInWithGoogleIdBottomSheet(mutableContext, webClientId)
            }
        } catch (e: GetCredentialException) {
            if (e is NoCredentialException ||
                e is GetCredentialUnsupportedException ||
                e is GetCredentialProviderConfigurationException
            ) {
                signInWithGoogleIdBottomSheet(mutableContext, webClientId)
            } else {
                Log.w(TAG, "Primary Google Sign-In failed: ${e.type} - ${e.errorMessage}", e)
                SignInOutcome.Error(e.errorMessage?.toString() ?: e.localizedMessage ?: "Sign-in failed")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unexpected Google Sign-In failure", e)
            SignInOutcome.Error(e.localizedMessage ?: "Sign-in failed")
        }
    }

    private suspend fun signInWithGoogleIdBottomSheet(
        mutableContext: MutableContextWrapper,
        webClientId: String
    ): SignInOutcome {
        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setNonce(generateSecureNonce())
                .build()
            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(
                context = mutableContext,
                request = fallbackRequest
            )
            extractGoogleSession(result.credential)
        } catch (e: GetCredentialCancellationException) {
            handleCancellation(e)
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Fallback Google ID Sign-In failed: ${e.type} - ${e.errorMessage}", e)
            SignInOutcome.Error(e.errorMessage?.toString() ?: e.localizedMessage ?: "Sign-in failed")
        } catch (e: Exception) {
            Log.w(TAG, "Unexpected fallback Google Sign-In failure", e)
            SignInOutcome.Error(e.localizedMessage ?: "Sign-in failed")
        }
    }

    private fun isPureUserCancellation(e: GetCredentialCancellationException): Boolean {
        val rawMsg = e.errorMessage?.toString()?.trim().orEmpty()
        return rawMsg.isEmpty() ||
            rawMsg.contains("cancelled by the user", ignoreCase = true) ||
            rawMsg.contains("canceled by the user", ignoreCase = true)
    }

    private fun handleCancellation(e: GetCredentialCancellationException): SignInOutcome {
        val rawMsg = e.errorMessage?.toString()?.trim().orEmpty()
        Log.w(TAG, "Google Sign-In cancelled: type=${e.type}, msg=$rawMsg", e)
        return if (isPureUserCancellation(e)) {
            SignInOutcome.Cancelled
        } else {
            SignInOutcome.Error(rawMsg)
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    private fun extractGoogleSession(credential: androidx.credentials.Credential): SignInOutcome {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return try {
                val idCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val email = idCredential.id.trim()
                val displayName = idCredential.displayName
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: idCredential.givenName?.trim()?.takeIf { it.isNotEmpty() }
                    ?: email.substringBefore('@')

                val existing = _session.value
                val updated = if (existing.email.equals(email, ignoreCase = true)) {
                    existing.copy(email = email, displayName = displayName)
                } else {
                    GoogleUserSession(
                        email = email,
                        displayName = displayName,
                        accessToken = "",
                        tokenObtainedAtMs = 0L
                    )
                }
                tokenStore.saveSession(updated)
                _session.value = updated
                SignInOutcome.Success(updated)
            } catch (e: GoogleIdTokenParsingException) {
                SignInOutcome.Error(e.localizedMessage ?: "Invalid Google ID token")
            }
        }
        return SignInOutcome.Error("Unexpected credential type")
    }

    suspend fun authorizeDriveScope(context: Context = appContext): DriveAuthOutcome {
        return authorizeScopes(context = context, scopes = listOf(DRIVE_FILE_SCOPE))
    }

    /**
     * OAuth fallback when Credential Manager fails with Play Services ID-token errors
     * such as "Account reauth failed". Uses AuthorizationClient with only drive.file and
     * standard OpenID Connect profile scopes so the user can pick an account and consent in one step.
     */
    suspend fun authorizeDriveAndProfile(context: Context = appContext): DriveAuthOutcome {
        return authorizeScopes(context = context, scopes = PROFILE_AND_DRIVE_SCOPES)
    }

    private suspend fun authorizeScopes(
        context: Context,
        scopes: List<Scope>
    ): DriveAuthOutcome {
        val targetContext = context.findActivity() ?: context
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(scopes)
            .build()

        return suspendCancellableCoroutine { cont ->
            Identity.getAuthorizationClient(targetContext)
                .authorize(request)
                .addOnSuccessListener { result ->
                    if (result.hasResolution()) {
                        val pendingIntent = result.pendingIntent
                        if (pendingIntent != null) {
                            cont.resume(DriveAuthOutcome.NeedsResolution(pendingIntent.intentSender))
                        } else {
                            cont.resume(DriveAuthOutcome.Error("Drive permission resolution missing"))
                        }
                    } else {
                        val token = result.accessToken.orEmpty()
                        if (token.isNotBlank()) {
                            saveRefreshedAccessToken(token)
                            cont.resume(DriveAuthOutcome.Authorized(token))
                        } else {
                            cont.resume(DriveAuthOutcome.Error("No Drive access token returned"))
                        }
                    }
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "AuthorizationClient failed for scopes=$scopes", e)
                    cont.resume(DriveAuthOutcome.Error(e.localizedMessage ?: "Drive authorization failed"))
                }
        }
    }

    suspend fun completeSignInFromAccessToken(accessToken: String): SignInOutcome =
        withContext(Dispatchers.IO) {
            if (accessToken.isBlank()) {
                return@withContext SignInOutcome.Error("Missing Google access token")
            }
            return@withContext try {
                val request = Request.Builder()
                    .url(USERINFO_URL)
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        Log.w(TAG, "UserInfo lookup failed: HTTP ${response.code} $body")
                        return@withContext SignInOutcome.Error(
                            "Could not load Google account profile (HTTP ${response.code})"
                        )
                    }
                    val json = JSONObject(body)
                    val email = json.optString("email", "").trim()
                    if (email.isEmpty()) {
                        return@withContext SignInOutcome.Error(
                            "Google profile response did not include an email address"
                        )
                    }
                    val displayName = json.optString("name", "").trim()
                        .ifEmpty { json.optString("given_name", "").trim() }
                        .ifEmpty { email.substringBefore('@') }

                    val updated = GoogleUserSession(
                        email = email,
                        displayName = displayName,
                        accessToken = accessToken,
                        tokenObtainedAtMs = System.currentTimeMillis()
                    )
                    tokenStore.saveSession(updated)
                    _session.value = updated
                    SignInOutcome.Success(updated)
                }
            } catch (e: Exception) {
                Log.w(TAG, "UserInfo lookup exception", e)
                SignInOutcome.Error(e.localizedMessage ?: "Could not verify Google account profile")
            }
        }

    fun handleAuthorizationIntentResult(data: Intent?, context: Context = appContext): DriveAuthOutcome {
        return try {
            val result: AuthorizationResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken.orEmpty()
            if (token.isNotBlank()) {
                saveRefreshedAccessToken(token)
                DriveAuthOutcome.Authorized(token)
            } else {
                DriveAuthOutcome.Error("Drive consent did not provide an access token")
            }
        } catch (e: Exception) {
            DriveAuthOutcome.Error(e.localizedMessage ?: "Drive consent cancelled or failed")
        }
    }

    /**
     * Automatically returns a fresh OAuth access token, silently refreshing via AuthorizationClient
     * whenever the cached token is expired or forceRefresh is requested (e.g. after HTTP 401).
     */
    suspend fun getValidAccessToken(forceRefresh: Boolean = false): DriveAuthOutcome {
        val current = _session.value
        if (!current.isSignedIn) {
            return DriveAuthOutcome.Error("Please sign in with Google first")
        }
        if (!forceRefresh && current.isAccessTokenFresh()) {
            return DriveAuthOutcome.Authorized(current.accessToken)
        }
        return authorizeDriveScope(appContext)
    }

    private fun saveRefreshedAccessToken(token: String) {
        val current = _session.value
        val updated = current.copy(
            accessToken = token,
            tokenObtainedAtMs = System.currentTimeMillis()
        )
        tokenStore.saveSession(updated)
        _session.value = updated
    }

    suspend fun signOut() {
        runCatching {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        }
        tokenStore.clearSession()
        _session.value = GoogleUserSession("", "")
    }

    fun isApiConsoleRegistrationError(message: String): Boolean {
        return message.contains("UNREGISTERED_ON_API_CONSOLE", ignoreCase = true) ||
            message.contains("DEVELOPER_ERROR", ignoreCase = true)
    }

    fun getAppPackageName(): String = appContext.packageName

    fun getAppSigningSha1(): String {
        return runCatching {
            val pm = appContext.packageManager
            val packageName = appContext.packageName
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo ?: return@runCatching ""
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES).signatures
            }
            val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return@runCatching ""
            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        }.getOrDefault("")
    }

    private fun generateSecureNonce(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)
    }
}

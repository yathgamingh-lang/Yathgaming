package com.example.data.firebase

import android.content.Context
import com.example.BuildConfig
import com.example.R
import com.example.domain.model.IslandConfig
import com.example.domain.model.MembershipTier
import com.example.domain.model.UiThemeMode
import com.example.domain.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class NowGlideRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "NOW GLIDE Pilot" }.take(80)
                val safeEmail = email.trim().take(120)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "membershipTier" to MembershipTier.FREE.name,
                    "languageCode" to "en",
                    "uiThemeMode" to UiThemeMode.AUTO_TIER.name,
                    "onboardingCompleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun selectFreePlan(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid).update(
                mapOf(
                    "onboardingCompleted" to true,
                    "uiThemeMode" to UiThemeMode.FREE_RED_GLASS.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun activatePremiumWithCode(userId: String, rawCode: String): Result<Unit> {
        val trimmedCode = rawCode.trim()
        if (trimmedCode.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter an activation code."))
        }
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }

            val functionUrl = BuildConfig.CLOUD_FUNCTION_ACTIVATION_URL.trim()
            if (functionUrl.startsWith("https://")) {
                val idToken = auth.currentUser?.getIdToken(false)?.await()?.token
                    ?: throw IllegalStateException("Unable to verify session token.")
                val responseOk = callCloudFunctionActivation(functionUrl, idToken, trimmedCode)
                if (!responseOk) {
                    return Result.failure(IllegalArgumentException("Invalid activation code. Access denied."))
                }
                return Result.success(Unit)
            }

            // Server-enforced SHA-256 verification inside Firestore Security Rules:
            // Neither the secret code nor its digest exists anywhere in the APK.
            val digestHex = sha256Hex(trimmedCode)
            db.collection("users").document(uid).update(
                mapOf(
                    "membershipTier" to MembershipTier.PREMIUM.name,
                    "activationToken" to digestHex,
                    "uiThemeMode" to UiThemeMode.PREMIUM_ROYAL_GOLD.name,
                    "onboardingCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            val message = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                "Invalid activation code. Please verify your code and try again."
            } else {
                e.localizedMessage ?: "Activation failed"
            }
            Result.failure(IllegalArgumentException(message, e))
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun callCloudFunctionActivation(
        url: String,
        idToken: String,
        code: String
    ): Boolean = withContext(Dispatchers.IO) {
        val bodyJson = JSONObject().apply { put("code", code) }.toString()
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $idToken")
            .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        httpClient.newCall(request).execute().use { response ->
            response.isSuccessful
        }
    }

    suspend fun updateUserPreferences(
        userId: String,
        languageCode: String? = null,
        uiThemeMode: UiThemeMode? = null,
        onboardingCompleted: Boolean? = null
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (languageCode != null) updates["languageCode"] = languageCode.take(10)
            if (uiThemeMode != null) updates["uiThemeMode"] = uiThemeMode.name
            if (onboardingCompleted != null) updates["onboardingCompleted"] = onboardingCompleted

            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeActiveIslandConfig(userId: String): Flow<IslandConfig?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val docRef = db.collection("users").document(userId)
            .collection("island_configs").document(ACTIVE_CONFIG_ID)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        IslandConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeSavedIslandConfigs(userId: String): Flow<List<IslandConfig>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val colRef = db.collection("users").document(userId).collection("island_configs")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        IslandConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveActiveIslandConfig(userId: String, config: IslandConfig): Result<Unit> {
        return saveIslandConfig(userId, ACTIVE_CONFIG_ID, config)
    }

    suspend fun saveIslandConfig(
        userId: String,
        configId: String,
        config: IslandConfig
    ): Result<Unit> {
        val docPath = "users/$userId/island_configs/$configId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(configId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Invalid config ID" }

            val sanitized = sanitizeIslandConfig(uid, config)
            val docRef = db.collection("users").document(uid)
                .collection("island_configs").document(configId)
            val existing = docRef.get().await()

            if (existing.exists()) {
                docRef.update(sanitized.toUpdateMap()).await()
            } else {
                docRef.set(sanitized.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resetActiveIslandConfig(userId: String): Result<Unit> {
        return saveActiveIslandConfig(userId, IslandConfig(userId = userId))
    }

    private fun sanitizeIslandConfig(uid: String, raw: IslandConfig): IslandConfig {
        return raw.copy(
            userId = uid,
            presetId = raw.presetId.trim().ifBlank { "iphone_inspired" }.take(40),
            name = raw.name.trim().ifBlank { "Default Island" }.take(50),
            widthDp = raw.widthDp.coerceIn(120L, 360L),
            heightDp = raw.heightDp.coerceIn(28L, 84L),
            horizontalOffsetDp = raw.horizontalOffsetDp.coerceIn(-120L, 120L),
            verticalOffsetDp = raw.verticalOffsetDp.coerceIn(0L, 120L),
            cornerRadiusDp = raw.cornerRadiusDp.coerceIn(8L, 42L),
            backgroundColorHex = if (raw.backgroundColorHex.matches(Regex("^#[0-9A-Fa-f]{6,8}$"))) {
                raw.backgroundColorHex
            } else {
                "#06070D"
            },
            accentColorHex = if (raw.accentColorHex.matches(Regex("^#[0-9A-Fa-f]{6,8}$"))) {
                raw.accentColorHex
            } else {
                "#2979FF"
            },
            transparencyPercent = raw.transparencyPercent.coerceIn(10L, 100L),
            borderGlowIntensity = raw.borderGlowIntensity.coerceIn(0L, 100L),
            animationSpeedMs = raw.animationSpeedMs.coerceIn(150L, 800L),
            iconSizeDp = raw.iconSizeDp.coerceIn(14L, 32L),
            textSizeSp = raw.textSizeSp.coerceIn(10L, 20L)
        )
    }

    private fun IslandConfig.toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "presetId" to presetId,
        "name" to name,
        "widthDp" to widthDp,
        "heightDp" to heightDp,
        "horizontalOffsetDp" to horizontalOffsetDp,
        "verticalOffsetDp" to verticalOffsetDp,
        "cornerRadiusDp" to cornerRadiusDp,
        "backgroundColorHex" to backgroundColorHex,
        "accentColorHex" to accentColorHex,
        "transparencyPercent" to transparencyPercent,
        "borderGlowEnabled" to borderGlowEnabled,
        "borderGlowIntensity" to borderGlowIntensity,
        "animationStyle" to animationStyle,
        "animationSpeedMs" to animationSpeedMs,
        "iconSizeDp" to iconSizeDp,
        "textSizeSp" to textSizeSp,
        "islandEnabled" to islandEnabled,
        "chargingEnabled" to chargingEnabled,
        "notificationsEnabled" to notificationsEnabled,
        "mediaEnabled" to mediaEnabled,
        "micIndicatorEnabled" to micIndicatorEnabled,
        "quickPanelEnabled" to quickPanelEnabled,
        "cricketEnabled" to cricketEnabled,
        "footballEnabled" to footballEnabled,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun IslandConfig.toUpdateMap(): Map<String, Any> = mapOf(
        "presetId" to presetId,
        "name" to name,
        "widthDp" to widthDp,
        "heightDp" to heightDp,
        "horizontalOffsetDp" to horizontalOffsetDp,
        "verticalOffsetDp" to verticalOffsetDp,
        "cornerRadiusDp" to cornerRadiusDp,
        "backgroundColorHex" to backgroundColorHex,
        "accentColorHex" to accentColorHex,
        "transparencyPercent" to transparencyPercent,
        "borderGlowEnabled" to borderGlowEnabled,
        "borderGlowIntensity" to borderGlowIntensity,
        "animationStyle" to animationStyle,
        "animationSpeedMs" to animationSpeedMs,
        "iconSizeDp" to iconSizeDp,
        "textSizeSp" to textSizeSp,
        "islandEnabled" to islandEnabled,
        "chargingEnabled" to chargingEnabled,
        "notificationsEnabled" to notificationsEnabled,
        "mediaEnabled" to mediaEnabled,
        "micIndicatorEnabled" to micIndicatorEnabled,
        "quickPanelEnabled" to quickPanelEnabled,
        "cricketEnabled" to cricketEnabled,
        "footballEnabled" to footballEnabled,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val ACTIVE_CONFIG_ID = "active"
    }
}

package com.example.data

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

sealed class CloudSyncResult {
    data object Success : CloudSyncResult()
    data class Failure(
        val code: String,
        val userMessage: String,
        val technicalDetail: String? = null
    ) : CloudSyncResult()
}

object CloudSyncManager {
    private const val TAG = "CloudSync"
    private const val SYNC_TIMEOUT_MS = 20_000L

    private var firebaseApp: FirebaseApp? = null
    private var firestore: FirebaseFirestore? = null
    private var firebaseAuth: FirebaseAuth? = null

    var isConfigured = false
        private set

    var lastInitError: String? = null
        private set

    var lastAuthError: String? = null
        private set

    fun initialize(context: Context): Boolean {
        return try {
            val projectId = BuildConfig.FIREBASE_PROJECT_ID.trim()
            val appId = BuildConfig.FIREBASE_APP_ID.trim()
            val apiKey = BuildConfig.FIREBASE_API_KEY.trim()

            val missing = buildList {
                if (projectId.isBlank() || projectId == "your_firebase_project_id_here") add("FIREBASE_PROJECT_ID")
                if (appId.isBlank() || appId == "your_firebase_app_id_here") add("FIREBASE_APP_ID")
                if (apiKey.isBlank() || apiKey == "your_firebase_api_key_here") add("FIREBASE_API_KEY")
            }

            if (missing.isNotEmpty()) {
                val msg = "Eksik Firebase yapılandırması: ${missing.joinToString(", ")}"
                Log.w(TAG, "$msg. Senkronizasyon kapalı.")
                lastInitError = msg
                isConfigured = false
                return false
            }

            val options = FirebaseOptions.Builder()
                .setProjectId(projectId)
                .setApplicationId(appId)
                .setApiKey(apiKey)
                .build()

            val appName = "CloudSyncApp_${projectId}"
            val app = try {
                FirebaseApp.getInstance(appName)
            } catch (_: IllegalStateException) {
                FirebaseApp.initializeApp(context.applicationContext, options, appName)
            }

            firebaseApp = app
            firestore = FirebaseFirestore.getInstance(app)
            firebaseAuth = FirebaseAuth.getInstance(app)
            lastInitError = null
            isConfigured = true
            true
        } catch (e: Exception) {
            Log.e(TAG, "Firebase başlatılırken hata", e)
            lastInitError = "Firebase başlatma hatası: ${e.localizedMessage ?: e.javaClass.simpleName}"
            isConfigured = false
            false
        }
    }

    fun isFirebaseSignedIn(): Boolean = firebaseAuth?.currentUser != null

    fun currentFirebaseUid(): String? = firebaseAuth?.currentUser?.uid

    suspend fun signInWithGoogleIdToken(context: Context, idToken: String): Result<String> {
        if (idToken.isBlank()) {
            lastAuthError = "Google kimlik belirteci boş döndü."
            return Result.failure(IllegalArgumentException(lastAuthError))
        }
        if (!isConfigured && !initialize(context)) {
            lastAuthError = lastInitError ?: "Firebase yapılandırılmamış."
            return Result.failure(IllegalStateException(lastAuthError))
        }
        val auth = firebaseAuth ?: run {
            lastAuthError = "Firebase Auth başlatılamadı."
            return Result.failure(IllegalStateException(lastAuthError))
        }
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = withTimeout(SYNC_TIMEOUT_MS) {
                auth.signInWithCredential(credential).await()
            }
            val uid = result.user?.uid.orEmpty()
            lastAuthError = null
            Log.i(TAG, "Firebase Auth oturumu açıldı (uid=$uid)")
            Result.success(uid)
        } catch (e: TimeoutCancellationException) {
            lastAuthError = "Firebase oturum açma zaman aşımına uğradı."
            Log.e(TAG, lastAuthError, e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            lastAuthError = e.localizedMessage ?: e.javaClass.simpleName
            Log.e(TAG, "Firebase Auth Google girişi başarısız: $lastAuthError", e)
            Result.failure(e)
        }
    }

    fun signOut() {
        try {
            firebaseAuth?.signOut()
        } catch (e: Exception) {
            Log.w(TAG, "Firebase signOut uyarısı", e)
        }
        lastAuthError = null
    }

    private fun safeDouble(value: Double): Double =
        if (value.isFinite()) value else 0.0

    fun buildBackupPayload(
        transactions: List<Transaction>,
        categories: List<AppCategory>,
        persons: List<Person>,
        savings: List<SavingGoal>,
        besPortfolios: List<BesPortfolio>,
        monthlyPaymentRulesJson: String,
        categoryBudgetLimitsJson: String = "{}"
    ): Map<String, Any> {
        val txMaps = transactions.map { tx ->
            buildMap<String, Any> {
                put("id", tx.id)
                put("amount", safeDouble(tx.amount))
                put("title", tx.title)
                put("type", tx.type.name)
                put("category", tx.category)
                tx.person?.let { put("person", it) }
                put("timestamp", tx.timestamp)
                tx.quantity?.let { put("quantity", safeDouble(it)) }
                tx.unitPrice?.let { put("unitPrice", safeDouble(it)) }
                tx.installments?.let { put("installments", it) }
                put("isPaid", tx.isPaid)
            }
        }

        val catMaps = categories.map { cat ->
            mapOf(
                "id" to cat.id,
                "name" to cat.name,
                "type" to cat.type
            )
        }

        val personMaps = persons.map { person ->
            mapOf(
                "id" to person.id,
                "name" to person.name
            )
        }

        val savingMaps = savings.map { saving ->
            mapOf(
                "id" to saving.id,
                "title" to saving.title,
                "targetAmount" to safeDouble(saving.targetAmount),
                "savedAmount" to safeDouble(saving.savedAmount),
                "timestamp" to saving.timestamp
            )
        }

        val besMaps = besPortfolios.map { bes ->
            mapOf(
                "id" to bes.id,
                "holderName" to bes.holderName,
                "startDate" to bes.startDate,
                "investment" to safeDouble(bes.investment),
                "investmentReturn" to safeDouble(bes.investmentReturn),
                "stateContribution" to safeDouble(bes.stateContribution),
                "stateContributionReturn" to safeDouble(bes.stateContributionReturn),
                "isRetired" to bes.isRetired
            )
        }

        return mapOf(
            "transactions" to txMaps,
            "categories" to catMaps,
            "persons" to personMaps,
            "savings" to savingMaps,
            "besPortfolios" to besMaps,
            "monthlyPaymentRulesJson" to monthlyPaymentRulesJson,
            "categoryBudgetLimitsJson" to categoryBudgetLimitsJson,
            "updatedAt" to System.currentTimeMillis()
        )
    }

    suspend fun backupDataDetailed(userId: String, data: Map<String, Any>): CloudSyncResult {
        val db = firestore ?: return CloudSyncResult.Failure(
            code = "NOT_CONFIGURED",
            userMessage = lastInitError ?: "Bulut servisi yapılandırılmamış."
        )
        if (userId.isBlank()) {
            return CloudSyncResult.Failure(
                code = "NO_USER",
                userMessage = "Bulut yedekleme için geçerli kullanıcı hesabı bulunamadı."
            )
        }

        val firebaseUid = firebaseAuth?.currentUser?.uid
        return try {
            withTimeout(SYNC_TIMEOUT_MS) {
                db.collection("users").document(userId).set(data).await()
            }
            CloudSyncResult.Success
        } catch (e: FirebaseFirestoreException) {
            // If Firestore rules restrict documents to /users/{request.auth.uid}, automatically fall back to firebaseUid
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED &&
                !firebaseUid.isNullOrBlank() &&
                firebaseUid != userId
            ) {
                try {
                    withTimeout(SYNC_TIMEOUT_MS) {
                        db.collection("users").document(firebaseUid).set(data).await()
                    }
                    return CloudSyncResult.Success
                } catch (fallbackEx: TimeoutCancellationException) {
                    Log.e(TAG, "Yedekleme (UID fallback) zaman aşımı", fallbackEx)
                    return CloudSyncResult.Failure(
                        code = "TIMEOUT",
                        userMessage = "Bulut sunucusu yanıt vermedi (zaman aşımı). İnternet bağlantınızı kontrol edin."
                    )
                } catch (fallbackEx: CancellationException) {
                    throw fallbackEx
                } catch (fallbackEx: Exception) {
                    Log.e(TAG, "Yedekleme (UID fallback) hatası", fallbackEx)
                    return mapExceptionToFailure(fallbackEx)
                }
            }
            Log.e(TAG, "Yedekleme Firestore hatası (${e.code})", e)
            mapExceptionToFailure(e)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Yedekleme zaman aşımına uğradı", e)
            CloudSyncResult.Failure(
                code = "TIMEOUT",
                userMessage = "Bulut sunucusu yanıt vermedi (zaman aşımı). İnternet bağlantınızı kontrol edin."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Yedekleme hatası", e)
            mapExceptionToFailure(e)
        }
    }

    suspend fun backupData(userId: String, data: Map<String, Any>): Boolean {
        return backupDataDetailed(userId, data) is CloudSyncResult.Success
    }

    suspend fun restoreData(userId: String): Map<String, Any>? {
        val db = firestore ?: return null
        if (userId.isBlank()) return null

        val firebaseUid = firebaseAuth?.currentUser?.uid
        val candidateIds = buildList {
            add(userId)
            if (!firebaseUid.isNullOrBlank() && firebaseUid != userId) {
                add(firebaseUid)
            }
        }

        var bestData: Map<String, Any>? = null
        var bestUpdatedAt = -1L

        for (docId in candidateIds) {
            try {
                val snapshot = withTimeout(SYNC_TIMEOUT_MS) {
                    db.collection("users").document(docId).get().await()
                }
                val docData = snapshot.data
                if (docData != null) {
                    val updatedAt = (docData["updatedAt"] as? Number)?.toLong() ?: 0L
                    if (bestData == null || updatedAt > bestUpdatedAt) {
                        bestData = docData
                        bestUpdatedAt = updatedAt
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Geri yükleme zaman aşımı ($docId)", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Geri yükleme hatası ($docId): ${e.message}", e)
            }
        }

        return bestData
    }

    private fun mapExceptionToFailure(e: Exception): CloudSyncResult.Failure {
        if (e is FirebaseFirestoreException) {
            val hasAuth = firebaseAuth?.currentUser != null
            val authHint = lastAuthError?.takeIf { it.isNotBlank() }
            return when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    val msg = when {
                        !hasAuth && authHint != null ->
                            "Yetki hatası (PERMISSION_DENIED): Firebase girişi yapılamadı ($authHint). Firebase Console > Authentication > Google sağlayıcısını ve Firestore kurallarını kontrol edin."
                        !hasAuth ->
                            "Yetki hatası (PERMISSION_DENIED): Firebase oturumu aktif değil. Çıkış yapıp Google ile yeniden giriş yapın veya Firestore güvenlik kurallarını kontrol edin."
                        else ->
                            "Yetki hatası (PERMISSION_DENIED): Firestore güvenlik kuralları yazma işlemini reddetti. Firebase Console > Firestore > Rules sekmesinden oturum açmış kullanıcılara izin verin."
                    }
                    CloudSyncResult.Failure("PERMISSION_DENIED", msg, e.message)
                }
                FirebaseFirestoreException.Code.UNAUTHENTICATED -> {
                    CloudSyncResult.Failure(
                        "UNAUTHENTICATED",
                        "Oturum doğrulanamadı (UNAUTHENTICATED). Çıkış yapıp Google hesabınızla tekrar giriş yapın.",
                        e.message
                    )
                }
                FirebaseFirestoreException.Code.NOT_FOUND -> {
                    CloudSyncResult.Failure(
                        "NOT_FOUND",
                        "Firestore veritabanı bulunamadı (NOT_FOUND). Firebase Console'da Cloud Firestore veritabanının oluşturulduğundan emin olun.",
                        e.message
                    )
                }
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> {
                    CloudSyncResult.Failure(
                        e.code.name,
                        "Bulut sunucusuna ulaşılamadı (${e.code.name}). İnternet bağlantınızı kontrol edin.",
                        e.message
                    )
                }
                FirebaseFirestoreException.Code.INVALID_ARGUMENT -> {
                    CloudSyncResult.Failure(
                        "INVALID_ARGUMENT",
                        "Yedekleme verisi reddedildi (INVALID_ARGUMENT). Veri boyutu sınırı veya alan formatı hatası: ${e.localizedMessage ?: ""}".trim(),
                        e.message
                    )
                }
                FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED -> {
                    CloudSyncResult.Failure(
                        "RESOURCE_EXHAUSTED",
                        "Firebase günlük yazma kotası doldu (RESOURCE_EXHAUSTED). Daha sonra tekrar deneyin.",
                        e.message
                    )
                }
                else -> {
                    CloudSyncResult.Failure(
                        e.code.name,
                        "Bulut yedekleme hatası (${e.code.name}): ${e.localizedMessage ?: "Bilinmeyen Firestore hatası"}",
                        e.message
                    )
                }
            }
        }
        return CloudSyncResult.Failure(
            code = e.javaClass.simpleName,
            userMessage = "Bulut yedekleme hatası: ${e.localizedMessage ?: e.javaClass.simpleName}",
            technicalDetail = e.message
        )
    }
}

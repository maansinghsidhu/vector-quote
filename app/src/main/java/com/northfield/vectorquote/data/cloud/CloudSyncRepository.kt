package com.northfield.vectorquote.data.cloud

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.northfield.vectorquote.BuildConfig
import com.northfield.vectorquote.R
import com.northfield.vectorquote.data.local.QuoteDao
import com.northfield.vectorquote.data.local.SavedQuoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class CloudSyncState(
    val isFirebaseConfigured: Boolean = false,
    val signedInEmail: String? = null,
    val signedInUid: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncedEpochMs: Long? = null,
    val statusMessage: String? = null,
)

class CloudSyncRepository(
    private val context: Context,
    private val quoteDao: QuoteDao,
) {
    private val _state = MutableStateFlow(CloudSyncState())
    val state: StateFlow<CloudSyncState> = _state.asStateFlow()

    init {
        refreshAuthState()
    }

    fun refreshAuthState() {
        val firebaseReady = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
        if (!firebaseReady) {
            _state.update { it.copy(isFirebaseConfigured = false, signedInEmail = null, signedInUid = null) }
            return
        }
        val auth = getTenantAuth()
        val user = auth?.currentUser
        _state.update {
            it.copy(
                isFirebaseConfigured = true,
                signedInEmail = user?.email,
                signedInUid = user?.uid,
            )
        }
    }

    suspend fun signInWithGoogle(activity: Activity): Result<String> = withContext(Dispatchers.IO) {
        val auth = getTenantAuth()
            ?: return@withContext Result.failure(IllegalStateException("Cloud sync is not configured in this build"))

        val clientId = runCatching {
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (resId != 0) context.getString(resId) else ""
        }.getOrDefault("")

        if (clientId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Missing Google Web Client ID"))
        }

        return@withContext runCatching {
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(clientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = auth.signInWithCredential(firebaseCred).await()
                val email = authResult.user?.email ?: context.getString(R.string.cloud_signed_in_fallback)
                _state.update {
                    it.copy(
                        signedInEmail = email,
                        signedInUid = authResult.user?.uid,
                        statusMessage = "Signed in as $email",
                    )
                }
                email
            } else {
                error("Unsupported credential type")
            }
        }.onFailure { err ->
            _state.update { it.copy(statusMessage = err.message ?: "Sign-in canceled") }
        }
    }

    fun signOut() {
        getTenantAuth()?.signOut()
        _state.update {
            it.copy(
                signedInEmail = null,
                signedInUid = null,
                statusMessage = "Signed out",
            )
        }
    }

    suspend fun syncQuotesNow(): Result<Int> = withContext(Dispatchers.IO) {
        val auth = getTenantAuth()
        val uid = auth?.currentUser?.uid
            ?: return@withContext Result.failure(IllegalStateException("Sign in first to sync quotes"))
        val db = getNamedFirestore()
            ?: return@withContext Result.failure(IllegalStateException("Firestore unavailable"))

        _state.update { it.copy(isSyncing = true, statusMessage = null) }
        return@withContext runCatching {
            val localQuotes = quoteDao.getAll()
            val collectionRef = db.collection("users")
                .document(uid)
                .collection("records")
                .document("dxf_quotes")
                .collection("items")

            for (quote in localQuotes) {
                val payload = mapOf(
                    "id" to quote.id,
                    "partName" to quote.partName,
                    "format" to quote.format,
                    "widthMm" to quote.widthMm,
                    "heightMm" to quote.heightMm,
                    "cutLengthMm" to quote.cutLengthMm,
                    "pierceCount" to quote.pierceCount,
                    "openLoopCount" to quote.openLoopCount,
                    "machineName" to quote.machineName,
                    "materialName" to quote.materialName,
                    "quantity" to quote.quantity,
                    "machineMinutes" to quote.machineMinutes,
                    "unitPrice" to quote.unitPrice,
                    "batchTotalPrice" to quote.batchTotalPrice,
                    "marginPercent" to quote.marginPercent,
                    "createdAtEpochMs" to quote.createdAtEpochMs,
                    "updatedAtEpochMs" to quote.updatedAtEpochMs,
                )
                collectionRef.document(quote.id).set(payload, SetOptions.merge()).await()
                quoteDao.upsert(quote.copy(syncedToCloud = true))
            }

            val remoteSnap = collectionRef.get().await()
            var imported = 0
            for (doc in remoteSnap.documents) {
                val id = doc.getString("id") ?: doc.id
                if (localQuotes.none { it.id == id }) {
                    val entity = SavedQuoteEntity(
                        id = id,
                        partName = doc.getString("partName") ?: "Synced Part",
                        format = doc.getString("format") ?: "DXF",
                        widthMm = doc.getDouble("widthMm") ?: 100.0,
                        heightMm = doc.getDouble("heightMm") ?: 100.0,
                        cutLengthMm = doc.getDouble("cutLengthMm") ?: 400.0,
                        pierceCount = (doc.getLong("pierceCount") ?: 1L).toInt(),
                        openLoopCount = (doc.getLong("openLoopCount") ?: 0L).toInt(),
                        machineName = doc.getString("machineName") ?: "CO2 Laser 130W",
                        materialName = doc.getString("materialName") ?: "Mild Steel A36 (3.0 mm)",
                        quantity = (doc.getLong("quantity") ?: 1L).toInt(),
                        machineMinutes = doc.getDouble("machineMinutes") ?: 1.0,
                        unitPrice = doc.getDouble("unitPrice") ?: 25.0,
                        batchTotalPrice = doc.getDouble("batchTotalPrice") ?: 25.0,
                        marginPercent = doc.getDouble("marginPercent") ?: 30.0,
                        createdAtEpochMs = doc.getLong("createdAtEpochMs") ?: System.currentTimeMillis(),
                        updatedAtEpochMs = doc.getLong("updatedAtEpochMs") ?: System.currentTimeMillis(),
                        rawVectorContent = "",
                        syncedToCloud = true,
                    )
                    quoteDao.upsert(entity)
                    imported++
                }
            }

            val now = System.currentTimeMillis()
            _state.update {
                it.copy(
                    isSyncing = false,
                    lastSyncedEpochMs = now,
                    statusMessage = "Synced ${localQuotes.size} quotes ($imported pulled)",
                )
            }
            localQuotes.size + imported
        }.onFailure { err ->
            _state.update { it.copy(isSyncing = false, statusMessage = err.message ?: "Sync failed") }
        }
    }

    private fun getTenantAuth(): FirebaseAuth? = runCatching {
        if (FirebaseApp.getApps(context).isEmpty()) return null
        FirebaseAuth.getInstance().apply {
            setTenantId(BuildConfig.FIREBASE_TENANT_ID)
        }
    }.getOrNull()

    private fun getNamedFirestore(): FirebaseFirestore? = runCatching {
        if (FirebaseApp.getApps(context).isEmpty()) return null
        FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)
    }.getOrNull()
}

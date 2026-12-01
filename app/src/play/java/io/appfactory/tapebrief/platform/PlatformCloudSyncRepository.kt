package io.appfactory.tapebrief.platform

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.tapebrief.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_FIRESTORE_PAYLOAD_BYTES = 524_288
private const val MAX_FIRESTORE_ITEM_COUNT = 100_000
private const val PREVIEW_SNAPSHOT_REL_PATH = "snapshots/play-studio-snapshot.json"

/**
 * Play-flavor Firestore backup & deletion strictly bound to Named Firestore Database
 * `BuildConfig.FIRESTORE_DATABASE_ID` (`tapebrief`). Falls back cleanly to a local preview
 * snapshot when `google-services.json` is absent in public CI or Robolectric.
 */
class PlatformCloudSyncRepository(
    private val context: Context,
) : CloudSyncRepository {
    private val isRobolectric: Boolean = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    override val isCloudSyncSupported: Boolean = true

    @SuppressLint("DiscouragedApi")
    private fun hasGoogleAppId(): Boolean {
        val resId = context.resources.getIdentifier("google_app_id", "string", context.packageName)
        return resId != 0 && context.getString(resId).isNotBlank()
    }

    private fun hasLiveFirebase(): Boolean = !isRobolectric &&
        hasGoogleAppId() &&
        runCatching {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        }.getOrDefault(false)

    private fun studioFirestore(): FirebaseFirestore {
        val databaseId = BuildConfig.FIRESTORE_DATABASE_ID.trim()
        check(databaseId.isNotEmpty()) {
            "FIRESTORE_DATABASE_ID must be configured for Play builds."
        }
        return FirebaseFirestore.getInstance(FirebaseApp.getInstance(), databaseId)
    }

    override suspend fun syncStudioBackup(
        accountState: AccountState,
        backupJson: String,
        itemCount: Int,
        preferencesMap: Map<String, Any>,
    ): Result<CloudSyncOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val signedIn =
                accountState as? AccountState.SignedIn
                    ?: error("Sign in to sync your studio transcripts and briefs.")
            require(itemCount in 0..MAX_FIRESTORE_ITEM_COUNT) {
                "Tape count exceeds cloud backup capacity."
            }
            val payloadBytes = backupJson.toByteArray(Charsets.UTF_8).size
            require(payloadBytes <= MAX_FIRESTORE_PAYLOAD_BYTES) {
                "Backup exceeds the 512 KB cloud limit. Use Local JSON Export for full archives."
            }
            val now = System.currentTimeMillis()
            if (hasLiveFirebase() && !signedIn.isPreviewSession) {
                val db = studioFirestore()
                val userDoc = db.collection("users").document(signedIn.uid)
                val backupPayload =
                    mapOf(
                        "updatedAtMs" to now,
                        "payloadJson" to backupJson,
                        "itemCount" to itemCount,
                    )
                userDoc.collection("backups").document("studio").set(backupPayload).await()
                val safePrefs = preferencesMap.toMutableMap().apply { put("updatedAtMs", now) }
                userDoc.collection("preferences").document("studio").set(safePrefs).await()
                CloudSyncOutcome(
                    syncedAtMs = now,
                    itemCount = itemCount,
                    destinationLabel = "Cloud Backup (${signedIn.email})",
                    summary = "Synced $itemCount tape(s) to private cloud studio",
                )
            } else {
                val target = File(context.filesDir, PREVIEW_SNAPSHOT_REL_PATH).apply {
                    parentFile?.mkdirs()
                }
                target.writeText(backupJson, Charsets.UTF_8)
                CloudSyncOutcome(
                    syncedAtMs = now,
                    itemCount = itemCount,
                    destinationLabel = "Cloud Preview Snapshot (${signedIn.email})",
                    summary = "Saved $itemCount tape(s) to preview snapshot",
                )
            }
        }
    }

    override suspend fun restoreStudioBackup(accountState: AccountState): Result<String?> = withContext(Dispatchers.IO) {
        runCatching {
            val signedIn =
                accountState as? AccountState.SignedIn
                    ?: error("Sign in to restore from cloud backup.")
            if (hasLiveFirebase() && !signedIn.isPreviewSession) {
                val snap =
                    studioFirestore()
                        .collection("users")
                        .document(signedIn.uid)
                        .collection("backups")
                        .document("studio")
                        .get()
                        .await()
                snap.getString("payloadJson")
            } else {
                File(context.filesDir, PREVIEW_SNAPSHOT_REL_PATH).takeIf { it.exists() }?.readText(Charsets.UTF_8)
            }
        }
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            File(context.filesDir, PREVIEW_SNAPSHOT_REL_PATH).takeIf { it.exists() }?.delete()
            if (hasLiveFirebase() && uid.isNotBlank()) {
                val userDoc = studioFirestore().collection("users").document(uid)
                val backupDocs = userDoc.collection("backups").get().await()
                for (doc in backupDocs.documents) {
                    doc.reference.delete().await()
                }
                val prefDocs = userDoc.collection("preferences").get().await()
                for (doc in prefDocs.documents) {
                    doc.reference.delete().await()
                }
            }
            Unit
        }
    }
}

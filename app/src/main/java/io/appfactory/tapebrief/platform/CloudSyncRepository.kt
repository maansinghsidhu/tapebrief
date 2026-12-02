package io.appfactory.tapebrief.platform

data class CloudSyncOutcome(
    val syncedAtMs: Long,
    val itemCount: Int,
    val destinationLabel: String,
    val summary: String,
)

/**
 * Flavor-isolated cloud backup & preference sync contract.
 * `foss` stays 100% offline; `play` isolates all sync and deletion to Named Firestore Database `tapebrief`.
 */
interface CloudSyncRepository {
    val isCloudSyncSupported: Boolean

    suspend fun syncStudioBackup(
        accountState: AccountState,
        backupJson: String,
        itemCount: Int,
        preferencesMap: Map<String, Any>,
    ): Result<CloudSyncOutcome>

    suspend fun restoreStudioBackup(accountState: AccountState): Result<String?>

    suspend fun deleteUserCloudData(uid: String): Result<Unit>
}

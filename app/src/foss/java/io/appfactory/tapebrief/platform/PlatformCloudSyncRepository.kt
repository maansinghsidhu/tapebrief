package io.appfactory.tapebrief.platform

/**
 * Zero-network, zero-Firebase FOSS implementation of [CloudSyncRepository].
 * FOSS builds keep all backups local via JSON file export.
 */
class PlatformCloudSyncRepository : CloudSyncRepository {
    override val isCloudSyncSupported: Boolean = false

    override suspend fun syncStudioBackup(
        accountState: AccountState,
        backupJson: String,
        itemCount: Int,
        preferencesMap: Map<String, Any>,
    ): Result<CloudSyncOutcome> = Result.failure(
        IllegalStateException("Cloud sync is unavailable in the FOSS build. Use Local JSON Export instead."),
    )

    override suspend fun restoreStudioBackup(accountState: AccountState): Result<String?> = Result.success(null)

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = Result.success(Unit)
}

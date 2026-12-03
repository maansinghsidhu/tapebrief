package io.appfactory.tapebrief.platform

import android.content.Context
import io.appfactory.tapebrief.domain.brief.BriefGenerator
import io.appfactory.tapebrief.domain.brief.OnDeviceBriefEngine

object PlatformProviders {
    fun createAccountAuthRepository(@Suppress("UNUSED_PARAMETER") context: Context): AccountAuthRepository =
        PlatformAccountAuthRepository()

    fun createCloudSyncRepository(@Suppress("UNUSED_PARAMETER") context: Context): CloudSyncRepository =
        PlatformCloudSyncRepository()

    fun createByokBriefConfigRepository(@Suppress("UNUSED_PARAMETER") context: Context): ByokBriefConfigRepository =
        NoOpByokBriefConfigRepository()

    fun createBriefGenerator(@Suppress("UNUSED_PARAMETER") byokConfig: ByokBriefConfigRepository): BriefGenerator =
        OnDeviceBriefEngine()

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}

package io.appfactory.tapebrief.platform

import android.content.Context
import io.appfactory.tapebrief.domain.brief.BriefGenerator
import io.appfactory.tapebrief.domain.brief.OnDeviceBriefEngine

object PlatformProviders {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository =
        PlatformAccountAuthRepository(context.applicationContext)

    fun createCloudSyncRepository(context: Context): CloudSyncRepository =
        PlatformCloudSyncRepository(context.applicationContext)

    fun createByokBriefConfigRepository(context: Context): ByokBriefConfigRepository =
        PlayByokBriefConfigRepository(context.applicationContext)

    fun createBriefGenerator(byokConfig: ByokBriefConfigRepository): BriefGenerator =
        (byokConfig as? PlayByokBriefConfigRepository)?.let { PlayBriefGenerator(it) }
            ?: OnDeviceBriefEngine()

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}

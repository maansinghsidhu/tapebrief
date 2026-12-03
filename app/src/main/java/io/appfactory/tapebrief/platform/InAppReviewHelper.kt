package io.appfactory.tapebrief.platform

import android.app.Activity

interface InAppReviewHelper {
    fun requestReviewIfEligible(activity: Activity)
}

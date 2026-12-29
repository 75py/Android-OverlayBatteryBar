package com.nagopy.android.overlaybatterybar

import android.app.Activity
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.android.play.agesignals.AgeSignalsAccessRequest
import com.google.android.play.agesignals.AgeSignalsAccessResult
import com.google.android.play.agesignals.AgeSignalsManager
import com.google.android.play.agesignals.AgeSignalsRequest
import com.google.android.play.agesignals.AgeSignalsResult
import com.google.android.play.agesignals.ApplicableAgeFeaturesRequest
import com.google.android.play.agesignals.ApplicableAgeFeaturesResult
import com.google.android.play.agesignals.model.AgeSignalsStatus
import com.google.android.play.agesignals.model.ApplicableAgeFeature
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
class AgeSignalTest {

    private val calls = mutableListOf<String>()

    private fun request(features: Task<ApplicableAgeFeaturesResult>, status: Int = AgeSignalsStatus.SHARED) {
        val manager = object : AgeSignalsManager {
            override fun getApplicableAgeFeatures(request: ApplicableAgeFeaturesRequest) =
                features.also { calls += "features" }

            override fun requestAgeSignalsAccess(request: AgeSignalsAccessRequest): Task<AgeSignalsAccessResult> {
                calls += "access"
                return Tasks.forResult(AgeSignalsAccessResult.builder().setAgeSignalsStatus(status).build())
            }

            override fun checkAgeSignals(request: AgeSignalsRequest): Task<AgeSignalsResult> {
                calls += "check"
                return Tasks.forResult(AgeSignalsResult.builder().build())
            }
        }
        requestAgeSignal(Robolectric.buildActivity(Activity::class.java).get(), manager)
        repeat(5) { ShadowLooper.idleMainLooper() }
    }

    private fun features(vararg values: Int) =
        Tasks.forResult(ApplicableAgeFeaturesResult.builder().setFeatures(values.toSet()).build())

    @Test
    fun requestsTheSignalWhereSharingIsMandatory() {
        request(features(ApplicableAgeFeature.MANDATORY_SHARING))
        assertEquals(listOf("features", "access", "check"), calls)
    }

    @Test
    fun requestsNothingElsewhere() {
        request(features())
        assertEquals(listOf("features"), calls)
    }

    @Test
    fun stopsWhenTheSignalIsNotShared() {
        request(features(ApplicableAgeFeature.MANDATORY_SHARING), AgeSignalsStatus.VERIFICATION_REQUIRED)
        assertEquals(listOf("features", "access"), calls)
    }

    @Test
    fun ignoresFailures() {
        request(Tasks.forException(IllegalStateException("No Play Store")))
        assertEquals(listOf("features"), calls)
    }
}

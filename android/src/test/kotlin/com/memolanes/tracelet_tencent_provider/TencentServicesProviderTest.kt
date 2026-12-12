package com.memolanes.tracelet_tencent_provider

import com.ikolvi.tracelet.sdk.wrapper.AospActivityRecognitionClient
import com.ikolvi.tracelet.sdk.wrapper.AospEventExtractor
import com.ikolvi.tracelet.sdk.wrapper.AospGeofencingClient
import com.ikolvi.tracelet.sdk.wrapper.PlayEventExtractor
import com.ikolvi.tracelet.sdk.wrapper.TraceletLocationClient
import com.ikolvi.tracelet.sdk.wrapper.TraceletServices
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], manifest = Config.NONE,
    instrumentedPackages = ["com.ikolvi.tracelet.sdk.wrapper.TraceletServices"],
    shadows = [GmsAvailabilityProbeShadow::class])
class TencentServicesProviderTest {
    @Before fun resetProbe() {
        GmsAvailabilityProbeShadow.calls = 0
        GmsAvailabilityProbeShadow.available = false
        GmsAvailabilityProbeShadow.failure = null
    }

    @Test fun constructionAndLocationAccessDoNotProbeAndDelegatedServicesResolveOnce() {
        val context = RuntimeEnvironment.getApplication()
        val client = mock(TraceletLocationClient::class.java)
        val provider = TencentServicesProvider(context, client)
        TraceletServices.setProvider(provider)

        assertEquals(0, GmsAvailabilityProbeShadow.calls)
        assertSame(client, provider.getLocationClient(context))
        assertEquals(0, GmsAvailabilityProbeShadow.calls)

        assertTrue(provider.getGeofencingClient(context) is AospGeofencingClient)
        assertEquals(1, GmsAvailabilityProbeShadow.calls)
        assertTrue(provider.getActivityRecognitionClient(context) is AospActivityRecognitionClient)
        assertTrue(provider.getEventExtractor() is AospEventExtractor)
        assertTrue(provider.getGeofencingClient(context) is AospGeofencingClient)
        assertEquals(1, GmsAvailabilityProbeShadow.calls)
        assertSame(provider, TraceletServices.getProvider(context))
    }

    @Test fun gmsAvailabilitySelectsThePlayProviderOnlyOnDelegatedAccess() {
        val context = RuntimeEnvironment.getApplication()
        GmsAvailabilityProbeShadow.available = true
        val provider = TencentServicesProvider(context, mock(TraceletLocationClient::class.java))
        TraceletServices.setProvider(provider)

        assertEquals(0, GmsAvailabilityProbeShadow.calls)
        assertTrue(provider.getEventExtractor() is PlayEventExtractor)
        assertTrue(provider.getEventExtractor() is PlayEventExtractor)
        assertEquals(1, GmsAvailabilityProbeShadow.calls)
    }

    @Test fun fallbackResolutionLogsThrowablesAndRetainsTheAospProvider() {
        val context = RuntimeEnvironment.getApplication()
        val failure = LinkageError("GMS linkage unavailable")
        GmsAvailabilityProbeShadow.failure = failure
        val provider = TencentServicesProvider(context, mock(TraceletLocationClient::class.java))

        assertEquals(0, GmsAvailabilityProbeShadow.calls)
        assertTrue(provider.getEventExtractor() is AospEventExtractor)
        assertTrue(provider.getActivityRecognitionClient(context) is AospActivityRecognitionClient)
        assertEquals(1, GmsAvailabilityProbeShadow.calls)
        val log = ShadowLog.getLogsForTag("TraceletTencentProvider").single {
            it.msg == "Could not resolve Tracelet fallback provider; using AOSP services"
        }
        assertSame(failure, log.throwable)
    }
}

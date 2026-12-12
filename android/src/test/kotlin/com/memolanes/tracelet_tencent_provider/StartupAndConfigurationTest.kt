package com.memolanes.tracelet_tencent_provider

import android.os.Looper
import com.ikolvi.tracelet.sdk.wrapper.AospActivityRecognitionClient
import com.ikolvi.tracelet.sdk.wrapper.AospEventExtractor
import com.ikolvi.tracelet.sdk.wrapper.AospGeofencingClient
import com.ikolvi.tracelet.sdk.wrapper.TraceletLocationRequest
import com.ikolvi.tracelet.sdk.wrapper.TraceletServices
import com.tencent.map.geolocation.TencentLocationManager
import com.tencent.map.geolocation.TencentLocationManagerOptions
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.`when` as whenever
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], manifest = Config.NONE,
    instrumentedPackages = ["com.ikolvi.tracelet.sdk.wrapper.TraceletServices"],
    shadows = [GmsAvailabilityProbeShadow::class])
class StartupAndConfigurationTest {
    @Test fun startupRegistersWithoutFlutterAndDelegatesNonLocationServices() {
        val context = RuntimeEnvironment.getApplication()
        TraceletServices.setProvider(null)
        GmsAvailabilityProbeShadow.calls = 0
        GmsAvailabilityProbeShadow.available = false
        GmsAvailabilityProbeShadow.failure = null

        mockStatic(TencentLocationManager::class.java).use { managers ->
            mockStatic(TencentLocationManagerOptions::class.java).use { options ->
                Robolectric.buildContentProvider(TencentStartupProvider::class.java).create()
                managers.verifyNoInteractions()
                options.verifyNoInteractions()
            }
        }
        val installed = TraceletServices.getProvider(context)
        val client = installed.getLocationClient(context) as TencentLocationClient
        assertSame(client, installed.getLocationClient(context))
        assertEquals(0, GmsAvailabilityProbeShadow.calls)
        assertEquals(false, client.status(true)["initialized"])
        assertSame(TencentRuntime.install(context), TencentRuntime.requireInstalled())
        assertEquals(0, GmsAvailabilityProbeShadow.calls)
        assertTrue(installed.getActivityRecognitionClient(context) is AospActivityRecognitionClient)
        assertTrue(installed.getGeofencingClient(context) is AospGeofencingClient)
        assertTrue(installed.getEventExtractor() is AospEventExtractor)
        assertEquals(1, GmsAvailabilityProbeShadow.calls)

        val plugin = TraceletTencentProviderPlugin()
        val result = RecordingResult()
        plugin.onMethodCall(MethodCall("configure", mapOf(
            "androidApiKey" to "test-key",
        )), result)
        assertNull(result.errorCode)
        assertTrue(result.successCalled)
        assertEquals("test-key", PreferencesConfigurationStore(context).load().apiKey)
        assertEquals(false, client.status(true)["initialized"])

        val binding = mock(FlutterPlugin.FlutterPluginBinding::class.java)
        whenever(binding.binaryMessenger).thenReturn(mock(BinaryMessenger::class.java))
        plugin.onAttachedToEngine(binding)
        plugin.onDetachedFromEngine(binding)
        assertSame(installed, TraceletServices.getProvider(context))
        assertTrue(TencentRuntime.requireInstalled().isCurrentProvider())
    }

    @Test fun persistedConfigurationRecoversWithoutADartSetupCall() {
        val context = RuntimeEnvironment.getApplication()
        PreferencesConfigurationStore(context).save(Configuration("persisted-key"))
        val backend = FakeBackend()
        val recovered = TencentLocationClient(PreferencesConfigurationStore(context), backend)
        recovered.requestLocationUpdates(
            TraceletLocationRequest(100, 1_000), RecordingCallback(), Looper.getMainLooper(),
        )
        assertEquals("persisted-key", backend.lockedKey)
        assertTrue(backend.initialized)
        assertEquals("persisted-key", PreferencesConfigurationStore(context).load().apiKey)
    }

    @Test fun startupManifestIsEarlyAndNotExported() {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/AndroidManifest.xml"))
        val provider = document.getElementsByTagName("provider").item(0).attributes
        assertEquals("200", provider.getNamedItem("android:initOrder").nodeValue)
        assertEquals("false", provider.getNamedItem("android:exported").nodeValue)
        assertTrue(provider.getNamedItem("android:authorities").nodeValue
            .endsWith(".tracelet-tencent-provider-startup"))
    }

    private class RecordingResult : MethodChannel.Result {
        var successCalled = false
        var errorCode: String? = null
        override fun success(result: Any?) { successCalled = true }
        override fun error(errorCode: String, errorMessage: String?, errorDetails: Any?) {
            this.errorCode = errorCode
        }
        override fun notImplemented() { throw AssertionError("Method was not implemented") }
    }
}

package com.memolanes.tracelet_tencent_provider

import android.content.Context
import android.util.Log
import com.ikolvi.tracelet.sdk.wrapper.AospServicesProvider
import com.ikolvi.tracelet.sdk.wrapper.TraceletLocationClient
import com.ikolvi.tracelet.sdk.wrapper.TraceletServices
import com.ikolvi.tracelet.sdk.wrapper.TraceletServicesProvider

/** Only acquisition is replaced; geofences, motion and event decoding stay with the host. */
internal class TencentServicesProvider(
    context: Context,
    private val client: TraceletLocationClient,
) : TraceletServicesProvider {
    private val app = context.applicationContext
    private val original: TraceletServicesProvider by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        // Resolving through getProvider would return this provider and recurse.
        try {
            if (TraceletServices.isGmsAvailable(app)) {
                Class.forName("com.ikolvi.tracelet.sdk.wrapper.PlayServicesProvider")
                    .getDeclaredConstructor()
                    .newInstance() as TraceletServicesProvider
            } else {
                AospServicesProvider()
            }
        } catch (error: Throwable) {
            Log.e("TraceletTencentProvider", "Could not resolve Tracelet fallback provider; using AOSP services", error)
            AospServicesProvider()
        }
    }

    override fun getLocationClient(context: Context) = client
    override fun getGeofencingClient(context: Context) = original.getGeofencingClient(context)
    override fun getActivityRecognitionClient(context: Context) = original.getActivityRecognitionClient(context)
    override fun getEventExtractor() = original.getEventExtractor()
}

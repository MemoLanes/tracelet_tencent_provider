package com.memolanes.tracelet_tencent_provider

import android.util.Log
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel

class TraceletTencentProviderPlugin : FlutterPlugin, MethodChannel.MethodCallHandler {
    private var channel: MethodChannel? = null

    override fun onAttachedToEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        channel = MethodChannel(binding.binaryMessenger, "tracelet_tencent_provider").also {
            it.setMethodCallHandler(this)
        }
    }

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        channel?.setMethodCallHandler(null)
        channel = null
        // Background acquisition belongs to the native process, not this Flutter engine.
    }

    override fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        try {
            when (call.method) {
                "configure" -> {
                    val key = requireNotNull(call.argument<String>("androidApiKey")) { "androidApiKey is required" }
                    TencentRuntime.requireInstalled().client.configure(key.trim())
                    result.success(null)
                }
                "getStatus" -> {
                    val runtime = TencentRuntime.requireInstalled()
                    result.success(runtime.client.status(runtime.isCurrentProvider()))
                }
                else -> result.notImplemented()
            }
        } catch (error: Exception) {
            Log.e("TraceletTencentProvider", "Native adapter operation failed: " + call.method, error)
            val code = when (error) {
                is IllegalArgumentException -> "INVALID_ARGUMENT"
                is SecurityException -> "PERMISSION_DENIED"
                is IllegalStateException -> "ADAPTER_STATE"
                else -> "NATIVE_ERROR"
            }
            result.error(code, error.message, Log.getStackTraceString(error))
        }
    }
}

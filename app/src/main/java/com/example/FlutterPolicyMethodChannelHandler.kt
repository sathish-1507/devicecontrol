package com.example

import android.content.Context
import android.util.Log

/**
 * Interface definition for Flutter MethodChannel Result callbacks to allow
 * standalone compilation while providing drop-in integration with
 * `io.flutter.plugin.common.MethodChannel.Result` when used in a Flutter build.
 */
interface MethodChannelResultCallback {
    fun success(result: Any?)
    fun error(errorCode: String, errorMessage: String?, errorDetails: Any?)
    fun notImplemented()
}

/**
 * Handles incoming MethodChannel calls on `com.seeknow.device_control/policy`.
 *
 * Designed to execute calls directly from Flutter or Android integration tests,
 * dispatching to [CameraPolicyManager] and returning structured diagnostic results.
 */
class FlutterPolicyMethodChannelHandler(private val context: Context) {

    companion object {
        const val CHANNEL_NAME = "com.seeknow.device_control/policy"
        const val TAG = "CameraControlPOC"
    }

    fun handleMethodCall(
        method: String,
        arguments: Map<String, Any?>?,
        result: MethodChannelResultCallback
    ) {
        Log.d(TAG, "Method received: $method with args: $arguments")
        try {
            when (method) {
                "isDeviceOwner" -> {
                    val isOwner = CameraPolicyManager.isDeviceOwner(context)
                    result.success(isOwner)
                }

                "isAdminActive" -> {
                    val isActive = CameraPolicyManager.isAdminActive(context)
                    result.success(isActive)
                }

                "isCameraBlocked" -> {
                    val isBlocked = CameraPolicyManager.isCameraBlocked(context)
                    result.success(isBlocked)
                }

                "getDeviceInfo" -> {
                    val info = CameraPolicyManager.getDeviceInfoMap(context)
                    result.success(info)
                }

                "blockCamera" -> {
                    val opResult = CameraPolicyManager.blockCamera(context)
                    val response = mapOf(
                        "success" to opResult.success,
                        "isCameraBlocked" to opResult.isCameraBlocked,
                        "message" to opResult.message,
                        "error" to opResult.error
                    )
                    if (opResult.success) {
                        result.success(response)
                    } else {
                        // Return structured error or map depending on client preference
                        result.success(response)
                    }
                }

                "unblockCamera" -> {
                    val opResult = CameraPolicyManager.unblockCamera(context)
                    val response = mapOf(
                        "success" to opResult.success,
                        "isCameraBlocked" to opResult.isCameraBlocked,
                        "message" to opResult.message,
                        "error" to opResult.error
                    )
                    result.success(response)
                }

                else -> {
                    Log.w(TAG, "Unrecognized method: $method")
                    result.notImplemented()
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException executing $method: ${e.message}", e)
            result.error(
                "SECURITY_EXCEPTION",
                "Device management privilege missing: ${e.localizedMessage}",
                mapOf("method" to method, "exception" to e.javaClass.simpleName)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected exception executing $method: ${e.message}", e)
            result.error(
                "UNEXPECTED_ERROR",
                e.localizedMessage ?: "Unknown native error",
                mapOf("method" to method, "exception" to e.javaClass.simpleName)
            )
        }
    }
}

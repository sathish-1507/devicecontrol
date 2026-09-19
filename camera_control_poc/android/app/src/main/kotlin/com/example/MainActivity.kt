package com.example

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.os.Build
import android.util.Log
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

/**
 * Standard FlutterActivity subclass bridging Flutter's MethodChannel
 * `com.seeknow.device_control/policy` to native Android Enterprise DevicePolicyManager.
 */
class MainActivity : FlutterActivity() {

    companion object {
        private const val CHANNEL = "com.seeknow.device_control/policy"
        private const val TAG = "CameraControlPOC"
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL).setMethodCallHandler { call, result ->
            Log.d(TAG, "Method received: ${call.method}")
            val context = applicationContext
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val adminComponent = CameraAdminReceiver.getComponentName(context)

            try {
                when (call.method) {
                    "isDeviceOwner" -> {
                        val isOwner = dpm.isDeviceOwnerApp(context.packageName)
                        Log.d(TAG, "Device Owner query: $isOwner")
                        result.success(isOwner)
                    }

                    "isAdminActive" -> {
                        val isActive = dpm.isAdminActive(adminComponent)
                        Log.d(TAG, "Device Admin query: $isActive")
                        result.success(isActive)
                    }

                    "isCameraBlocked" -> {
                        val adminDisabled = if (dpm.isAdminActive(adminComponent)) {
                            dpm.getCameraDisabled(adminComponent)
                        } else {
                            false
                        }
                        val globalDisabled = try {
                            dpm.getCameraDisabled(null)
                        } catch (_: Exception) {
                            false
                        }
                        val isBlocked = adminDisabled || globalDisabled
                        Log.d(TAG, "Camera blocked query: $isBlocked")
                        result.success(isBlocked)
                    }

                    "blockCamera" -> {
                        Log.i(TAG, "Block camera requested")
                        if (!dpm.isAdminActive(adminComponent) && !dpm.isDeviceOwnerApp(context.packageName)) {
                            val msg = "Cannot block camera because this device has not been provisioned for device management."
                            Log.w(TAG, msg)
                            result.success(
                                mapOf(
                                    "success" to false,
                                    "isCameraBlocked" to false,
                                    "message" to msg,
                                    "error" to "MANAGEMENT_AUTHORITY_MISSING"
                                )
                            )
                            return@setMethodCallHandler
                        }

                        dpm.setCameraDisabled(adminComponent, true)
                        val verified = dpm.getCameraDisabled(adminComponent)
                        Log.i(TAG, "Camera policy applied. Verified: $verified")
                        result.success(
                            mapOf(
                                "success" to verified,
                                "isCameraBlocked" to verified,
                                "message" to if (verified) "Camera access has been disabled by device policy." else "Verification failed."
                            )
                        )
                    }

                    "unblockCamera" -> {
                        Log.i(TAG, "Unblock camera requested")
                        if (!dpm.isAdminActive(adminComponent) && !dpm.isDeviceOwnerApp(context.packageName)) {
                            val msg = "Cannot unblock camera: Device Admin / Owner is not active."
                            Log.w(TAG, msg)
                            result.success(
                                mapOf(
                                    "success" to false,
                                    "isCameraBlocked" to true,
                                    "message" to msg,
                                    "error" to "MANAGEMENT_AUTHORITY_MISSING"
                                )
                            )
                            return@setMethodCallHandler
                        }

                        dpm.setCameraDisabled(adminComponent, false)
                        val verified = dpm.getCameraDisabled(adminComponent)
                        Log.i(TAG, "Camera policy removed. Verified blocked: $verified")
                        result.success(
                            mapOf(
                                "success" to !verified,
                                "isCameraBlocked" to verified,
                                "message" to if (!verified) "Camera access has been restored by device policy." else "Verification failed, still blocked."
                            )
                        )
                    }

                    "getDeviceInfo" -> {
                        val isOwner = dpm.isDeviceOwnerApp(context.packageName)
                        val isActive = dpm.isAdminActive(adminComponent)
                        val adminDisabled = if (isActive) dpm.getCameraDisabled(adminComponent) else false
                        val globalDisabled = try { dpm.getCameraDisabled(null) } catch (_: Exception) { false }

                        result.success(
                            mapOf(
                                "isDeviceOwner" to isOwner,
                                "isAdminActive" to isActive,
                                "isCameraBlocked" to (adminDisabled || globalDisabled),
                                "deviceManufacturer" to (Build.MANUFACTURER ?: "Android"),
                                "deviceModel" to (Build.MODEL ?: "Device"),
                                "androidVersion" to (Build.VERSION.RELEASE ?: "14"),
                                "sdkInt" to Build.VERSION.SDK_INT,
                                "packageName" to context.packageName,
                                "adminComponent" to adminComponent.flattenToShortString()
                            )
                        )
                    }

                    else -> {
                        Log.w(TAG, "Not implemented: ${call.method}")
                        result.notImplemented()
                    }
                }
            } catch (e: SecurityException) {
                Log.e(TAG, "SecurityException: ${e.message}", e)
                result.error("SECURITY_EXCEPTION", e.localizedMessage, null)
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected exception: ${e.message}", e)
                result.error("UNEXPECTED_ERROR", e.localizedMessage, null)
            }
        }
    }
}

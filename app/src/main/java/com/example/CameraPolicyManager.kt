package com.example

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.util.Log

/**
 * Result data class for camera policy operations.
 */
data class PolicyOperationResult(
    val success: Boolean,
    val isCameraBlocked: Boolean,
    val message: String,
    val error: String? = null
)

/**
 * Device status data class.
 */
data class DevicePolicyInfo(
    val isDeviceOwner: Boolean,
    val isProfileOwner: Boolean,
    val isAdminActive: Boolean,
    val isCameraBlocked: Boolean,
    val deviceManufacturer: String,
    val deviceModel: String,
    val androidVersion: String,
    val sdkInt: Int,
    val packageName: String,
    val adminComponent: String
)

/**
 * Native Android Enterprise policy implementation using [DevicePolicyManager].
 *
 * This singleton enforces camera policy restrictions using Android's
 * official enterprise APIs:
 * - [DevicePolicyManager.setCameraDisabled]
 * - [DevicePolicyManager.getCameraDisabled]
 * - [DevicePolicyManager.isDeviceOwnerApp]
 * - [DevicePolicyManager.isAdminActive]
 */
object CameraPolicyManager {

    const val TAG = "CameraControlPOC"

    fun getAdminComponent(context: Context): ComponentName {
        return CameraAdminReceiver.getComponentName(context)
    }

    private fun getDpm(context: Context): DevicePolicyManager {
        return context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    }

    /**
     * Checks if this package is the active Device Owner of the device.
     */
    fun isDeviceOwner(context: Context): Boolean {
        return try {
            val dpm = getDpm(context)
            val isOwner = dpm.isDeviceOwnerApp(context.packageName)
            Log.d(TAG, "Device Owner status: $isOwner")
            isOwner
        } catch (e: Exception) {
            Log.e(TAG, "Error checking Device Owner status", e)
            false
        }
    }

    /**
     * Checks if this package is a Profile Owner (e.g. Work Profile).
     */
    fun isProfileOwner(context: Context): Boolean {
        return try {
            val dpm = getDpm(context)
            val isProfile = dpm.isProfileOwnerApp(context.packageName)
            Log.d(TAG, "Profile Owner status: $isProfile")
            isProfile
        } catch (e: Exception) {
            Log.e(TAG, "Error checking Profile Owner status", e)
            false
        }
    }

    /**
     * Checks if the DeviceAdminReceiver is active.
     */
    fun isAdminActive(context: Context): Boolean {
        return try {
            val dpm = getDpm(context)
            val adminComponent = getAdminComponent(context)
            val isActive = dpm.isAdminActive(adminComponent)
            Log.d(TAG, "Admin status: $isActive")
            isActive
        } catch (e: Exception) {
            Log.e(TAG, "Error checking Admin active status", e)
            false
        }
    }

    /**
     * Queries the actual camera disabled state from Android DevicePolicyManager.
     */
    fun isCameraBlocked(context: Context): Boolean {
        return try {
            val dpm = getDpm(context)
            val adminComponent = getAdminComponent(context)
            // Query for our specific admin, or fall back to device-wide check (passing null queries all admins)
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
            val blocked = adminDisabled || globalDisabled
            Log.d(TAG, "Camera policy query: blocked=$blocked (admin=$adminDisabled, global=$globalDisabled)")
            blocked
        } catch (e: Exception) {
            Log.e(TAG, "Error querying camera status", e)
            false
        }
    }

    /**
     * Blocks camera device-wide using [DevicePolicyManager.setCameraDisabled].
     */
    fun blockCamera(context: Context): PolicyOperationResult {
        Log.i(TAG, "Block camera requested")
        val dpm = getDpm(context)
        val adminComponent = getAdminComponent(context)

        // Validate authority
        val adminActive = dpm.isAdminActive(adminComponent)
        val deviceOwner = dpm.isDeviceOwnerApp(context.packageName)

        if (!adminActive && !deviceOwner) {
            val msg = "Cannot block camera because this device has not been provisioned for device management. Device Owner / Admin setup is required."
            Log.w(TAG, msg)
            return PolicyOperationResult(
                success = false,
                isCameraBlocked = isCameraBlocked(context),
                message = msg,
                error = "MANAGEMENT_AUTHORITY_MISSING"
            )
        }

        return try {
            dpm.setCameraDisabled(adminComponent, true)
            val actualBlocked = isCameraBlocked(context)
            Log.i(TAG, "Camera policy applied. Policy result verified: BLOCKED=$actualBlocked")
            if (actualBlocked) {
                PolicyOperationResult(
                    success = true,
                    isCameraBlocked = true,
                    message = "Camera access has been disabled by device policy."
                )
            } else {
                PolicyOperationResult(
                    success = false,
                    isCameraBlocked = false,
                    message = "Policy was applied, but camera disabled state did not verify as blocked.",
                    error = "VERIFICATION_FAILED"
                )
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException while blocking camera: ${e.message}", e)
            PolicyOperationResult(
                success = false,
                isCameraBlocked = isCameraBlocked(context),
                message = "SecurityException: The application lacks required device management privileges. Device Owner provisioning is required.",
                error = "SECURITY_EXCEPTION: ${e.message}"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected exception while blocking camera: ${e.message}", e)
            PolicyOperationResult(
                success = false,
                isCameraBlocked = isCameraBlocked(context),
                message = "Unexpected native error: ${e.localizedMessage}",
                error = "UNEXPECTED_ERROR: ${e.message}"
            )
        }
    }

    /**
     * Unblocks camera access device-wide.
     */
    fun unblockCamera(context: Context): PolicyOperationResult {
        Log.i(TAG, "Unblock camera requested")
        val dpm = getDpm(context)
        val adminComponent = getAdminComponent(context)

        val adminActive = dpm.isAdminActive(adminComponent)
        val deviceOwner = dpm.isDeviceOwnerApp(context.packageName)

        if (!adminActive && !deviceOwner) {
            val msg = "Cannot unblock camera: Device Admin / Owner is not configured."
            Log.w(TAG, msg)
            return PolicyOperationResult(
                success = false,
                isCameraBlocked = isCameraBlocked(context),
                message = msg,
                error = "MANAGEMENT_AUTHORITY_MISSING"
            )
        }

        return try {
            dpm.setCameraDisabled(adminComponent, false)
            val actualBlocked = isCameraBlocked(context)
            Log.i(TAG, "Camera policy removed. Policy result verified: AVAILABLE=${!actualBlocked}")
            if (!actualBlocked) {
                PolicyOperationResult(
                    success = true,
                    isCameraBlocked = false,
                    message = "Camera access has been restored by device policy."
                )
            } else {
                PolicyOperationResult(
                    success = false,
                    isCameraBlocked = true,
                    message = "Unblock policy sent, but camera remains blocked by another policy admin.",
                    error = "VERIFICATION_STILL_BLOCKED"
                )
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException while unblocking camera: ${e.message}", e)
            PolicyOperationResult(
                success = false,
                isCameraBlocked = isCameraBlocked(context),
                message = "SecurityException: Insufficient management privileges.",
                error = "SECURITY_EXCEPTION: ${e.message}"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected exception while unblocking camera: ${e.message}", e)
            PolicyOperationResult(
                success = false,
                isCameraBlocked = isCameraBlocked(context),
                message = "Unexpected native error: ${e.localizedMessage}",
                error = "UNEXPECTED_ERROR: ${e.message}"
            )
        }
    }

    /**
     * Gathers device hardware and management diagnostics.
     */
    fun getDeviceInfo(context: Context): DevicePolicyInfo {
        return DevicePolicyInfo(
            isDeviceOwner = isDeviceOwner(context),
            isProfileOwner = isProfileOwner(context),
            isAdminActive = isAdminActive(context),
            isCameraBlocked = isCameraBlocked(context),
            deviceManufacturer = Build.MANUFACTURER ?: "Unknown",
            deviceModel = Build.MODEL ?: "Unknown",
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            packageName = context.packageName,
            adminComponent = getAdminComponent(context).flattenToShortString()
        )
    }

    /**
     * Converts device info to a map suitable for Flutter MethodChannel responses.
     */
    fun getDeviceInfoMap(context: Context): Map<String, Any?> {
        val info = getDeviceInfo(context)
        return mapOf(
            "isDeviceOwner" to info.isDeviceOwner,
            "isProfileOwner" to info.isProfileOwner,
            "isAdminActive" to info.isAdminActive,
            "isCameraBlocked" to info.isCameraBlocked,
            "deviceManufacturer" to info.deviceManufacturer,
            "deviceModel" to info.deviceModel,
            "androidVersion" to info.androidVersion,
            "sdkInt" to info.sdkInt,
            "packageName" to info.packageName,
            "adminComponent" to info.adminComponent
        )
    }
}

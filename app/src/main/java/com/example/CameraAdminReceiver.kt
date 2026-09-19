package com.example

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * DeviceAdminReceiver for the Device Control Proof of Concept (DPC).
 *
 * This receiver receives system broadcast intents when Device Admin or
 * Device Owner status changes, enabling the app to enforce and audit
 * device-wide camera restriction policies.
 */
class CameraAdminReceiver : DeviceAdminReceiver() {

    companion object {
        const val TAG = "CameraControlPOC"

        /**
         * Returns the ComponentName for this DeviceAdminReceiver.
         */
        fun getComponentName(context: Context): ComponentName {
            return ComponentName(context.applicationContext, CameraAdminReceiver::class.java)
        }
    }

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Log.i(TAG, "Device Admin enabled for: ${getComponentName(context).flattenToString()}")
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        Log.w(TAG, "Device Admin disable requested")
        return "Disabling device admin will revoke device-wide camera policy enforcement."
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Log.w(TAG, "Device Admin disabled for: ${getComponentName(context).flattenToString()}")
    }

    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
        super.onProfileProvisioningComplete(context, intent)
        Log.i(TAG, "Profile / Device provisioning complete for: ${getComponentName(context).flattenToString()}")
    }

    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "CameraAdminReceiver received intent action: ${intent.action}")
        super.onReceive(context, intent)
    }
}

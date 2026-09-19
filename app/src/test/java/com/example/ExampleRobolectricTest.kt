package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Device Control POC", appName)
  }

  @Test
  fun `verify admin component name`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val adminComponent = CameraPolicyManager.getAdminComponent(context)
    assertEquals("com.example.CameraAdminReceiver", adminComponent.className)
  }

  @Test
  fun `device info contains expected keys`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val info = CameraPolicyManager.getDeviceInfo(context)
    assertEquals(context.packageName, info.packageName)
  }
}

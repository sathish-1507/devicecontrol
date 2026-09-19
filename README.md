# Android Device-Wide Camera Control POC (Flutter + Android Enterprise DPC)

A Proof of Concept (POC) demonstrating how an organization-managed Android device can completely block and restore camera access at the Android OS hardware/policy layer using **Device Policy Controller (DPC)** APIs and **DevicePolicyManager.setCameraDisabled**.

---

## 1. Architecture Overview

```
┌────────────────────────────────────────────────────────┐
│                   Flutter Application                  │
│  ┌──────────────────────────────────────────────────┐  │
│  │  CameraControlScreen / PolicyStatusCard / Cards  │  │
│  └────────────────────────┬─────────────────────────┘  │
│                           │                            │
│  ┌────────────────────────▼─────────────────────────┐  │
│  │              CameraPolicyService.dart            │  │
│  └────────────────────────┬─────────────────────────┘  │
└───────────────────────────┼────────────────────────────┘
                            │ MethodChannel:
                            │ com.seeknow.device_control/policy
┌───────────────────────────┼────────────────────────────┐
│  ┌────────────────────────▼─────────────────────────┐  │
│  │   MainActivity.kt / FlutterMethodChannelHandler  │  │
│  └────────────────────────┬─────────────────────────┘  │
│                           │                            │
│  ┌────────────────────────▼─────────────────────────┐  │
│  │             CameraPolicyManager.kt               │  │
│  └────────────────────────┬─────────────────────────┘  │
│                           │                            │
│  ┌────────────────────────▼─────────────────────────┐  │
│  │    Android Enterprise DevicePolicyManager        │  │
│  │      dpm.setCameraDisabled(adminComponent, true) │  │
│  └────────────────────────┬─────────────────────────┘  │
│                           │                            │
│  ┌────────────────────────▼─────────────────────────┐  │
│  │   Camera HAL / Android Kernel Security Layer     │  │
│  └──────────────────────────────────────────────────┘  │
│                   Android OS Layer                     │
└────────────────────────────────────────────────────────┘
```

---

## 2. Project Specifications

| Item | Value |
|------|-------|
| **Application ID** | `com.aistudio.cameracontrol.dpczx` |
| **Admin Receiver** | `com.example.CameraAdminReceiver` |
| **Full Component** | `com.aistudio.cameracontrol.dpczx/com.example.CameraAdminReceiver` |
| **MethodChannel** | `com.seeknow.device_control/policy` |
| **Minimum SDK** | Android 24 (Android 7.0+) |
| **Target SDK** | Android 36 |

---

## 3. MethodChannel API Specification

The dedicated MethodChannel is `com.seeknow.device_control/policy`.

| Method | Return Type | Description |
|--------|-------------|-------------|
| `isDeviceOwner` | `bool` | Returns `true` if package is active Device Owner. |
| `isAdminActive` | `bool` | Returns `true` if `CameraAdminReceiver` is an active admin. |
| `isCameraBlocked` | `bool` | Directly queries `DevicePolicyManager.getCameraDisabled()`. |
| `blockCamera` | `Map<String, dynamic>` | Invokes `setCameraDisabled(admin, true)`, verifies result, returns `{success, isCameraBlocked, message}`. |
| `unblockCamera` | `Map<String, dynamic>` | Invokes `setCameraDisabled(admin, false)`, verifies result, returns `{success, isCameraBlocked, message}`. |
| `getDeviceInfo` | `Map<String, dynamic>` | Returns hardware diagnostics (model, manufacturer, OS, SDK). |

---

## 4. Development & Test Device Provisioning

> ⚠️ **Important Security Rule**: A standard Android application cannot disable camera hardware device-wide simply by requesting runtime permissions. Android requires **Device Owner (Fully Managed)** privileges or active **Device Administrator** status.

### Provisioning via ADB (Recommended for Testing)

1. **Prepare a Dedicated Test Device**:
   - Enable **Developer Options** and **USB Debugging**.
   - Navigate to **Settings > Accounts** (or **Users & Accounts**) and **remove all Google, WhatsApp, Exchange, and email accounts**.
   - Ensure no additional users or work profiles exist.

2. **Install the Debug APK**:
   ```bash
   adb install -r app-debug.apk
   ```

3. **Set the App as Device Owner**:
   Run the command with the exact package name and receiver class:
   ```bash
   adb shell dpm set-device-owner com.aistudio.cameracontrol.dpczx/com.example.CameraAdminReceiver
   ```

4. **Verify Provisioning**:
   If successful, terminal displays:
   ```
   Success: Device owner set to package ComponentInfo{com.aistudio.cameracontrol.dpczx/com.example.CameraAdminReceiver}
   ```
   Opening the POC application will show:
   - **Device Owner**: `🟢 ACTIVE`
   - **Device Admin**: `🟢 ACTIVE`

---

## 5. Troubleshooting Common Provisioning Errors

### Error: `IllegalStateException: Not allowed to set the device owner because there are already some accounts on the device`
* **Root Cause**: Android prevents setting a Device Owner if any account (e.g., Google Play account) is already registered on the device to prevent hijacking user data.
* **Fix**: Go to **Settings > Accounts**, select each account, and tap **Remove Account**. Alternatively, factory reset the test device and run the command prior to adding any accounts.

### Error: `Device owner is already set`
* **Root Cause**: Another package or an older installation is currently Device Owner.
* **Fix**: Remove the previous owner:
  ```bash
  adb shell dpm remove-active-admin <old_package>/<receiver>
  ```
  Or factory reset the device.

### Removing Device Owner after Testing
```bash
adb shell dpm remove-active-admin com.aistudio.cameracontrol.dpczx/com.example.CameraAdminReceiver
```

---

## 6. Physical Device Test Scenarios

### Test Scenario 1 — Normal Installation (Unmanaged)
* **Action**: Install APK on a personal device without running the ADB provisioning command.
* **Expected Result**:
  - Device Owner shows `🟠 NOT ACTIVE`.
  - Camera Policy shows `🟢 ALLOWED`.
  - Pressing **BLOCK CAMERA** displays a clear setup-required dialog explaining that enterprise provisioning is necessary.
  - The application **does NOT crash**.

### Test Scenario 2 — Managed Device Camera Blocking
* **Action**: With Device Owner active, tap **BLOCK CAMERA**.
* **Expected Result**:
  - Native layer calls `setCameraDisabled(admin, true)`.
  - UI updates to `🔴 CAMERA BLOCKED`.
  - Toast: "Camera access has been disabled by device policy."
  - **Manual Verification**:
    1. Open the default **Camera** app: App displays "Camera disabled by security policy" or exits immediately.
    2. Open **WhatsApp** / **Instagram**: Tapping camera button or story creator fails with a policy error.
    3. Open **Chrome**: Website camera requests (WebRTC) fail to detect any available video streams.
    4. Open a **QR Scanner** or video call app: Hardware camera fails to initialize.
    5. Front camera and rear camera are both unavailable.

### Test Scenario 3 — Camera Restoration
* **Action**: Tap **UNBLOCK CAMERA**.
* **Expected Result**:
  - Native layer calls `setCameraDisabled(admin, false)`.
  - UI updates to `🟢 CAMERA AVAILABLE`.
  - Default camera app, third-party apps, and browser camera access are immediately restored.

### Test Scenario 4 — App Restart Persistence
* **Action**: Block camera, force close the POC application, and reopen it.
* **Expected Result**:
  - The application queries Android's actual `DevicePolicyManager.getCameraDisabled()` upon startup.
  - The state displays `🔴 BLOCKED` based on the OS policy (not an in-memory boolean).

### Test Scenario 5 — Device Reboot Persistence
* **Action**: Block camera, restart the Android test device.
* **Expected Result**:
  - After reboot, camera remains disabled across all applications.
  - Reopening the POC reads and reflects the restriction.

---

## 7. Company-Owned Device vs. BYOD

* **Company-Owned (Fully Managed / Device Owner)**:
  - Complete control over device-wide policies.
  - `setCameraDisabled` affects the entire device globally.
  - Provisioned at out-of-box setup (QR Code, NFC, Zero-Touch, or ADB).
* **BYOD (Work Profile / Profile Owner)**:
  - If provisioned as Profile Owner, `setCameraDisabled` only restricts camera within the Work Profile, while the user's personal apps may retain camera access depending on Android version and cross-profile policies.

---

## 8. HRMS Camera Scenario & Technical Analysis

> 📌 **Critical Architectural Reality**:
> When `DevicePolicyManager.setCameraDisabled(adminComponent, true)` is executed on Android:
> - The Android Camera HAL (Hardware Abstraction Layer) blocks camera hardware globally.
> - **The DPC/HRMS application's own camera will also be blocked.**
> - Standard Android Enterprise APIs do **NOT** provide a native method to block all third-party cameras while allowlisting a single app's camera.

### Enterprise Alternatives for App-Specific Allowlisting:
1. **Samsung Knox SDK**: Knox Enterprise SDK allows granular per-package camera policies (`EnterpriseDeviceManager.setCameraState(false)` with exceptions).
2. **Work Profile Segregation**: Place personal apps in personal profile and enterprise attendance in Work Profile, applying camera policies selectively.
3. **Kiosk / Lock Task Mode**: Use Android Lock Task Mode to prevent employees from switching away from the HRMS app during shift hours.

---

## 9. Verification & Code Quality

- **Flutter Analyze**: PASS
- **Android Build**: PASS
- **Code Separation**: Native DPC logic (`CameraPolicyManager.kt`), Broadcast Receiver (`CameraAdminReceiver.kt`), MethodChannel handler, and reactive UI architecture.

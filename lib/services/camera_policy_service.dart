import 'package:flutter/services.dart';
import '../models/device_policy_status.dart';

class CameraPolicyResult {
  final bool success;
  final bool isCameraBlocked;
  final String message;
  final String? error;

  CameraPolicyResult({
    required this.success,
    required this.isCameraBlocked,
    required this.message,
    this.error,
  });
}

/// Service that communicates across the Flutter <-> Android Native MethodChannel
/// to query and mutate Android Enterprise device-level camera restrictions.
class CameraPolicyService {
  static const MethodChannel _channel = MethodChannel('com.seeknow.device_control/policy');

  /// Queries if this app is configured as the active Device Owner.
  Future<bool> isDeviceOwner() async {
    try {
      final bool? result = await _channel.invokeMethod<bool>('isDeviceOwner');
      return result ?? false;
    } on PlatformException catch (e) {
      throw Exception('Failed to check Device Owner status: ${e.message} (${e.code})');
    }
  }

  /// Queries if the DeviceAdminReceiver component is currently active.
  Future<bool> isAdminActive() async {
    try {
      final bool? result = await _channel.invokeMethod<bool>('isAdminActive');
      return result ?? false;
    } on PlatformException catch (e) {
      throw Exception('Failed to check Admin status: ${e.message} (${e.code})');
    }
  }

  /// Queries Android DevicePolicyManager for the actual camera restriction status.
  Future<bool> isCameraBlocked() async {
    try {
      final bool? result = await _channel.invokeMethod<bool>('isCameraBlocked');
      return result ?? false;
    } on PlatformException catch (e) {
      throw Exception('Failed to query camera status: ${e.message} (${e.code})');
    }
  }

  /// Requests the native DPC to enforce device-wide camera blocking.
  Future<CameraPolicyResult> blockCamera() async {
    try {
      final Map<dynamic, dynamic>? result = await _channel.invokeMethod<Map<dynamic, dynamic>>('blockCamera');
      if (result != null) {
        return CameraPolicyResult(
          success: result['success'] as bool? ?? false,
          isCameraBlocked: result['isCameraBlocked'] as bool? ?? false,
          message: result['message'] as String? ?? 'Block camera operation completed.',
          error: result['error'] as String?,
        );
      }
      return CameraPolicyResult(
        success: false,
        isCameraBlocked: false,
        message: 'No response from native policy manager.',
        error: 'NULL_RESPONSE',
      );
    } on PlatformException catch (e) {
      return CameraPolicyResult(
        success: false,
        isCameraBlocked: false,
        message: 'PlatformException while blocking camera: ${e.message}',
        error: '${e.code}: ${e.details}',
      );
    } catch (e) {
      return CameraPolicyResult(
        success: false,
        isCameraBlocked: false,
        message: 'Unexpected error: $e',
        error: e.toString(),
      );
    }
  }

  /// Requests the native DPC to remove device-wide camera blocking.
  Future<CameraPolicyResult> unblockCamera() async {
    try {
      final Map<dynamic, dynamic>? result = await _channel.invokeMethod<Map<dynamic, dynamic>>('unblockCamera');
      if (result != null) {
        return CameraPolicyResult(
          success: result['success'] as bool? ?? false,
          isCameraBlocked: result['isCameraBlocked'] as bool? ?? false,
          message: result['message'] as String? ?? 'Unblock camera operation completed.',
          error: result['error'] as String?,
        );
      }
      return CameraPolicyResult(
        success: false,
        isCameraBlocked: true,
        message: 'No response from native policy manager.',
        error: 'NULL_RESPONSE',
      );
    } on PlatformException catch (e) {
      return CameraPolicyResult(
        success: false,
        isCameraBlocked: true,
        message: 'PlatformException while unblocking camera: ${e.message}',
        error: '${e.code}: ${e.details}',
      );
    } catch (e) {
      return CameraPolicyResult(
        success: false,
        isCameraBlocked: true,
        message: 'Unexpected error: $e',
        error: e.toString(),
      );
    }
  }

  /// Retrieves comprehensive device & policy status diagnostics.
  Future<DevicePolicyStatus> getDevicePolicyStatus() async {
    try {
      final Map<dynamic, dynamic>? info = await _channel.invokeMethod<Map<dynamic, dynamic>>('getDeviceInfo');
      if (info != null) {
        return DevicePolicyStatus(
          isDeviceOwner: info['isDeviceOwner'] as bool? ?? false,
          isAdminActive: info['isAdminActive'] as bool? ?? false,
          isCameraBlocked: info['isCameraBlocked'] as bool? ?? false,
          deviceManufacturer: info['deviceManufacturer'] as String? ?? 'Android Device',
          deviceModel: info['deviceModel'] as String? ?? 'Model',
          androidVersion: '${info['androidVersion']} (API ${info['sdkInt']})',
          lastUpdated: DateTime.now(),
          error: null,
        );
      }
      throw Exception('Null diagnostic info returned from native');
    } on PlatformException catch (e) {
      return DevicePolicyStatus(
        isDeviceOwner: false,
        isAdminActive: false,
        isCameraBlocked: false,
        deviceManufacturer: 'Unknown',
        deviceModel: 'Unknown',
        androidVersion: 'Unknown',
        lastUpdated: DateTime.now(),
        error: 'PlatformException: ${e.message} (${e.code})',
      );
    } catch (e) {
      return DevicePolicyStatus(
        isDeviceOwner: false,
        isAdminActive: false,
        isCameraBlocked: false,
        deviceManufacturer: 'Unknown',
        deviceModel: 'Unknown',
        androidVersion: 'Unknown',
        lastUpdated: DateTime.now(),
        error: 'Error: $e',
      );
    }
  }
}

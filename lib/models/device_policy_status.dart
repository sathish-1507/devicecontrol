/// Represents the current Android Enterprise policy and device state.
class DevicePolicyStatus {
  final bool isDeviceOwner;
  final bool isAdminActive;
  final bool isCameraBlocked;
  final String deviceManufacturer;
  final String deviceModel;
  final String androidVersion;
  final DateTime lastUpdated;
  final String? error;

  const DevicePolicyStatus({
    required this.isDeviceOwner,
    required this.isAdminActive,
    required this.isCameraBlocked,
    required this.deviceManufacturer,
    required this.deviceModel,
    required this.androidVersion,
    required this.lastUpdated,
    this.error,
  });

  factory DevicePolicyStatus.initial() {
    return DevicePolicyStatus(
      isDeviceOwner: false,
      isAdminActive: false,
      isCameraBlocked: false,
      deviceManufacturer: 'Detecting...',
      deviceModel: 'Detecting...',
      androidVersion: 'Detecting...',
      lastUpdated: DateTime.now(),
      error: null,
    );
  }

  factory DevicePolicyStatus.fromMap(Map<String, dynamic> map) {
    return DevicePolicyStatus(
      isDeviceOwner: map['isDeviceOwner'] as bool? ?? false,
      isAdminActive: map['isAdminActive'] as bool? ?? false,
      isCameraBlocked: map['isCameraBlocked'] as bool? ?? false,
      deviceManufacturer: map['deviceManufacturer'] as String? ?? 'Unknown',
      deviceModel: map['deviceModel'] as String? ?? 'Unknown',
      androidVersion: map['androidVersion'] as String? ?? 'Unknown',
      lastUpdated: DateTime.now(),
      error: map['error'] as String?,
    );
  }

  DevicePolicyStatus copyWith({
    bool? isDeviceOwner,
    bool? isAdminActive,
    bool? isCameraBlocked,
    String? deviceManufacturer,
    String? deviceModel,
    String? androidVersion,
    DateTime? lastUpdated,
    String? error,
  }) {
    return DevicePolicyStatus(
      isDeviceOwner: isDeviceOwner ?? this.isDeviceOwner,
      isAdminActive: isAdminActive ?? this.isAdminActive,
      isCameraBlocked: isCameraBlocked ?? this.isCameraBlocked,
      deviceManufacturer: deviceManufacturer ?? this.deviceManufacturer,
      deviceModel: deviceModel ?? this.deviceModel,
      androidVersion: androidVersion ?? this.androidVersion,
      lastUpdated: lastUpdated ?? this.lastUpdated,
      error: error,
    );
  }

  String get deviceDisplayName => '$deviceManufacturer $deviceModel (Android $androidVersion)';
}

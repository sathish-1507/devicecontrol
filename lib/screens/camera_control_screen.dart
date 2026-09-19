import 'package:flutter/material.dart';
import '../models/device_policy_status.dart';
import '../services/camera_policy_service.dart';
import '../widgets/policy_status_card.dart';
import '../widgets/camera_control_card.dart';
import '../widgets/activity_log.dart';
import 'device_setup_screen.dart';

class CameraControlScreen extends StatefulWidget {
  const CameraControlScreen({super.key});

  @override
  State<CameraControlScreen> createState() => _CameraControlScreenState();
}

class _CameraControlScreenState extends State<CameraControlScreen> {
  final CameraPolicyService _policyService = CameraPolicyService();

  DevicePolicyStatus _status = DevicePolicyStatus.initial();
  bool _isProcessing = false;
  String? _activeOperation;
  final List<ActivityLogItem> _logs = [];

  // Manual verification checklist state
  final Map<String, bool> _verificationChecklist = {
    'Default Camera App': false,
    'WhatsApp': false,
    'Instagram': false,
    'Chrome / Web Camera': false,
    'QR Scanner App': false,
    'Video Call App (e.g. Meet)': false,
    'Other Camera Apps': false,
  };

  @override
  void initState() {
    super.initState();
    _addLog('Application started');
    _initializeStatus();
  }

  void _addLog(String message, {bool isError = false, bool isSuccess = false}) {
    setState(() {
      _logs.add(ActivityLogItem(
        timestamp: DateTime.now(),
        message: message,
        isError: isError,
        isSuccess: isSuccess,
      ));
    });
  }

  Future<void> _initializeStatus() async {
    setState(() {
      _isProcessing = true;
      _activeOperation = 'init';
    });

    try {
      final status = await _policyService.getDevicePolicyStatus();
      setState(() {
        _status = status;
      });

      if (status.isDeviceOwner) {
        _addLog('Device Owner detected: ACTIVE', isSuccess: true);
      } else {
        _addLog('Device Owner detected: NOT CONFIGURED', isError: true);
      }

      _addLog('Device Admin status: ${status.isAdminActive ? "ACTIVE" : "NOT ACTIVE"}');
      _addLog('Camera policy verified: ${status.isCameraBlocked ? "BLOCKED" : "AVAILABLE"}');
    } catch (e) {
      _addLog('Initialization query failed: $e', isError: true);
    } finally {
      if (mounted) {
        setState(() {
          _isProcessing = false;
          _activeOperation = null;
        });
      }
    }
  }

  Future<void> _handleRefresh() async {
    if (_isProcessing) return;
    setState(() {
      _isProcessing = true;
      _activeOperation = 'refresh';
    });

    _addLog('Status refresh requested');
    try {
      final status = await _policyService.getDevicePolicyStatus();
      setState(() {
        _status = status;
      });
      _addLog('Camera policy verified: ${status.isCameraBlocked ? "BLOCKED" : "AVAILABLE"}',
          isSuccess: !status.isCameraBlocked);
    } catch (e) {
      _addLog('Status refresh error: $e', isError: true);
    } finally {
      if (mounted) {
        setState(() {
          _isProcessing = false;
          _activeOperation = null;
        });
      }
    }
  }

  Future<void> _handleBlockCamera() async {
    if (_isProcessing) return;

    if (!_status.isDeviceOwner && !_status.isAdminActive) {
      _showSetupRequiredDialog();
      _addLog('Block camera rejected: Device Owner / Admin setup required', isError: true);
      return;
    }

    setState(() {
      _isProcessing = true;
      _activeOperation = 'block';
    });

    _addLog('Block camera requested');
    try {
      final result = await _policyService.blockCamera();
      if (result.success) {
        _addLog('Camera policy applied', isSuccess: true);
      } else {
        _addLog('Policy application failed: ${result.message}', isError: true);
      }

      // Always read back actual Android policy state
      final updatedStatus = await _policyService.getDevicePolicyStatus();
      setState(() {
        _status = updatedStatus;
      });

      _addLog('Camera policy verified: ${_status.isCameraBlocked ? "BLOCKED" : "AVAILABLE"}',
          isError: !_status.isCameraBlocked);

      if (mounted && result.success) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('🔴 CAMERA BLOCKED — Camera access disabled by device policy.'),
            backgroundColor: Color(0xFFC62828),
          ),
        );
      }
    } catch (e) {
      _addLog('Block camera unexpected error: $e', isError: true);
    } finally {
      if (mounted) {
        setState(() {
          _isProcessing = false;
          _activeOperation = null;
        });
      }
    }
  }

  Future<void> _handleUnblockCamera() async {
    if (_isProcessing) return;

    if (!_status.isDeviceOwner && !_status.isAdminActive) {
      _showSetupRequiredDialog();
      _addLog('Unblock camera rejected: Device Owner / Admin setup required', isError: true);
      return;
    }

    setState(() {
      _isProcessing = true;
      _activeOperation = 'unblock';
    });

    _addLog('Unblock camera requested');
    try {
      final result = await _policyService.unblockCamera();
      if (result.success) {
        _addLog('Camera policy removed', isSuccess: true);
      } else {
        _addLog('Policy removal failed: ${result.message}', isError: true);
      }

      // Always query actual Android OS state
      final updatedStatus = await _policyService.getDevicePolicyStatus();
      setState(() {
        _status = updatedStatus;
      });

      _addLog('Camera policy verified: ${_status.isCameraBlocked ? "BLOCKED" : "AVAILABLE"}',
          isSuccess: !_status.isCameraBlocked);

      if (mounted && result.success) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('🟢 CAMERA AVAILABLE — Camera access restored by device policy.'),
            backgroundColor: Color(0xFF2E7D32),
          ),
        );
      }
    } catch (e) {
      _addLog('Unblock camera unexpected error: $e', isError: true);
    } finally {
      if (mounted) {
        setState(() {
          _isProcessing = false;
          _activeOperation = null;
        });
      }
    }
  }

  void _handleTestCamera() {
    if (_status.isCameraBlocked) {
      showDialog(
        context: context,
        builder: (ctx) => AlertDialog(
          icon: const Icon(Icons.block, color: Color(0xFFC62828), size: 48),
          title: const Text('Camera Disabled'),
          content: const Text(
            'Camera is disabled by organization policy.\n\n'
            'Any attempt to open front or rear camera hardware will be rejected '
            'at the Android kernel/HAL level by DevicePolicyManager.',
            textAlign: TextAlign.center,
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.of(ctx).pop(),
              child: const Text('OK'),
            ),
          ],
        ),
      );
    } else {
      showDialog(
        context: context,
        builder: (ctx) => AlertDialog(
          icon: const Icon(Icons.check_circle_outline, color: Color(0xFF2E7D32), size: 48),
          title: const Text('Camera Available'),
          content: const Text(
            'Device policy permits camera access.\n\n'
            'Default camera applications and third-party apps can capture video '
            'and photos normally.',
            textAlign: TextAlign.center,
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.of(ctx).pop(),
              child: const Text('Close'),
            ),
          ],
        ),
      );
    }
  }

  void _showSetupRequiredDialog() {
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        icon: const Icon(Icons.warning_amber_rounded, color: Color(0xFFE65100), size: 48),
        title: const Text('Device Owner Required'),
        content: const Text(
          'Device Owner setup is required to enforce device-wide camera restrictions.\n\n'
          'A normal Android app cannot disable device-wide cameras without enterprise provisioning.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(ctx).pop(),
            child: const Text('Dismiss'),
          ),
          FilledButton(
            onPressed: () {
              Navigator.of(ctx).pop();
              _navigateToSetup();
            },
            child: const Text('View Setup Instructions'),
          ),
        ],
      ),
    );
  }

  void _navigateToSetup() {
    Navigator.of(context).push(
      MaterialPageRoute(builder: (context) => const DeviceSetupScreen()),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFFF8FAFC),
      appBar: AppBar(
        title: const Text(
          'Device Control POC',
          style: TextStyle(fontWeight: FontWeight.w800, fontSize: 19),
        ),
        centerTitle: false,
        backgroundColor: Colors.white,
        elevation: 0,
        scrolledUnderElevation: 1,
        actions: [
          IconButton(
            tooltip: 'Setup Guide',
            icon: const Icon(Icons.settings_suggest_outlined),
            onPressed: _navigateToSetup,
          ),
        ],
      ),
      body: RefreshIndicator(
        onRefresh: _handleRefresh,
        child: SingleChildScrollView(
          physics: const AlwaysScrollableScrollPhysics(),
          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 18),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              // Top Section: Device Management Status
              PolicyStatusCard(
                status: _status,
                onSetupTap: _navigateToSetup,
              ),
              const SizedBox(height: 18),

              // Main Camera Control Card
              CameraControlCard(
                isCameraBlocked: _status.isCameraBlocked,
                isProcessing: _isProcessing,
                activeOperation: _activeOperation,
                onBlock: _handleBlockCamera,
                onUnblock: _handleUnblockCamera,
                onRefresh: _handleRefresh,
                onTestCamera: _handleTestCamera,
              ),
              const SizedBox(height: 18),

              // External App Testing Checklist
              _buildVerificationChecklistCard(),
              const SizedBox(height: 18),

              // Activity Log
              ActivityLogWidget(
                logs: _logs,
                onClear: () {
                  setState(() {
                    _logs.clear();
                    _addLog('Log cleared');
                  });
                },
              ),
              const SizedBox(height: 32),
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildVerificationChecklistCard() {
    return Card(
      elevation: 0,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(16),
        side: BorderSide(color: Colors.grey.shade300, width: 1),
      ),
      color: Colors.white,
      child: Padding(
        padding: const EdgeInsets.all(20.0),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Container(
                  padding: const EdgeInsets.all(8),
                  decoration: BoxDecoration(
                    color: const Color(0xFF0284C7).withOpacity(0.1),
                    borderRadius: BorderRadius.circular(8),
                  ),
                  child: const Icon(Icons.checklist_rounded, color: Color(0xFF0284C7), size: 20),
                ),
                const SizedBox(width: 12),
                const Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        'External App Testing Checklist',
                        style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700, color: Color(0xFF1E293B)),
                      ),
                      Text(
                        'After blocking camera, manually verify third-party apps',
                        style: TextStyle(fontSize: 12, color: Color(0xFF64748B)),
                      ),
                    ],
                  ),
                ),
              ],
            ),
            const SizedBox(height: 16),
            const Divider(height: 1, color: Color(0xFFF1F5F9)),
            const SizedBox(height: 8),

            ..._verificationChecklist.keys.map((appName) {
              final isChecked = _verificationChecklist[appName] ?? false;
              return CheckboxListTile(
                value: isChecked,
                contentPadding: const EdgeInsets.symmetric(horizontal: 4, vertical: 0),
                dense: true,
                title: Text(
                  appName,
                  style: TextStyle(
                    fontSize: 14,
                    fontWeight: FontWeight.w500,
                    color: isChecked ? const Color(0xFF1E293B) : const Color(0xFF475569),
                    decoration: isChecked ? TextDecoration.lineThrough : null,
                  ),
                ),
                secondary: Container(
                  padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 2),
                  decoration: BoxDecoration(
                    color: const Color(0xFFF1F5F9),
                    borderRadius: BorderRadius.circular(6),
                  ),
                  child: const Text(
                    'TEST',
                    style: TextStyle(fontSize: 10, fontWeight: FontWeight.bold, color: Color(0xFF475569)),
                  ),
                ),
                onChanged: (val) {
                  setState(() {
                    _verificationChecklist[appName] = val ?? false;
                  });
                },
              );
            }),
          ],
        ),
      ),
    );
  }
}

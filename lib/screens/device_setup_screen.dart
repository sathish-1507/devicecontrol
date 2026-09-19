import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

class DeviceSetupScreen extends StatelessWidget {
  const DeviceSetupScreen({super.key});

  static const String packageName = 'com.aistudio.cameracontrol.dpczx';
  static const String receiverClass = 'com.example.CameraAdminReceiver';
  static const String adbCommand =
      'adb shell dpm set-device-owner $packageName/$receiverClass';

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFFF8FAFC),
      appBar: AppBar(
        title: const Text(
          'Device Setup',
          style: TextStyle(fontWeight: FontWeight.w700, fontSize: 18),
        ),
        backgroundColor: Colors.white,
        elevation: 0,
        scrolledUnderElevation: 1,
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 20),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            // Banner
            Container(
              padding: const EdgeInsets.all(16),
              decoration: BoxDecoration(
                color: const Color(0xFFE3F2FD),
                borderRadius: BorderRadius.circular(16),
                border: Border.all(color: const Color(0xFF90CAF9)),
              ),
              child: const Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Icon(Icons.info_outline, color: Color(0xFF0D47A1), size: 24),
                  SizedBox(width: 12),
                  Expanded(
                    child: Text(
                      'This POC demonstrates Android Enterprise Device Owner policy enforcement. '
                      'Installing the APK normally does not automatically grant Device Owner authority.',
                      style: TextStyle(
                        fontSize: 13,
                        color: Color(0xFF0D47A1),
                        height: 1.4,
                        fontWeight: FontWeight.w500,
                      ),
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 20),

            // Prerequisites Checklist (Section 17)
            _buildCard(
              title: 'POC Prerequisites & Workflow',
              icon: Icons.format_list_numbered_rounded,
              child: Column(
                children: const [
                  _StepItem(number: '1', text: 'Use a dedicated Android test device.'),
                  _StepItem(number: '2', text: 'Back up anything important before changing enterprise-management state.'),
                  _StepItem(number: '3', text: 'Configure the application for Device Owner / DPC testing using a supported Android provisioning method.'),
                  _StepItem(number: '4', text: 'Verify Device Owner status inside the application.'),
                  _StepItem(number: '5', text: 'Test camera block.'),
                  _StepItem(number: '6', text: 'Test other applications (Camera app, WhatsApp, Chrome, QR scanner).'),
                  _StepItem(number: '7', text: 'Restore camera.'),
                  _StepItem(number: '8', text: 'Remove/reset the test management configuration when finished.'),
                ],
              ),
            ),
            const SizedBox(height: 20),

            // ADB Command Section (Section 18)
            _buildCard(
              title: 'Development ADB Provisioning Command',
              icon: Icons.terminal_rounded,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    'To provision Device Owner on an unmanaged test device via USB debugging:',
                    style: TextStyle(fontSize: 13, color: Color(0xFF64748B)),
                  ),
                  const SizedBox(height: 12),
                  Container(
                    width: double.infinity,
                    padding: const EdgeInsets.all(14),
                    decoration: BoxDecoration(
                      color: const Color(0xFF0F172A),
                      borderRadius: BorderRadius.circular(10),
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        const Text(
                          adbCommand,
                          style: TextStyle(
                            fontFamily: 'monospace',
                            fontSize: 12,
                            color: Color(0xFF38BDF8),
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                        const SizedBox(height: 8),
                        Align(
                          alignment: Alignment.centerRight,
                          child: TextButton.icon(
                            onPressed: () {
                              Clipboard.setData(const ClipboardData(text: adbCommand));
                              ScaffoldMessenger.of(context).showSnackBar(
                                const SnackBar(content: Text('ADB command copied to clipboard!')),
                              );
                            },
                            icon: const Icon(Icons.copy, size: 14, color: Colors.white70),
                            label: const Text('Copy Command', style: TextStyle(color: Colors.white70, fontSize: 12)),
                            style: TextButton.styleFrom(
                              visualDensity: VisualDensity.compact,
                              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
                            ),
                          ),
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(height: 14),
                  const Text(
                    'Important Provisioning Rules:',
                    style: TextStyle(fontSize: 13, fontWeight: FontWeight.w700, color: Color(0xFF1E293B)),
                  ),
                  const SizedBox(height: 6),
                  const Text(
                    '• Ensure NO accounts (Google, WhatsApp, Exchange) exist in Settings > Accounts on the test device.\n'
                    '• Ensure no other users or work profiles exist.\n'
                    '• If "already has accounts" error occurs, remove accounts or perform a test factory reset.',
                    style: TextStyle(fontSize: 12, color: Color(0xFF475569), height: 1.4),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 20),

            // Company-Owned vs BYOD Note (Section 20 & 21)
            _buildCard(
              title: 'Architecture & HRMS Scenario Note',
              icon: Icons.business_center_outlined,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: const [
                  Text(
                    'Fully Managed Company Device Model:',
                    style: TextStyle(fontSize: 13, fontWeight: FontWeight.w700, color: Color(0xFF1E293B)),
                  ),
                  SizedBox(height: 4),
                  Text(
                    'In production, the DPC is deployed during out-of-box enrollment (QR code, Zero Touch, or NFC). '
                    'DevicePolicyManager enforces camera disabling system-wide.',
                    style: TextStyle(fontSize: 12, color: Color(0xFF475569), height: 1.4),
                  ),
                  SizedBox(height: 12),
                  Text(
                    'Important HRMS Attendance Camera Note:',
                    style: TextStyle(fontSize: 13, fontWeight: FontWeight.w700, color: Color(0xFF1E293B)),
                  ),
                  SizedBox(height: 4),
                  Text(
                    'When DevicePolicyManager.setCameraDisabled is true, Android disables the camera HAL globally for ALL applications, '
                    'including the DPC/HRMS app itself. We do not make false claims that our app can use the camera while all others are blocked. '
                    'App-specific camera allowlisting is investigated separately (e.g. via Samsung Knox SDK or work-profile segregation).',
                    style: TextStyle(fontSize: 12, color: Color(0xFF475569), height: 1.4),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 20),

            // How to Reset / Remove Device Owner
            _buildCard(
              title: 'Removing Test Device Owner',
              icon: Icons.delete_sweep_outlined,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: const [
                  Text(
                    'To remove Device Owner configuration after testing:',
                    style: TextStyle(fontSize: 13, color: Color(0xFF64748B)),
                  ),
                  SizedBox(height: 8),
                  Text(
                    'Run in terminal:\n'
                    'adb shell dpm remove-active-admin $packageName/$receiverClass\n\n'
                    'Or factory reset the test device from System Settings.',
                    style: TextStyle(fontFamily: 'monospace', fontSize: 12, color: Color(0xFF0F172A), height: 1.4),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 28),
          ],
        ),
      ),
    );
  }

  Widget _buildCard({
    required String title,
    required IconData icon,
    required Widget child,
  }) {
    return Card(
      elevation: 0,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(16),
        side: BorderSide(color: Colors.grey.shade300, width: 1),
      ),
      color: Colors.white,
      child: Padding(
        padding: const EdgeInsets.all(20),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Icon(icon, size: 20, color: const Color(0xFF0D47A1)),
                const SizedBox(width: 10),
                Expanded(
                  child: Text(
                    title,
                    style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w700, color: Color(0xFF1E293B)),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 12),
            const Divider(height: 1, color: Color(0xFFF1F5F9)),
            const SizedBox(height: 14),
            child,
          ],
        ),
      ),
    );
  }
}

class _StepItem extends StatelessWidget {
  final String number;
  final String text;

  const _StepItem({required this.number, required this.text});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 10.0),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Container(
            width: 24,
            height: 24,
            decoration: BoxDecoration(
              color: const Color(0xFFE2E8F0),
              borderRadius: BorderRadius.circular(12),
            ),
            alignment: Alignment.center,
            child: Text(
              number,
              style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w700, color: Color(0xFF334155)),
            ),
          ),
          const SizedBox(width: 10),
          Expanded(
            child: Text(
              text,
              style: const TextStyle(fontSize: 13, color: Color(0xFF334155), height: 1.3),
            ),
          ),
        ],
      ),
    );
  }
}

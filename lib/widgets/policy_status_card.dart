import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import '../models/device_policy_status.dart';

class PolicyStatusCard extends StatelessWidget {
  final DevicePolicyStatus status;
  final VoidCallback? onSetupTap;

  const PolicyStatusCard({
    super.key,
    required this.status,
    this.onSetupTap,
  });

  @override
  Widget build(BuildContext context) {
    final timeFormat = DateFormat('yyyy-MM-dd HH:mm:ss');
    final formattedTime = timeFormat.format(status.lastUpdated);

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
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Row(
                  children: [
                    Container(
                      padding: const EdgeInsets.all(8),
                      decoration: BoxDecoration(
                        color: const Color(0xFF0D47A1).withOpacity(0.1),
                        borderRadius: BorderRadius.circular(8),
                      ),
                      child: const Icon(
                        Icons.shield_outlined,
                        color: Color(0xFF0D47A1),
                        size: 20,
                      ),
                    ),
                    const SizedBox(width: 12),
                    const Text(
                      'Device Management Status',
                      style: TextStyle(
                        fontSize: 17,
                        fontWeight: FontWeight.w700,
                        color: Color(0xFF1E293B),
                      ),
                    ),
                  ],
                ),
                if (!status.isDeviceOwner && onSetupTap != null)
                  TextButton.icon(
                    onPressed: onSetupTap,
                    icon: const Icon(Icons.info_outline, size: 16),
                    label: const Text('Setup', style: TextStyle(fontSize: 13)),
                    style: TextButton.styleFrom(
                      foregroundColor: const Color(0xFFE65100),
                      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
                      visualDensity: VisualDensity.compact,
                    ),
                  ),
              ],
            ),
            const SizedBox(height: 16),
            const Divider(height: 1, color: Color(0xFFF1F5F9)),
            const SizedBox(height: 16),

            _buildStatusRow(
              label: 'Device Owner',
              value: status.isDeviceOwner ? 'ACTIVE' : 'NOT ACTIVE',
              isActive: status.isDeviceOwner,
              activeColor: const Color(0xFF2E7D32),
              inactiveColor: const Color(0xFFE65100),
              icon: status.isDeviceOwner ? Icons.check_circle : Icons.warning_amber_rounded,
            ),
            const SizedBox(height: 12),

            _buildStatusRow(
              label: 'Device Admin',
              value: status.isAdminActive ? 'ACTIVE' : 'NOT ACTIVE',
              isActive: status.isAdminActive,
              activeColor: const Color(0xFF2E7D32),
              inactiveColor: const Color(0xFFE65100),
              icon: status.isAdminActive ? Icons.verified_user : Icons.remove_circle_outline,
            ),
            const SizedBox(height: 12),

            _buildStatusRow(
              label: 'Camera Policy',
              value: status.isCameraBlocked ? 'BLOCKED' : 'ALLOWED',
              isActive: !status.isCameraBlocked,
              activeColor: const Color(0xFF2E7D32),
              inactiveColor: const Color(0xFFC62828),
              icon: status.isCameraBlocked ? Icons.videocam_off : Icons.videocam,
            ),
            const SizedBox(height: 14),
            const Divider(height: 1, color: Color(0xFFF1F5F9)),
            const SizedBox(height: 14),

            _buildInfoRow(
              label: 'Device',
              value: status.deviceDisplayName,
              icon: Icons.smartphone,
            ),
            const SizedBox(height: 8),

            _buildInfoRow(
              label: 'Last Policy Update',
              value: formattedTime,
              icon: Icons.access_time,
            ),

            if (status.error != null) ...[
              const SizedBox(height: 12),
              Container(
                width: double.infinity,
                padding: const EdgeInsets.all(10),
                decoration: BoxDecoration(
                  color: const Color(0xFFFFEBEE),
                  borderRadius: BorderRadius.circular(8),
                  border: Border.all(color: const Color(0xFFFFCDD2)),
                ),
                child: Row(
                  children: [
                    const Icon(Icons.error_outline, color: Color(0xFFC62828), size: 18),
                    const SizedBox(width: 8),
                    Expanded(
                      child: Text(
                        status.error!,
                        style: const TextStyle(
                          fontSize: 12,
                          color: Color(0xFFC62828),
                          fontWeight: FontWeight.w500,
                        ),
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }

  Widget _buildStatusRow({
    required String label,
    required String value,
    required bool isActive,
    required Color activeColor,
    required Color inactiveColor,
    required IconData icon,
  }) {
    final color = isActive ? activeColor : inactiveColor;
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: [
        Text(
          label,
          style: const TextStyle(
            fontSize: 14,
            fontWeight: FontWeight.w500,
            color: Color(0xFF64748B),
          ),
        ),
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
          decoration: BoxDecoration(
            color: color.withOpacity(0.12),
            borderRadius: BorderRadius.circular(20),
            border: Border.all(color: color.withOpacity(0.3)),
          ),
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              Icon(icon, size: 14, color: color),
              const SizedBox(width: 6),
              Text(
                value,
                style: TextStyle(
                  fontSize: 12,
                  fontWeight: FontWeight.w700,
                  color: color,
                  letterSpacing: 0.5,
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }

  Widget _buildInfoRow({
    required String label,
    required String value,
    required IconData icon,
  }) {
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: [
        Row(
          children: [
            Icon(icon, size: 15, color: const Color(0xFF94A3B8)),
            const SizedBox(width: 6),
            Text(
              label,
              style: const TextStyle(
                fontSize: 13,
                color: Color(0xFF64748B),
              ),
            ),
          ],
        ),
        Flexible(
          child: Text(
            value,
            textAlign: TextAlign.right,
            style: const TextStyle(
              fontSize: 13,
              fontWeight: FontWeight.w600,
              color: Color(0xFF334155),
            ),
          ),
        ),
      ],
    );
  }
}

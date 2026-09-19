import 'package:flutter/material.dart';

class CameraControlCard extends StatelessWidget {
  final bool isCameraBlocked;
  final bool isProcessing;
  final String? activeOperation;
  final VoidCallback onBlock;
  final VoidCallback onUnblock;
  final VoidCallback onRefresh;
  final VoidCallback onTestCamera;

  const CameraControlCard({
    super.key,
    required this.isCameraBlocked,
    required this.isProcessing,
    required this.activeOperation,
    required this.onBlock,
    required this.onUnblock,
    required this.onRefresh,
    required this.onTestCamera,
  });

  @override
  Widget build(BuildContext context) {
    final statusColor = isCameraBlocked ? const Color(0xFFC62828) : const Color(0xFF2E7D32);
    final statusBg = isCameraBlocked ? const Color(0xFFFFEBEE) : const Color(0xFFE8F5E9);

    return Card(
      elevation: 0,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(20),
        side: BorderSide(
          color: isCameraBlocked ? const Color(0xFFFFCDD2) : const Color(0xFFC8E6C9),
          width: 1.5,
        ),
      ),
      color: Colors.white,
      child: Padding(
        padding: const EdgeInsets.all(22.0),
        child: Column(
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                const Text(
                  'Camera',
                  style: TextStyle(
                    fontSize: 20,
                    fontWeight: FontWeight.w800,
                    color: Color(0xFF1E293B),
                  ),
                ),
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 6),
                  decoration: BoxDecoration(
                    color: statusBg,
                    borderRadius: BorderRadius.circular(30),
                    border: Border.all(color: statusColor.withOpacity(0.4), width: 1.5),
                  ),
                  child: Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Container(
                        width: 10,
                        height: 10,
                        decoration: BoxDecoration(
                          shape: BoxShape.circle,
                          color: statusColor,
                        ),
                      ),
                      const SizedBox(width: 8),
                      Text(
                        isCameraBlocked ? '🔴 BLOCKED' : '🟢 AVAILABLE',
                        style: TextStyle(
                          fontSize: 13,
                          fontWeight: FontWeight.w800,
                          color: statusColor,
                          letterSpacing: 0.5,
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ),
            const SizedBox(height: 18),

            // Visual indicator banner
            Container(
              width: double.infinity,
              padding: const EdgeInsets.symmetric(vertical: 20, horizontal: 16),
              decoration: BoxDecoration(
                color: statusBg.withOpacity(0.5),
                borderRadius: BorderRadius.circular(16),
              ),
              child: Column(
                children: [
                  Icon(
                    isCameraBlocked ? Icons.no_photography_rounded : Icons.photo_camera_rounded,
                    size: 54,
                    color: statusColor,
                  ),
                  const SizedBox(height: 10),
                  Text(
                    isCameraBlocked
                        ? 'Camera access is completely disabled by device policy'
                        : 'Camera access is allowed by device policy',
                    textAlign: TextAlign.center,
                    style: TextStyle(
                      fontSize: 14,
                      fontWeight: FontWeight.w600,
                      color: statusColor,
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 20),

            // Action Buttons
            Row(
              children: [
                Expanded(
                  child: SizedBox(
                    height: 50,
                    child: ElevatedButton.icon(
                      onPressed: isProcessing ? null : onBlock,
                      icon: (isProcessing && activeOperation == 'block')
                          ? const SizedBox(
                              width: 18,
                              height: 18,
                              child: CircularProgressIndicator(strokeWidth: 2, color: Colors.white),
                            )
                          : const Icon(Icons.block, size: 20),
                      label: Text(
                        (isProcessing && activeOperation == 'block') ? 'BLOCKING...' : 'BLOCK CAMERA',
                        style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 13),
                      ),
                      style: ElevatedButton.styleFrom(
                        backgroundColor: const Color(0xFFC62828),
                        foregroundColor: Colors.white,
                        elevation: 0,
                        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                      ),
                    ),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: SizedBox(
                    height: 50,
                    child: ElevatedButton.icon(
                      onPressed: isProcessing ? null : onUnblock,
                      icon: (isProcessing && activeOperation == 'unblock')
                          ? const SizedBox(
                              width: 18,
                              height: 18,
                              child: CircularProgressIndicator(strokeWidth: 2, color: Colors.white),
                            )
                          : const Icon(Icons.lock_open, size: 20),
                      label: Text(
                        (isProcessing && activeOperation == 'unblock') ? 'UNBLOCKING...' : 'UNBLOCK CAMERA',
                        style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 13),
                      ),
                      style: ElevatedButton.styleFrom(
                        backgroundColor: const Color(0xFF1565C0),
                        foregroundColor: Colors.white,
                        elevation: 0,
                        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                      ),
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 12),

            Row(
              children: [
                Expanded(
                  child: SizedBox(
                    height: 44,
                    child: OutlinedButton.icon(
                      onPressed: isProcessing ? null : onRefresh,
                      icon: (isProcessing && activeOperation == 'refresh')
                          ? const SizedBox(
                              width: 16,
                              height: 16,
                              child: CircularProgressIndicator(strokeWidth: 2),
                            )
                          : const Icon(Icons.refresh, size: 18),
                      label: const Text(
                        'REFRESH STATUS',
                        style: TextStyle(fontWeight: FontWeight.w600, fontSize: 12),
                      ),
                      style: OutlinedButton.styleFrom(
                        foregroundColor: const Color(0xFF334155),
                        side: const BorderSide(color: Color(0xFFCBD5E1)),
                        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
                      ),
                    ),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: SizedBox(
                    height: 44,
                    child: FilledButton.tonalIcon(
                      onPressed: isProcessing ? null : onTestCamera,
                      icon: const Icon(Icons.camera_alt_outlined, size: 18),
                      label: const Text(
                        'TEST CAMERA',
                        style: TextStyle(fontWeight: FontWeight.w600, fontSize: 12),
                      ),
                      style: FilledButton.styleFrom(
                        backgroundColor: const Color(0xFFE2E8F0),
                        foregroundColor: const Color(0xFF1E293B),
                        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
                      ),
                    ),
                  ),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

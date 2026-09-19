import 'package:flutter/material.dart';
import 'screens/camera_control_screen.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const DeviceControlApp());
}

class DeviceControlApp extends StatelessWidget {
  const DeviceControlApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Device Control POC',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        useMaterial3: true,
        colorScheme: ColorScheme.fromSeed(
          seedColor: const Color(0xFF0D47A1),
          brightness: Brightness.light,
        ),
        scaffoldBackgroundColor: const Color(0xFFF8FAFC),
        appBarTheme: const AppBarTheme(
          backgroundColor: Colors.white,
          foregroundColor: Color(0xFF0F172A),
          elevation: 0,
        ),
      ),
      home: const CameraControlScreen(),
    );
  }
}

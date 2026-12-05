import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';

import 'home_page.dart';

void main() => runApp(const WhiteBarApp());

class WhiteBarApp extends StatelessWidget {
  const WhiteBarApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'شريط أبيض 🤍',
      debugShowCheckedModeBanner: false,
      locale: const Locale('ar'),
      supportedLocales: const [Locale('ar')],
      localizationsDelegates: GlobalMaterialLocalizations.delegates,
      theme: ThemeData(
        useMaterial3: true,
        brightness: Brightness.dark,
        colorSchemeSeed: const Color(0xFF8AB4F8),
        cardTheme: const CardThemeData(color: Color(0xCC07121C)),
      ),
      home: const HomePage(),
    );
  }
}

import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:white_bar/bar_settings.dart';
import 'package:white_bar/main.dart';
import 'package:white_bar/native_bridge.dart';

void main() {
  test('الإعدادات تُحفظ وتُستعاد', () {
    const s = BarSettings(width: 200, thickness: 8, colorMode: BarColorMode.black);
    final back = BarSettings.fromMap(s.toMap());
    expect(back.width, 200);
    expect(back.thickness, 8);
    expect(back.colorMode, BarColorMode.black);
  });

  test('القيم الخاطئة تُقيَّد أو تعود للافتراضي', () {
    final s = BarSettings.fromMap({'width': 9999, 'thickness': 'x', 'colorMode': '?'});
    expect(s.width, BarSettings.maxWidth);
    expect(s.thickness, 7);
    expect(s.colorMode, BarColorMode.auto);
  });

  testWidgets('الواجهة RTL ولا تشغّل الشريط بدون إذن', (tester) async {
    final calls = <String>[];
    tester.binding.defaultBinaryMessenger
        .setMockMethodCallHandler(NativeBridge.channel, (call) async {
      calls.add(call.method);
      return call.method == 'getState' ? <String, Object>{} : null;
    });
    await tester.pumpWidget(const WhiteBarApp());
    await tester.pumpAndSettle();

    final context = tester.element(find.byKey(const Key('power')));
    expect(Directionality.of(context), TextDirection.rtl);

    await tester.tap(find.byKey(const Key('power')));
    await tester.pump();
    expect(calls, isNot(contains('setEnabled')));
  });
}

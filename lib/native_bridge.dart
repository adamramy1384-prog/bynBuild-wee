import 'package:flutter/services.dart';

import 'bar_settings.dart';

class BarState {
  final BarSettings settings;
  final bool enabled;
  final bool overlayGranted;
  final bool accessibilityEnabled;
  final bool autoColorSupported;
  final bool notificationsGranted;

  const BarState({
    this.settings = const BarSettings(),
    this.enabled = false,
    this.overlayGranted = false,
    this.accessibilityEnabled = false,
    this.autoColorSupported = true,
    this.notificationsGranted = false,
  });

  bool get canEnable => overlayGranted || accessibilityEnabled;

  factory BarState.fromMap(Map<Object?, Object?> m) => BarState(
        settings: BarSettings.fromMap(m),
        enabled: m['enabled'] == true,
        overlayGranted: m['overlayGranted'] == true,
        accessibilityEnabled: m['accessibilityEnabled'] == true,
        autoColorSupported: m['autoColorSupported'] == true,
        notificationsGranted: m['notificationsGranted'] == true,
      );
}

class NativeBridge {
  static const channel = MethodChannel('com.sharitabyad.whitebar/bar');

  Future<BarState> getState() async {
    final map = await channel.invokeMapMethod<Object?, Object?>('getState');
    return BarState.fromMap(map ?? const {});
  }

  Future<void> save(BarSettings s) =>
      channel.invokeMethod('saveSettings', s.toMap());

  Future<void> setEnabled(bool value) =>
      channel.invokeMethod('setEnabled', value);

  Future<void> openOverlaySettings() =>
      channel.invokeMethod('openOverlaySettings');

  Future<void> openAccessibilitySettings() =>
      channel.invokeMethod('openAccessibilitySettings');

  Future<void> openAppSettings() => channel.invokeMethod('openAppSettings');

  Future<void> requestNotifications() =>
      channel.invokeMethod('requestNotifications');
}

enum BarColorMode { auto, white, black }

/// إعدادات الشريط. القياسات كلها بوحدة dp.
class BarSettings {
  static const double minWidth = 60, maxWidth = 300;
  static const double minThickness = 2, maxThickness = 16;
  static const double minBottom = 0, maxBottom = 80;
  static const double minOffsetX = -150, maxOffsetX = 150;

  final double width;
  final double thickness;
  final double bottom;
  final double offsetX;
  final BarColorMode colorMode;

  const BarSettings({
    this.width = 138,
    this.thickness = 7,
    this.bottom = 12,
    this.offsetX = 0,
    this.colorMode = BarColorMode.auto,
  });

  BarSettings copyWith({
    double? width,
    double? thickness,
    double? bottom,
    double? offsetX,
    BarColorMode? colorMode,
  }) =>
      BarSettings(
        width: width ?? this.width,
        thickness: thickness ?? this.thickness,
        bottom: bottom ?? this.bottom,
        offsetX: offsetX ?? this.offsetX,
        colorMode: colorMode ?? this.colorMode,
      );

  Map<String, Object> toMap() => {
        'width': width,
        'thickness': thickness,
        'bottom': bottom,
        'offsetX': offsetX,
        'colorMode': colorMode.name,
      };

  factory BarSettings.fromMap(Map<Object?, Object?> map) {
    double read(String key, double fallback, double min, double max) {
      final value = map[key];
      if (value is! num) return fallback;
      return value.toDouble().clamp(min, max).toDouble();
    }

    const d = BarSettings();
    return BarSettings(
      width: read('width', d.width, minWidth, maxWidth),
      thickness: read('thickness', d.thickness, minThickness, maxThickness),
      bottom: read('bottom', d.bottom, minBottom, maxBottom),
      offsetX: read('offsetX', d.offsetX, minOffsetX, maxOffsetX),
      colorMode: BarColorMode.values.firstWhere(
        (m) => m.name == map['colorMode'],
        orElse: () => d.colorMode,
      ),
    );
  }
}

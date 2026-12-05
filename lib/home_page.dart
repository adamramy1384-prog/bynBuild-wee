import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import 'bar_settings.dart';
import 'native_bridge.dart';

const _wallpaper = AssetImage('assets/background.jpg');

class HomePage extends StatefulWidget {
  const HomePage({super.key});

  @override
  State<HomePage> createState() => _HomePageState();
}

class _HomePageState extends State<HomePage> with WidgetsBindingObserver {
  final _bridge = NativeBridge();
  BarState _state = const BarState();
  BarSettings _settings = const BarSettings();
  bool _lightPreview = false;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _refresh();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) _refresh();
  }

  Future<void> _refresh() => _run(() async {});

  Future<void> _run(Future<void> Function() action) async {
    try {
      await action();
      final state = await _bridge.getState();
      if (!mounted) return;
      setState(() {
        _state = state;
        _settings = state.settings;
      });
    } on PlatformException catch (e) {
      _notify(e.message ?? 'حدث خطأ غير متوقع');
    }
  }

  void _notify(String message) {
    if (!mounted) return;
    ScaffoldMessenger.of(context)
        .showSnackBar(SnackBar(content: Text(message)));
  }

  void _update(BarSettings s) {
    setState(() => _settings = s);
    _bridge.save(s).catchError((Object _) => _notify('تعذر حفظ الإعدادات'));
  }

  void _toggle(bool value) {
    if (value && !_state.canEnable) {
      _notify('فعّل إذن الظهور فوق التطبيقات أو خدمة إمكانية الوصول أولاً');
      return;
    }
    _run(() => _bridge.setEnabled(value));
  }

  @override
  Widget build(BuildContext context) {
    return Container(
      decoration: const BoxDecoration(
        color: Color(0xFF053A5C),
        image: DecorationImage(image: _wallpaper, fit: BoxFit.cover),
      ),
      child: Scaffold(
      backgroundColor: Colors.transparent,
      appBar: AppBar(
        title: const Text('شريط أبيض 🤍'),
        centerTitle: true,
        backgroundColor: Colors.transparent,
        scrolledUnderElevation: 0,
      ),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          _preview(),
          const SizedBox(height: 12),
          Card(
            child: SwitchListTile(
              key: const Key('power'),
              title: const Text('تشغيل الشريط'),
              subtitle: Text(_state.enabled ? 'يعمل الآن' : 'متوقف'),
              value: _state.enabled,
              onChanged: _toggle,
            ),
          ),
          _permissions(),
          _colorCard(),
          Card(
            child: Padding(
              padding: const EdgeInsets.symmetric(vertical: 8),
              child: Column(
                children: [
                  _slider('الطول', _settings.width, BarSettings.minWidth,
                      BarSettings.maxWidth, (v) => _settings.copyWith(width: v)),
                  _slider(
                      'السمك',
                      _settings.thickness,
                      BarSettings.minThickness,
                      BarSettings.maxThickness,
                      (v) => _settings.copyWith(thickness: v)),
                  _slider(
                      'الارتفاع عن أسفل الشاشة',
                      _settings.bottom,
                      BarSettings.minBottom,
                      BarSettings.maxBottom,
                      (v) => _settings.copyWith(bottom: v)),
                  // الشريط الأفقي بالاتجاه من اليسار لليمين ليطابق حركة الشاشة
                  _slider(
                      'الإزاحة يميناً ويساراً',
                      _settings.offsetX,
                      BarSettings.minOffsetX,
                      BarSettings.maxOffsetX,
                      (v) => _settings.copyWith(offsetX: v),
                      direction: TextDirection.ltr),
                  TextButton.icon(
                    onPressed: () => _update(
                        BarSettings(colorMode: _settings.colorMode)),
                    icon: const Icon(Icons.restart_alt),
                    label: const Text('استعادة القياسات الافتراضية'),
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
      ),
    );
  }

  Widget _preview() {
    final dark = switch (_settings.colorMode) {
      BarColorMode.black => true,
      BarColorMode.white => false,
      BarColorMode.auto => _lightPreview,
    };
    return GestureDetector(
      onTap: () => setState(() => _lightPreview = !_lightPreview),
      child: Container(
        height: 150,
        clipBehavior: Clip.hardEdge,
        decoration: BoxDecoration(
          color: _lightPreview ? Colors.white : const Color(0xFF053A5C),
          image: _lightPreview
              ? null
              : const DecorationImage(
                  image: _wallpaper,
                  fit: BoxFit.cover,
                  alignment: Alignment.bottomCenter,
                ),
          borderRadius: BorderRadius.circular(24),
          border: Border.all(color: Colors.white24),
        ),
        child: Stack(
          children: [
            Center(
              child: Text(
                'معاينة — اضغط لتبديل الخلفية',
                style: TextStyle(
                    color: _lightPreview ? Colors.black54 : Colors.white54),
              ),
            ),
            Positioned(
              left: 0,
              right: 0,
              bottom: _settings.bottom,
              child: Center(
                child: Transform.translate(
                  offset: Offset(_settings.offsetX, 0),
                  child: Container(
                    key: const Key('preview-bar'),
                    width: _settings.width,
                    height: _settings.thickness,
                    decoration: BoxDecoration(
                      color: dark ? Colors.black : Colors.white,
                      borderRadius: BorderRadius.circular(100),
                    ),
                  ),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _permissions() {
    Widget row(String title, String subtitle, bool ok, VoidCallback open) =>
        ListTile(
          leading: Icon(ok ? Icons.check_circle : Icons.error_outline,
              color: ok ? Colors.greenAccent : Colors.amber),
          title: Text(title),
          subtitle: Text(subtitle),
          trailing: ok
              ? null
              : FilledButton.tonal(onPressed: open, child: const Text('تفعيل')),
        );

    return Card(
      child: Column(
        children: [
          row(
              'الظهور فوق التطبيقات',
              'لعرض الشريط على الشاشة',
              _state.overlayGranted,
              () => _run(_bridge.openOverlaySettings)),
          row(
              'خدمة إمكانية الوصول',
              'للتلوين التلقائي والظهور فوق شريط التنقل. تُحلَّل لقطة الشاشة في الذاكرة فقط ولا تُحفظ ولا تُرسل',
              _state.accessibilityEnabled,
              () => _run(_bridge.openAccessibilitySettings)),
          row('الإشعارات', 'لإظهار إشعار الخدمة وزر الإيقاف',
              _state.notificationsGranted,
              () => _run(_bridge.requestNotifications)),
          if (!_state.accessibilityEnabled)
            ListTile(
              title: const Text('الخدمة رمادية أو محظورة؟'),
              subtitle: const Text(
                  'من معلومات التطبيق اضغط ⋮ ثم «السماح بالإعدادات المقيّدة»'),
              trailing: TextButton(
                onPressed: () => _run(_bridge.openAppSettings),
                child: const Text('فتح'),
              ),
            ),
        ],
      ),
    );
  }

  Widget _colorCard() {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          children: [
            const Text('لون الشريط'),
            const SizedBox(height: 8),
            SegmentedButton<BarColorMode>(
              segments: const [
                ButtonSegment(value: BarColorMode.auto, label: Text('تلقائي')),
                ButtonSegment(value: BarColorMode.white, label: Text('أبيض')),
                ButtonSegment(value: BarColorMode.black, label: Text('أسود')),
              ],
              selected: {_settings.colorMode},
              onSelectionChanged: (s) =>
                  _update(_settings.copyWith(colorMode: s.first)),
            ),
            if (_settings.colorMode == BarColorMode.auto &&
                (!_state.autoColorSupported || !_state.accessibilityEnabled))
              Padding(
                padding: const EdgeInsets.only(top: 8),
                child: Text(
                  _state.autoColorSupported
                      ? 'التلوين التلقائي يحتاج خدمة إمكانية الوصول'
                      : 'التلوين التلقائي يحتاج أندرويد 11 أو أحدث',
                  style: const TextStyle(color: Colors.amber),
                ),
              ),
          ],
        ),
      ),
    );
  }

  Widget _slider(String label, double value, double min, double max,
      BarSettings Function(double) apply,
      {TextDirection? direction}) {
    Widget slider = Slider(
      value: value,
      min: min,
      max: max,
      onChanged: (v) => _update(apply(v.roundToDouble())),
    );
    if (direction != null) {
      slider = Directionality(textDirection: direction, child: slider);
    }
    return Column(
      children: [
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 20),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [Text(label), Text('${value.round()}')],
          ),
        ),
        slider,
      ],
    );
  }
}

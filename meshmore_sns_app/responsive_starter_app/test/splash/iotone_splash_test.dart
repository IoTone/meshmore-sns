// Copyright (c) 2026 IoTone, Inc.
// SPDX-License-Identifier: MIT
import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:meshmore_sns_app/splash/iotone_splash.dart';
import 'package:meshmore_sns_app/theme/theme_controller.dart';
import 'package:package_info_plus/package_info_plus.dart';
import 'package:shared_preferences/shared_preferences.dart';
// ignore: depend_on_referenced_packages
import 'package:video_player_platform_interface/video_player_platform_interface.dart';

/// A film that keeps time with the test clock.
class _FakeFilm extends VideoPlayerPlatform {
  _FakeFilm({this.broken = false, this.hangs = false});

  final bool broken;
  final bool hangs;
  final StreamController<VideoEvent> _events = StreamController<VideoEvent>();
  Duration position = Duration.zero;
  Timer? _clock;

  @override
  Future<void> init() async {}

  @override
  Future<int?> createWithOptions(VideoCreationOptions options) async {
    if (broken) throw StateError('no decoder');
    if (!hangs) {
      _events.add(VideoEvent(
        eventType: VideoEventType.initialized,
        duration: const Duration(seconds: 8),
        size: const Size(720, 720),
      ));
    }
    return 1;
  }

  @override
  Stream<VideoEvent> videoEventsFor(int playerId) => _events.stream;

  @override
  Future<void> play(int playerId) async {
    _clock = Timer.periodic(const Duration(milliseconds: 100),
        (_) => position += const Duration(milliseconds: 100));
  }

  @override
  Future<void> pause(int playerId) async => _clock?.cancel();

  @override
  Future<void> dispose(int playerId) async => _clock?.cancel();

  @override
  Future<Duration> getPosition(int playerId) async => position;

  @override
  Future<void> setLooping(int playerId, bool looping) async {}

  @override
  Future<void> setVolume(int playerId, double volume) async {}

  @override
  Future<void> setPlaybackSpeed(int playerId, double speed) async {}

  @override
  Future<void> setMixWithOthers(bool mixWithOthers) async {}

  @override
  Widget buildViewWithOptions(VideoViewOptions options) =>
      const SizedBox(key: Key('film'));
}

void main() {
  int taps = 0;

  Future<void> pump(WidgetTester t, _FakeFilm film,
      {Map<String, Object> prefs = const <String, Object>{}}) async {
    taps = 0;
    SharedPreferences.setMockInitialValues(prefs);
    PackageInfo.setMockInitialValues(
        appName: 'a', packageName: 'p', version: '9.9.9',
        buildNumber: '1', buildSignature: '');
    VideoPlayerPlatform.instance = film;
    await t.pumpWidget(IotoneSplash(
      child: GestureDetector(
        behavior: HitTestBehavior.opaque,
        onTap: () => taps++,
        child: const SizedBox.expand(key: Key('app-body')),
      ),
    ));
    for (int i = 0; i < 5; i++) {
      await t.pump(const Duration(milliseconds: 10));
    }
  }

  /// Whether a tap reaches the app, which is what "the splash is gone" means.
  Future<bool> appIsReachable(WidgetTester t) async {
    final int before = taps;
    await t.tapAt(const Offset(20, 20));
    await t.pump();
    return taps > before;
  }

  Future<void> run(WidgetTester t, Duration d) async {
    for (int ms = 0; ms < d.inMilliseconds; ms += 100) {
      await t.pump(const Duration(milliseconds: 100));
    }
  }

  const Map<String, Object> seen = <String, Object>{
    IotoneSplash.seenKey: '9.9.9',
  };

  testWidgets('the app is mounted underneath from the first frame', (t) async {
    await pump(t, _FakeFilm());
    expect(find.byKey(const Key('app-body')), findsOneWidget);
    expect(find.byKey(const Key('film')), findsOneWidget);
    await run(t, const Duration(seconds: 11));
  });

  testWidgets('the first launch of a version plays the whole film', (t) async {
    await pump(t, _FakeFilm());
    await run(t, const Duration(seconds: 6));
    expect(find.byKey(const Key('film')), findsOneWidget);
    await run(t, const Duration(seconds: 3));
    expect(find.byKey(const Key('film')), findsNothing);
    expect(await appIsReachable(t), isTrue);
    final SharedPreferences p = await SharedPreferences.getInstance();
    expect(p.getString(IotoneSplash.seenKey), '9.9.9');
  });

  testWidgets('later launches play one turn of the cube', (t) async {
    await pump(t, _FakeFilm(), prefs: seen);
    await run(t, const Duration(seconds: 2));
    expect(find.byKey(const Key('film')), findsOneWidget);
    await run(t, const Duration(seconds: 2));
    expect(find.byKey(const Key('film')), findsNothing);
    expect(await appIsReachable(t), isTrue);
  });

  testWidgets('whenGone waits for the splash to leave', (t) async {
    await pump(t, _FakeFilm(), prefs: seen);
    bool gone = false;
    unawaited(IotoneSplash.whenGone.then((_) => gone = true));
    await run(t, const Duration(seconds: 2));
    expect(gone, isFalse);
    await run(t, const Duration(seconds: 2));
    expect(gone, isTrue);
  });

  testWidgets('a tap ends it, and does not reach the app', (t) async {
    await pump(t, _FakeFilm());
    expect(await appIsReachable(t), isFalse);
    await run(t, const Duration(milliseconds: 600));
    expect(find.byKey(const Key('film')), findsNothing);
    expect(await appIsReachable(t), isTrue);
  });

  testWidgets('reduce motion never shows the film', (t) async {
    await pump(t, _FakeFilm(),
        prefs: <String, Object>{ThemeController.reduceMotionKey: true});
    await run(t, const Duration(milliseconds: 600));
    expect(find.byKey(const Key('film')), findsNothing);
    expect(await appIsReachable(t), isTrue);
  });

  testWidgets('a film that cannot play is dropped', (t) async {
    await pump(t, _FakeFilm(broken: true));
    await run(t, const Duration(milliseconds: 600));
    expect(await appIsReachable(t), isTrue);
  });

  testWidgets('a film that never loads is given up on', (t) async {
    await pump(t, _FakeFilm(hangs: true));
    await run(t, const Duration(seconds: 3));
    expect(await appIsReachable(t), isTrue);
  });
}

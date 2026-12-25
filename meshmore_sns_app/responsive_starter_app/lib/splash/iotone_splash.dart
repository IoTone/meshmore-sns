// Copyright (c) 2026 IoTone, Inc.
// SPDX-License-Identifier: MIT
import 'dart:async';

import 'package:flutter/material.dart';
import 'package:package_info_plus/package_info_plus.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:video_player/video_player.dart';

import '../theme/theme_controller.dart';
import '../util/prefs.dart';

/// The IoTone Japan spatial splash, over the app while it starts.
///
/// The film is the brand's V3 Lattice mark, enhanced: one turn of the lattice
/// cube, then Fukuoka folds up and signs it. The first launch of each version
/// plays all eight seconds. Every launch after that plays the one turn, because
/// a launch is something a reader sits through many times a day.
///
/// It is a cover, not a gate. [child] is mounted and starting from the first
/// frame, so the radio connects behind the film. A tap ends it, reduce-motion
/// skips it, and a film that will not play is dropped at once.
class IotoneSplash extends StatefulWidget {
  const IotoneSplash({super.key, required this.child});

  final Widget child;

  static const String asset = 'assets/splash/iotone_spatial.mp4';

  /// Where the cube has come back round to face the reader.
  static const Duration oneTurn = Duration(seconds: 3);

  /// The film's own background, so the square has no visible edge.
  static const Color ground = Color(0xFF0F1018);

  static const String seenKey = 'mm.splash.seenVersion';

  /// How long the film may take to start, or to finish once it has, before the
  /// app stops waiting for it.
  static const Duration loadPatience = Duration(seconds: 2);
  static const Duration playPatience = Duration(seconds: 10);

  static Completer<void>? _up;

  /// Completes when no splash is on screen; at once if there never was one.
  /// For anything that would otherwise open on top of it.
  static Future<void> get whenGone => _up?.future ?? Future<void>.value();

  @override
  State<IotoneSplash> createState() => _IotoneSplashState();
}

class _IotoneSplashState extends State<IotoneSplash>
    with SingleTickerProviderStateMixin {
  late final AnimationController _fade = AnimationController(
    vsync: this,
    duration: const Duration(milliseconds: 350),
    value: 1,
  );
  // Mixing with others: a silent film must not stop the reader's music.
  late final VideoPlayerController _film = VideoPlayerController.asset(
    IotoneSplash.asset,
    videoPlayerOptions: VideoPlayerOptions(mixWithOthers: true),
  );
  final Completer<void> _done = Completer<void>();
  Timer? _patience;
  Duration _end = IotoneSplash.oneTurn;
  bool _ready = false;
  bool _leaving = false;
  bool _gone = false;

  @override
  void initState() {
    super.initState();
    IotoneSplash._up = _done;
    _patience = Timer(IotoneSplash.loadPatience, _leave);
    unawaited(_play());
  }

  Future<void> _play() async {
    try {
      final SharedPreferences p = await SharedPreferences.getInstance();
      // Read from storage: the controller that owns this setting is below us
      // and has not loaded yet. The platform's own switch counts too.
      if (Prefs.readBool(p, ThemeController.reduceMotionKey) ||
          WidgetsBinding.instance.platformDispatcher.accessibilityFeatures
              .disableAnimations) {
        return _leave();
      }
      final PackageInfo info = await PackageInfo.fromPlatform();
      final bool first =
          Prefs.readString(p, IotoneSplash.seenKey) != info.version;
      await _film.initialize();
      if (!mounted || _leaving) return;
      if (first) {
        _end = _film.value.duration;
        unawaited(Prefs.setString(p, IotoneSplash.seenKey, info.version));
      }
      _film.addListener(_watch);
      _patience?.cancel();
      _patience = Timer(IotoneSplash.playPatience, _leave);
      // On screen before it plays, so the start of the film is not missed.
      setState(() => _ready = true);
      await WidgetsBinding.instance.endOfFrame;
      if (!mounted || _leaving) return;
      await _film.play();
    } catch (_) {
      // No decoder, no plugin, no file: the app is worth more than its splash.
      _leave();
    }
  }

  void _watch() {
    final VideoPlayerValue v = _film.value;
    if (v.hasError || v.isCompleted || v.position >= _end) _leave();
  }

  void _leave() {
    if (_leaving || !mounted) return;
    _leaving = true;
    _patience?.cancel();
    // Hold the frame it left on, so the next scene does not start mid-fade.
    if (_film.value.isInitialized) unawaited(_film.pause());
    _fade.reverse().whenCompleteOrCancel(() {
      if (mounted) setState(() => _gone = true);
      _finish();
      unawaited(_film.dispose());
    });
  }

  void _finish() {
    if (!_done.isCompleted) _done.complete();
    if (identical(IotoneSplash._up, _done)) IotoneSplash._up = null;
  }

  @override
  void dispose() {
    _finish();
    _patience?.cancel();
    _fade.dispose();
    if (!_gone) unawaited(_film.dispose());
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Directionality(
      textDirection: TextDirection.ltr,
      child: Stack(
        fit: StackFit.expand,
        children: <Widget>[
          KeyedSubtree(key: const ValueKey<String>('app'), child: widget.child),
          if (!_gone)
            FadeTransition(
              opacity: _fade,
              child: Semantics(
                label: 'IoTone Japan',
                button: true,
                onTap: _leave,
                child: GestureDetector(
                  behavior: HitTestBehavior.opaque,
                  onTap: _leave,
                  child: ColoredBox(
                    color: IotoneSplash.ground,
                    child: Center(
                      child: AspectRatio(
                        aspectRatio: 1,
                        child: _ready
                            ? Stack(
                                fit: StackFit.expand,
                                children: <Widget>[
                                  VideoPlayer(_film),
                                  const _Edge(Axis.vertical),
                                  const _Edge(Axis.horizontal),
                                ],
                              )
                            : null,
                      ),
                    ),
                  ),
                ),
              ),
            ),
        ],
      ),
    );
  }
}

/// Fades two opposite sides of the film into the ground. Its city scene is
/// lit a little brighter than its first, which would show as a square.
class _Edge extends StatelessWidget {
  const _Edge(this.axis);

  final Axis axis;

  @override
  Widget build(BuildContext context) {
    final bool v = axis == Axis.vertical;
    final Color clear = IotoneSplash.ground.withValues(alpha: 0);
    return DecoratedBox(
      decoration: BoxDecoration(
        gradient: LinearGradient(
          begin: v ? Alignment.topCenter : Alignment.centerLeft,
          end: v ? Alignment.bottomCenter : Alignment.centerRight,
          colors: <Color>[
            IotoneSplash.ground, clear, clear, IotoneSplash.ground,
          ],
          stops: const <double>[0, 0.06, 0.94, 1],
        ),
      ),
    );
  }
}

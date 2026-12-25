# onnxruntime-swift-package-manager (vendored)

Upstream: https://github.com/masicai/onnxruntime-swift-package-manager, tag
`1.28.0`, commit `3fb68950a5967c8c120f9f99a1a850a43985a4c9`. MIT.

`flutter_onnxruntime` 1.9.0 depends on that package. The iOS project references
this directory as a local package of the same identity, which SwiftPM uses in
place of the remote one.

What differs: the `onnxruntime_extensions` product, its target, and the tests
and docs are removed. `flutter_onnxruntime` does not use the extensions, but
SwiftPM downloads every binary target a package declares, and that one lives on
`download.onnxruntime.ai`, whose certificate stopped matching its host name on
2026-12-24. That made every clean iOS build fail. The runtime itself is the same
binary at the same URL and checksum, and `objectivec/` is unmodified.

When `flutter_onnxruntime` is upgraded, update this copy to the version it pins,
or delete it, along with its reference in `ios/Runner.xcodeproj`.

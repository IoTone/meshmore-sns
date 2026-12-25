// swift-tools-version: 5.9
// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
//
// VENDORED for Meshmore SNS. See README.md in this directory for what differs
// from upstream and when it can be deleted.
import PackageDescription

let package = Package(
    name: "onnxruntime",
    platforms: [.iOS(.v15), .macOS(.v14)],
    products: [
        .library(name: "onnxruntime", type: .static, targets: ["OnnxRuntimeBindings"]),
    ],
    targets: [
        .target(name: "OnnxRuntimeBindings",
                dependencies: ["onnxruntime"],
                path: "objectivec",
                exclude: ["ort_checkpoint.mm",
                          "ort_checkpoint_internal.h",
                          "ort_training_session_internal.h",
                          "ort_training_session.mm",
                          "include/ort_checkpoint.h",
                          "include/ort_training_session.h",
                          "include/onnxruntime_training.h"],
                cxxSettings: [.define("SPM_BUILD")]),
        // Same URL and checksum as upstream tag 1.28.0.
        .binaryTarget(name: "onnxruntime",
                      url: "https://github.com/masicai/onnxruntime-swift-package-manager/releases/download/1.28.0/onnxruntime-libs-1.28.0.zip",
                      checksum: "7e031979787f2da0f3ff45d18431db93c4443033020b210413b287a855870c3c"),
    ],
    cxxLanguageStandard: .cxx17
)

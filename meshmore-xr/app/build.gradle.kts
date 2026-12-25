// Copyright (c) 2026 IoTone, Inc.
// SPDX-License-Identifier: MIT

import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// IMPORTED, not fully qualified. In a Gradle .kts the name `java` resolves to
// the Java plugin's extension accessor at every scope in this file, so
// `java.util.Properties` does not compile anywhere in it.
val keystoreProps: Properties? =
    rootProject.file("app/keystore.properties").takeIf { it.exists() }?.let { f ->
        Properties().apply { f.inputStream().use { load(it) } }
    }

// THE VERSION, IN ONE PLACE, BUMPED BY HAND ON PURPOSE.
//
// Operator's instruction, 2026-08-12: move the minor with the changes. Four
// separate builds went onto the glasses in one afternoon all calling themselves
// 0.1.0, and "is that the one you just installed?" cost a device cycle to
// answer every time.
//
//   BUILD  moves on EVERY build that goes onto a device. This is the one that
//          answers "is that the one you just installed?", which is asked
//          several times an afternoon, and it is cheap because it means
//          nothing else.
//   MINOR  moves for a real step in what the app is, not for each change that
//          lands. Corrected 2026-08-12: the first cut moved the minor per
//          change and the minor is not what a device test is asking about.
//   PATCH  for a fix on top of a minor already installed somewhere.
//   MAJOR  stays 0 until launch.
//
// BUILD RESETS TO 0 ON A MINOR BUMP, and versionCode is derived so it stays
// monotonic across both: an installer refuses a downgrade, and hand-maintained
// codes drift out of order exactly when several builds are being flashed in a
// hurry.
val verMajor = 0
val verMinor = 4
// ⚠️ PATCH, not MINOR. 121 strings came back from the native reviewer on
// 2026-08-27 — 108 rewritten, 13 approved — which is a correction to text
// already installed rather than "a real step in what the app is". Bump the
// minor instead if you read a shippable Japanese UI as a step; the rule above
// is the one to argue with, not this line.
val verPatch = 2
// Moves because the source changed after build 1 was flashed: the 108 reviewed
// Japanese strings were finally applied, three manifest declarations changed
// (<queries> for the recogniser, WAKE_LOCK and ACCESS_NETWORK_STATE removed,
// the ARCore dependency type declared), and debugSymbolLevel was set. This is
// the build that goes to Play, so it is not the one that was worn — see the
// playbook's ship-blocker list.
// 3, not 2. versionCode 4102 was uploaded and REJECTED by Play for requiring
// android.software.xr.api.spatial, and a rejected upload consumes its
// versionCode permanently — Play will not accept 4102 again under any content.
// 2 — the NO RADIO card's pinch was never wired (Advice.kt).
// 1 — PATCH 0.4.2, build 1. Two defects found by the first lint run the project
// has ever had, both affecting Japanese users only and both invisible to every
// test done so far: the bundle split by language, and the region disclaimer
// shipped the unreviewed first pass shifted by one line.
// 2 — the NO RADIO card's "PINCH HERE — SEARCH AGAIN" was never wired to
// input (Advice.kt had no InteractableComponent); found on worn glass.
// 3 — HALO menus closed by a resting hand read as B; B now needs fingers up
// and 2.5 s clear of the last pinch (Hands.deliberateB).
// 4 — radio-bay COMMIT never reached the radio (bookkeeping only); arm
// expiry repainted any bay as APP; REGION row now shows a staged choice.
// 5 — HEADSET LOCATION on now beats a radio fix; region check re-runs when
// the position source or the radio region changes.
// 6 — region check accepts any preset on the same band (JAPAN MESHCORE
// in Japan was flagged because the box suggests ARIB T108).
// 7 — opening a surface pip puts the FIND keyboard away (B closed an
// invisible FIND instead of MAP); FIND re-shows the keyboard on refocus.
// 8 — ring rebuilds are held while the FIND keyboard is up: each rebuild
// created panels, a new panel took window focus, and the IME hid.
// 9 — the IoTone Japan maker's mark stands under the boot surface.
val verBuild = 9

android {
    namespace = "com.iotj.meshmore.xr"

    // compileSdk 36 is REQUIRED by androidx.xr.compose's alpha AAR metadata.
    // The constraint applies to the consuming module only, which is why
    // libmeshcore-android can stay at 35 and the SNS app is unaffected.
    compileSdk = 36

    defaultConfig {
        // WHEN THIS APK WAS BUILT, for the splash stamp.
        //
        // STILL EARNS ITS PLACE now that the version moves. The version answers
        // "which change is this"; the timestamp answers "is this the compile I
        // just ran", and during an afternoon of fixes at one minor those are
        // different questions. Both go under the wordmark.
        buildConfigField("long", "BUILD_TIME", "${System.currentTimeMillis()}L")

        applicationId = "com.iotj.meshmore.xr"
        minSdk = 34          // Android XR baseline
        targetSdk = 36     // Play's floor for new submissions; compileSdk already 36
        // 0.3.0 build 1 -> 3001. The name's own digits, shifted up two places,
        // with the build in the last two: readable back to the version it came
        // from, and it still climbs when only the build moves. 100 builds under
        // a minor is more than any minor has ever needed here.
        versionCode =
            (verMajor * 1000 + verMinor * 10 + verPatch) * 100 + verBuild
        versionName = "$verMajor.$verMinor.$verPatch"
        // XR devices are arm64. Also collect a symbol table: we ship no native
        // code of our own (no CMakeLists.txt, no .c/.cpp), so the .so files in
        // the bundle arrive prebuilt and stripped inside Google's AARs and this
        // gathers nothing today. It is set so that symbols travel with the FIRST
        // build that does contain native code, rather than being remembered
        // after the first unreadable crash.
        ndk {
            abiFilters += "arm64-v8a"
            debugSymbolLevel = "SYMBOL_TABLE"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin { compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17 } }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    /**
     * SIGNING, from a file that is not in the repository.
     *
     * Put a `keystore.properties` next to this build file with:
     *
     *   storeFile=/absolute/path/to/meshmore.jks
     *   storePassword=...
     *   keyAlias=...
     *   keyPassword=...
     *
     * If it is absent the release build still runs and produces an UNSIGNED
     * apk, which is what happens on any machine that is not the release one —
     * a build that fails outright because a secret is missing is a build
     * nobody else can run.
     */
    signingConfigs {
        if (keystoreProps != null) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
                // V2 AND V3. The build signed with v2 alone, which Play accepts
                // and which cannot ever be rotated: v3 is the scheme that
                // carries a proof-of-rotation record, so enabling it now is
                // what keeps the option of replacing this key later without
                // starting a new listing. v1 stays off — it is JAR signing for
                // API < 24 and minSdk here is 34.
                enableV1Signing = false
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    // DO NOT SPLIT THE BUNDLE BY LANGUAGE.
    //
    // AGP's default is to split, so Play delivers only the resources matching
    // the device's own locale. This app switches locale at runtime — SETUP has
    // a language row, and L10n.setLocale() is how a wearer reads the app in
    // Japanese — and a runtime switch cannot reach a split that was never
    // installed. On an English headset the Japanese UI would simply have fallen
    // back to English, silently.
    //
    // Found by lint (AppBundleLocaleChanges) on 2026-10-09, after 0.4.1 shipped.
    // Every test to that point was a sideloaded universal APK, which carries all
    // locales and so could never have shown it. The Play Core language-download
    // API is the other way to fix this; disabling the split costs a little size
    // and no code, and this app is 10 MB.
    bundle {
        language {
            enableSplit = false
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            // SAYS SO ON THE SPLASH, AND SAYS WHICH BUILD. A stamp reading
            // "v0.3.0" is indistinguishable from the release of the same name,
            // and from the four other debug builds of that same minor that went
            // onto the glasses the same afternoon. The build number is the part
            // a device test actually reads.
            versionNameSuffix = "-debug.$verBuild"
        }
        release {
            // R8 ON. It failed twice (4104, 4105) with AbstractMethodError in the
            // XR spatial-state callback, and the cause was not shrinking: R8
            // desugars lambdas, androidx.xr builds 26 of them on
            // com.android.extensions.xr.function.Consumer, and that interface is
            // provided by the device rather than by any artifact we depend on.
            // With the SAM unresolvable R8 emitted lambdas whose accept() the
            // compositor could not call. A one-method compileOnly stub fixes it
            // at the root — see libs/xr-extensions-stub.jar.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (keystoreProps != null) {
                signingConfig = signingConfigs.getByName("release")
            } else {
                logger.warn(
                    "MeshmoreXR: no app/keystore.properties — release apk will be UNSIGNED",
                )
            }
        }
    }

    packaging {
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            // libmeshcore brings BouncyCastle, which ships an OSGi manifest inside
            // its multi-release JAR at the same path as jspecify's. Neither is used
            // at runtime on Android; without this the APK merge fails outright.
            // Anything consuming libmeshcore from an Android app will hit this.
            "/META-INF/versions/*/OSGI-INF/**",
            "/META-INF/versions/*/module-info.class",
        )
    }
}

dependencies {
    // --- Compose ------------------------------------------------------------
    implementation(platform("androidx.compose:compose-bom:2026.05.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // --- Jetpack XR ---------------------------------------------------------
    // Three of the four core libraries reached 1.0.0-beta01 on 2026-07-15;
    // xr.compose is still alpha. These are two release waves PAST the
    // "Developer Preview 4" SDK bundle (2026-05-19) -- see design brief 1.2.
    implementation("androidx.xr.compose:compose:1.0.0-alpha16")
    implementation("androidx.xr.scenecore:scenecore:1.0.0-beta01")
    implementation("androidx.xr.arcore:arcore:1.0.0-beta01")
    implementation("androidx.xr.runtime:runtime:1.0.0-beta01")

    // --- MeshCore protocol stack (composite build, no publish step) ---------
    // Pure-Java codec/crypto arrives transitively as an `api` dependency.
    // COMPILE-ONLY, NEVER PACKAGED. One interface, so R8 can desugar the 26
    // lambdas androidx.xr builds on it. The Android XR system image provides the
    // real class at runtime; see stubsrc/ and proguard-rules.pro.
    compileOnly(files("libs/xr-extensions-stub.jar"))

    implementation("io.iotone.meshcore:libmeshcore-android")

    testImplementation("junit:junit:4.13.2")
    // org.json ships in the Android SDK but is a stub in unit tests; the real
    // implementation lets the DEVICE CATALOGUE be parsed and asserted on a
    // desktop, which is where a typo in it should be caught.
    testImplementation("org.json:json:20240303")
}

// androidx.lifecycle 2.11.0 raised its floor to compileSdk 37 AND AGP 9.1+.
// AGP is pinned at 8.10.1 to match libmeshcore-android -- a composite build
// cannot sensibly load two AGP versions -- so hold lifecycle just below that
// line. Anything can drag 2.11 in transitively, hence a force rather than a
// plain version pin.
//
// Lifting this is a deliberate migration (AGP 9.x + compileSdk 37) that has to
// move libmeshcore-android too, since it is shared with the Flutter SNS app.
configurations.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "androidx.lifecycle" && requested.version == "2.11.0") {
            useVersion("2.10.0")
            because("2.11.0 requires AGP 9.1+/compileSdk 37; this build is AGP 8.10.1/36")
        }
    }
}

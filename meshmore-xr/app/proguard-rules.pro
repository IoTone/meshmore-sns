# MeshmoreXR — R8 rules.
#
# WHY THIS FILE IS SHORT. R8 was off until 2026-09-25 and the reason recorded
# in RELEASE-SIGNING.md was the usual one: a shrinker that renames fields
# breaks anything reflecting over them, silently, and the failure looks like a
# protocol bug rather than a build one. That reason was checked rather than
# assumed before turning R8 on:
#
#   * 86 Kotlin sources in the app: no Class.forName, no getDeclaredField,
#     no getDeclaredMethod, no newInstance.
#   * No serialization library anywhere — no kotlinx.serialization, Gson,
#     Moshi, Jackson, protobuf or Retrofit. The mesh wire format is packed by
#     hand, so no field name survives to runtime to be renamed.
#   * libmeshcore-android is plain Java with no JNI, and it already ships
#     `-keep class io.iotone.meshcore.** { *; }` as a consumer rule, which R8
#     applies without anything being written here.
#   * Compose and the androidx.xr.* artifacts ship their own consumer rules
#     inside their AARs.
#
# So the app needs almost nothing of its own. Anything added below should say
# what broke without it.

# THE SPLASH READS BuildConfig. Keep the field values R8 would otherwise inline
# and then strip, because the build stamp is how a device test tells which
# compile it is holding.
-keepclassmembers class com.iotj.meshmore.xr.BuildConfig {
    public static final <fields>;
}

# A LINE NUMBER IN A CRASH IS WORTH MORE THAN THE BYTES IT COSTS. Without this
# a Play Console stack trace is method names against no line numbers, and the
# mapping file cannot put them back.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# THE XR SYSTEM EXTENSIONS ARE NOT ON THE COMPILE CLASSPATH, AND SHOULD NOT BE.
# `com.android.extensions.xr.*` is provided by the XR device at runtime — it is
# how SceneCore's split-engine talks to the system compositor. R8 sees
# androidx.xr referencing 15 classes it cannot resolve and fails the build:
#
#   Missing class com.android.extensions.xr.XrExtensionResult
#   (referenced from SceneLeashNodeFactory.lambda$createSceneLeash$0)
#
# These are warnings to silence, not classes to keep: nothing of ours is being
# stripped, and the references stay intact for the device to satisfy. AGP wrote
# the same 15 lines into build/intermediates/mapping/release/.../missing_rules.txt
# one class at a time; the wildcard is that list, and will absorb the next
# extension androidx.xr starts calling.
-dontwarn com.android.extensions.xr.**

# ---------------------------------------------------------------------------
# AND THEN IT CRASHED ON LAUNCH, WHICH IS WHY THE RULES ABOVE ARE NOT ENOUGH.
#
#   java.lang.AbstractMethodError: abstract method
#   "void com.android.extensions.xr.function.Consumer.accept(java.lang.Object)"
#     at com.android.extensions.xr.XrExtensions.lambda$setSpatialStateCallback$7
#
# `-dontwarn` stops R8 complaining about a missing type; it does NOT let R8
# reason about one. The XR extension interfaces live on the device, so R8 sees
# androidx.xr creating lambdas that implement an interface whose method
# signatures it cannot read, rewrites them anyway, and the bridge method that
# comes out does not match what the system will call. The app dies the moment
# the compositor invokes the spatial-state callback — that is, immediately.
#
# So the XR runtime is kept whole. It is the one part of this app that talks to
# classes R8 cannot see, and it is not ours to optimise.
-keep class androidx.xr.** { *; }
-keep interface androidx.xr.** { *; }
-keep class com.google.androidxr.** { *; }
-keep interface com.google.androidxr.** { *; }
-keep class com.android.extensions.xr.** { *; }
-keep interface com.android.extensions.xr.** { *; }

# Anything handed to the extensions as a callback must keep its real signature.
-keepclassmembers class * {
    *** accept(java.lang.Object);
}

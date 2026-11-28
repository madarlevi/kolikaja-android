# SPDX-License-Identifier: AGPL-3.0-only
# Copyright (C) 2026 madarlevi
#
# Release builds: R8 enabled. Retrofit, OkHttp and kotlinx.serialization ship their own
# consumer rules; keep only the generated client's models and API interfaces (not its
# default logging client).
-keep class io.github.madarlevi.kolikaja.api.models.** { *; }
-keep interface io.github.madarlevi.kolikaja.api.apis.** { *; }
-keep class io.github.madarlevi.kolikaja.api.infrastructure.*Adapter { *; }
-keepattributes Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations, AnnotationDefault
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

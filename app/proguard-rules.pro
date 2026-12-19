# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.

# Rhino JS engine (NewPipeExtractor dependency) references java.beans which is absent in Android SDK
-dontwarn java.beans.**

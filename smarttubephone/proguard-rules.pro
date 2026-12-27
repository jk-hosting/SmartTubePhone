# R8 rules for the phone app (release builds, see build.gradle).
#
# The shared SmartTube code was written for unminified builds: it finds a lot of things by name at
# runtime, and a wrong guess there is silent (an empty list, a lost setting) rather than a crash. So
# SmartTube's own code is kept whole and R8 only works on this module and the libraries, which is
# where nearly all the unused code is. That also means upstream syncs need no new rules here.

# Never rename classes. SmartTube names its settings after them (DataSaverBase, HiddenPrefs,
# GlobalPreferences), so new names would lose everybody's settings and sign-in with the update.
# PhoneApp and the error handling also look at class names.
-dontobfuscate

# Generics and annotations drive Gson, Retrofit and the JsonPath converters; the rest keeps crash
# reports readable (mapping.txt is still needed for exact lines and inlined methods)
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*,SourceFile,LineNumberTable

# SmartTube's core and the YouTube API: JSON models, Retrofit interfaces, settings, classes started
# by name. Not its R classes (they list every resource, so nothing would count as unused) nor the
# TV home screen module.
-keep class !**.R,!**.R$*,!com.liskovsoft.leanbackassistant.**,com.liskovsoft.** { *; }

# Player engine: SmartTube reads and changes private fields by name (Helpers.getField / setField in
# LiveDashManifestParser, TrackErrorFixer, DelayMediaCodecAudioRenderer...)
-keepclassmembers class com.google.android.exoplayer2.** { <fields>; }

# Protobuf messages (SABR streaming) find their fields by name
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite { <fields>; }

# V8 (YouTube's player scripts): called from native code
-keep class com.eclipsesource.v8.** { *; }

# JsonPath creates its functions and JSON readers by reflection
-keep class com.jayway.jsonpath.** { *; }
-keep class net.minidev.** { *; }

# Fragments are recreated by name. The official library brings this rule; the :fragment-1.1.0 copy
# doesn't.
-keep public class * extends androidx.fragment.app.Fragment { public <init>(); }

# Optional parts of JsonPath, slf4j and dnsjava that aren't in the app (or on Android at all)
-dontwarn com.fasterxml.jackson.**
-dontwarn org.apache.tapestry5.json.**
-dontwarn org.codehaus.jettison.json.**
-dontwarn org.slf4j.impl.StaticLoggerBinder
-dontwarn sun.net.spi.nameservice.**

# Keep class and method names readable while still shrinking unused code/resources
-dontobfuscate

# Keep youtubedl-android wrapper & reflective JSON mapping
-keep class com.yausername.** { *; }
-keepclassmembers class com.yausername.** { *; }

# Keep Jackson annotations & databind models used by VideoInfo / VideoFormat
-keep class com.fasterxml.jackson.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-dontwarn com.fasterxml.jackson.**
-dontwarn javax.xml.**
-dontwarn java.beans.**

# Keep Melody components & models safe
-keep class com.melody.downloader.MelodyApp { *; }
-keep class com.melody.downloader.MainActivity { *; }
-keep class com.melody.downloader.QuickShareActivity { *; }
-keep class com.melody.downloader.engine.DownloadService { *; }

# Keep Apache Commons Compress / IO classes used by youtubedl-android zip extraction
-keep class org.apache.commons.compress.** { *; }
-dontwarn org.apache.commons.**

# Suppress benign warnings from optional transitive references
-dontwarn okio.**
-dontwarn okhttp3.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

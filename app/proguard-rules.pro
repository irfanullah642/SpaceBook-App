# SpaceBook R8 / ProGuard Configuration for Production Release

# Serialization: keep generated serializers and data contracts
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-keepclassmembers class pk.wantuch.spacebook.data.remote.** { *; }
-keepclassmembers class pk.wantuch.spacebook.data.model.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}

# JavaScript Bridge for Reader and WebView
-keepclassmembers class pk.wantuch.spacebook.ui.reader.ReaderBridge {
    @android.webkit.JavascriptInterface <methods>;
    *;
}
-keepclassmembers class pk.wantuch.spacebook.ui.web.** {
    @android.webkit.JavascriptInterface <methods>;
}

# Retrofit & OkHttp
-dontwarn org.slf4j.**
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-keepattributes Signature
-keepattributes Exceptions
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# Room SQLite Database
-keepclassmembers class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Hilt & Dependency Injection
-keep class * extends android.app.Application
-keep class * extends android.app.Service
-keep class * extends android.content.BroadcastReceiver
-keep class * extends android.content.ContentProvider
-keep class * extends android.app.Activity

# Google Play Billing Client
-keep class com.android.billingclient.api.** { *; }
-dontwarn com.android.billingclient.api.**

# Google Analytics & Firebase Crashlytics
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keepattributes SourceFile,LineNumberTable

# Every WebView bridge in the app (SbWebView, BookSearch and any later one): the page calls these methods by name
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface

# Retrofit with suspend functions under R8 full mode (the generic return types must survive)
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-if interface * { @retrofit2.http.* <methods>; }
-keep,allowobfuscation interface <1>

# kotlinx.serialization: the generated serializers of every @Serializable class (prep, billing, feed, test prep, remote models)
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    static ** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class **$$serializer { *; }
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1>$Companion { kotlinx.serialization.KSerializer serializer(...); }

# The Advertising ID library is left out on purpose (children's audience): Firebase Analytics only uses it when it is present
-dontwarn com.google.android.gms.ads.identifier.**

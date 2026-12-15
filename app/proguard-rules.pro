# KoolGPT ProGuard / R8 rules
-keepclassmembers class * {
    @dagger.hilt.android.lifecycle.HiltViewModel <init>(...);
}

# Keep JNI native bridge methods and signatures
-keep class com.koolgpt.ai.llamacpp.LlamaCppNativeBridge { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep Room entities & DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.**

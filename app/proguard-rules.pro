# Keep CHOOM database models, entities, and custom type converters under R8 minification
-keep class com.choom.app.core.database.** { *; }
-keep class com.choom.app.core.model.** { *; }

# Keep Media3 session / ExoPlayer reflection hooks
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# Libraries ship their consumer rules. Keep only metadata required by this scaffold.
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,AnnotationDefault

# Ktor engines discovered through service metadata.
-keep class io.ktor.client.engine.okhttp.OkHttpEngineContainer { *; }

# Serialization's generated serializers and companion lookup.
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> { static <1>$Companion Companion; }
-keepclassmembers class **$$serializer { *; }

# The manifest roots the media service; Media3 supplies its own consumer rules.
# Room generates and loads database implementations when entities are added.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class **_Impl { *; }

# Extractor/Rhino use reflection. See the pinned extractor README's shrinking notes.
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.tools.**
-keep class org.schabi.newpipe.extractor.timeago.patterns.** { *; }
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite { <fields>; }

# Optional desktop JavaBean JSON converter; safe-standard-object scripts do not use it.
-dontwarn java.beans.BeanDescriptor
-dontwarn java.beans.BeanInfo
-dontwarn java.beans.IntrospectionException
-dontwarn java.beans.Introspector
-dontwarn java.beans.PropertyDescriptor

# Rhino's JVM-only JIT linker. The extractor explicitly enables interpreted mode.
-dontwarn jdk.dynalink.**

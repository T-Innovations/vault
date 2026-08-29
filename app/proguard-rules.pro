# Vault — ProGuard / R8 rules.

# Keep Compose preview classes out of release optimisation noise.
-dontwarn androidx.compose.ui.tooling.**

# Coroutines metadata (used internally by lifecycle/datastore).
-dontwarn kotlinx.coroutines.debug.**

# Suppress optional Kotlin metadata used only by the IDE.
-dontwarn kotlin.Unit

# ── Online play (v1.2) — Firebase / Firestore ────────────────────────────────
# Firebase ships its own consumer rules for the SDK. The only thing R8 can't
# infer is our Firestore data model: those classes are populated by reflection
# in toObject()/toObjects(), so their no-arg constructors and field names must
# survive minification.
-keep class com.tinnovations.vault.net.model.** { *; }
-keepclassmembers class com.tinnovations.vault.net.model.** {
    <init>();
    <fields>;
}
-keepattributes Signature,*Annotation*,EnclosingMethod,InnerClasses

# Defensive: keep enum valueOf/values used by serialized state.
-keepclassmembers enum com.tinnovations.vault.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# App-specific R8 rules. kotlinx.serialization, Compose and AndroidX ship their own consumer
# rules; the service, receiver and activity are kept through the manifest.

# Keep the enableEdgeToEdge() call visible by name: R8 otherwise inlines it into
# SereneFlowActivity.onCreate, and Play Console, which scans the dex for the call, then warns that
# edge-to-edge may not display for all users. The call goes through enable$default.
-keep class androidx.activity.EdgeToEdge {
    public static *** enable(...);
    public static *** enable$default(...);
}
-keepnames class androidx.activity.ComponentActivity
-keepnames class androidx.activity.SystemBarStyle

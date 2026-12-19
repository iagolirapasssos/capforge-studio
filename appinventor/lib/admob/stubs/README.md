Compile-time stand-ins for the few Google Mobile Ads SDK classes that the
AdMob components call. They are only used to compile AndroidRuntime.jar and
are never packaged into an app: the real classes come from the SDK libraries
that `../fetch-admob.sh` downloads when the build server is built. The
"AdMob libraries" workflow compiles the AdMob glue against the real SDK, so a
signature that drifts from the newest SDK fails there.

The `com/android/billingclient/api` folder does the same for the Play Billing
Library that the InAppBilling component calls (`../fetch-admob.sh billing`).

The `com/google/mlkit` and `com/google/android/gms/tasks` folders do the same for
Google ML Kit, which the Computer Vision components call
(`../fetch-admob.sh vision`). The "Vision check" workflow compiles the vision
bridge against the real ML Kit.

The `com/startapp` and `com/unity3d` folders do the same for the Start.io SDK
and the Unity Ads SDK, which the StartIo and Unity ad components call
(`../fetch-admob.sh startio unity`). The "Other ads check" workflow compiles
their bridges against the real SDKs.

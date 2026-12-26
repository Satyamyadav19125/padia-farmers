# Padia Farmers

The Android app for rice farmers. Version 0.10. Hindi first, English with one tap.

The farmer registers (phone number, ID proof, walk around the field), fills in the pre-enrollment, learns AWD, joins a carbon project and measures the water with a ruler in the AWD pipe. A helper explains every page and speaks.

## Build
Needs Java 17, the Android SDK 36, build tools 36.1.0, NDK 30.0.16248370 and CMake 4.4.5. Put the SDK path in `local.properties` as `sdk.dir=...`.

    ./gradlew testDebugUnitTest assembleRelease

The APK is then in `app/build/outputs/apk/release/`.

## Where things are
`app/src/main/java/earth/padiahorizon/farmer/`
- `Farmers.kt`: the farmer's pages and the helper
- `Tips.kt`: what the helper says
- `Questions.kt`: all questions, papers and the eligibility rules
- `Logic.kt`: the water rules
- `Net.kt`: sending to the server
- `Store.kt`: what is kept on the phone
- `MainActivity.kt`: moving between pages, camera, GPS, voice

`app/src/main/cpp/`: reads the ruler from the photo, offline.

## Not ready for farmers yet
- The server address in `Net.kt` is this computer only (127.0.0.1:8101). On any other phone the answers wait on the phone.
- The APK is signed with a test key.
- The app cannot read the ID card, does not check the phone number, and calling a field assistant does not work.
- The papers are drafts. A lawyer must check them.
- `MainActivity.kt` still holds the Padia Horizon pages, because both apps share it. They never open here.

# Padia Farmers

The Android app for rice farmers. Version 0.15 = version 0.14 (Satyam) merged into the app with the Advisor.

Languages in the app: English and Hindi. The 11 other languages of 0.14 are kept in `languages/`, outside the app for now.

## What opens
1. **Registration**: mobile number and name.
2. **Home** has three parts:
   - **Pre-enrollment**: shows whether the field is eligible, including "Have you done AWD on this field before?".
   - **Advisor**: the farmer asks about rice by voice or text and gets a short answer from the rice books, also without internet. The field map comes first and can be skipped.
   - **Project enrollment**: opens after the pre-enrollment. Everything from 0.14 is here, with the same questions, words and order.

The six steps of the project enrollment:
1. **Your place**: state, district, block, village, location.
2. **Project KYC**: who answers, ID card, project information, acres, consent, agreement and signature.
3. **Farmer and Farm KYC**: bank account, land, the field on the map, land owner and land record.
4. **Baseline survey**: last 5 years, last year, coming year.
5. **AWD training**: opens https://awd-training-tool.vercel.app/
6. **End of season survey**: variety, dates, fertiliser and yield.

Nothing is asked twice: name, phone, pre-enrollment answers, age and gender are carried over. The field drawn in step 3 is also the field of the Advisor. Back always goes one page back and never closes the app.

## Changed from 0.14
- The home page has three parts instead of seven; the seven parts became registration, pre-enrollment and the six steps.
- "Another farmer" on one phone is left out: the server knows a phone by one key, a second farmer would overwrite the first.
- **Demo mode is on** (`DEMO` in `app/build.gradle.kts`): the app always starts at registration, with a random number and the name Demo Farmer, and remembers nothing. "Skip (demo)" buttons open the closed parts. Set it to false for real farmers.
- New module `advisor/`.

## When a field is not eligible
The answers of the pre-enrollment are compared with the rice protocol of Isometric (Rice Methane Reduction v1.0) and Verra VM0051. A field is not eligible when it has only rain water, when no rice was grown on it in the last three years, when it was forest or wetland 10 years ago, when it is already in another carbon project, or when AWD is already done on it. Answers that are only unclear do not close the enrollment. The rules are in `ruledOut` in `Project.kt`.

## Fertilisers and varieties
Each crop shows only the fertilisers that are commonly given to it, after the Package of Practices of the Punjab Agricultural University (Kharif 2025, Rabi 2024-25). For each one the farmer writes the bags for one acre and the weight of a bag; the app shows the total. The lists are in `Project.kt` (`foods`, `varieties`) and have to be checked for other states.

## Voice
The app uses the voice of the phone. If the voice of a language is missing, the Hindi voice reads the text (not for English and Urdu). On the virtual phone the free program eSpeak NG is installed for this. Help speaks on every tap: it reads the questions of the opened page and the answers that can be chosen. If no voice is chosen in the settings of the phone, the app takes any voice that is installed. Help turns the media sound up to 80 percent if it is lower (not with earphones).

The training site is loaded in the background while the home page is open, so that step 6 opens at once.

## Build
**First: Git LFS.** The voice files (`*.onnx`) are too large for normal Git. Run `git lfs install` once, then `git clone` or `git pull` brings them. If a voice file is only about 1 KB, run `git lfs pull`. The download as ZIP may not contain them.

Needs Java 17, Python 3.11 (for the Advisor), the Android SDK 36, build tools 36.1.0, NDK 30.0.16248370 and CMake 4.4.5. Put the SDK path in `local.properties` as `sdk.dir=...`.

    ./gradlew testDebugUnitTest assembleRelease

The APK is then in `app/build/outputs/apk/release/`.

## Where things are
`advisor/`: the Advisor. `src/main/python/` = finds the answer, `src/main/assets/advisor/` = its page and pictures, `src/main/assets/voice/` = offline voice. `AdvisorPage.kt` in the app opens it.

`app/src/main/java/earth/padiahorizon/farmer/`
- `Project.kt`: all questions, their checks and texts, the order of the parts, the eligibility rules and the farm ID
- `ProjectPages.kt`: the pages of the questions, the answers, the map, photos and signatures
- `Farmers.kt`: language, home page, training and the helper
- `MapView.kt`: the satellite map
- `Names.kt`: the name of the farmer in the letters of the chosen language
- `Places.kt` and `app/src/main/assets/villages/`: all villages of India with their position (Local Government Directory, the same lists as in Padia Field)
- `Lang.kt`: the languages. English and Hindi stand in the code, the others in `languages/`: line 12 of `pa.txt` is line 12 of `en.txt` in Punjabi. A test checks that no text is missing.
- `Store.kt`: what is kept on the phone
- `MainActivity.kt`: moving between pages, camera, GPS, voice
- `Questions.kt`, `Net.kt`: Padia Horizon (the pre-enrollment takes its answer lists from `Questions.kt`)
- `Logic.kt`, `Ruler.kt` and `app/src/main/cpp/`: reading the water with the ruler. No page leads there at present.

`app/src/main/assets/places.json`: states and districts, the same lists as in Padia Field

## Not ready for farmers yet
- There is no server for these answers. They stay on the phone and cannot be opened on another phone.
- The mobile number is not checked with an SMS. On a shared phone, anybody who knows the number can open the answers.
- The number at the end of the farm ID is made from the mobile number. A server has to count and to keep it unique.
- The agreement is a draft. A lawyer must check it, and the name of the project developer is still an empty line.
- The translations need a check by native speakers.
- The map needs internet the first time an area is shown.
- The APK is signed with a test key.
- `MainActivity.kt` still holds the Padia Horizon pages, because both apps share it. They never open here.

# Padia Farmers

The Android app for rice farmers. Version 0.16 = version 0.15 (with the Advisor) and the changes of Satyam: one KYC section, the measurement, demo forms, no screenshots, and a website for Vercel (`web/`). Version 0.17: nearer villages and towns, an end of season survey that repeats nothing, own answers in the Advisor, the place of a reading fills itself in. Version 0.18: the list of farmers with search and filters, everything open from the start, a new text about AWD, and a website that updates itself and has a refresh button. The Android version of Satyam before this merge, with all 13 languages, is kept in the branch `satyam-0.15`.

Languages in the app: English and Hindi. The 11 other languages are kept in `languages/`, outside the app for now. The website has all 13.

## What opens
1. **Registration**: mobile number and name.
2. **Home** has three parts:
   - **Pre-enrollment**: shows whether the field is eligible, including "Have you done AWD on this field before?".
   - **Advisor**: the farmer asks about rice by voice or text and gets a short answer from the rice books, also without internet. Questions about the own answers ("How many acres have I put in the project?") are answered on the phone and never go online. The field map comes first and can be skipped.
   - **Project enrollment**: opens after the pre-enrollment. Everything from 0.14 is here, with the same questions, words and order.

The six steps of the project enrollment:
1. **Your place**: state, district, block, village, location. The own place is shown on a map and a tap corrects it. In a town the town comes first, then the nearest villages. When the location is only rough (more than 3 km), nothing is filled in until the farmer taps the right place.
2. **KYC**, with two parts inside.
   - **Project KYC**: who answers, ID card, project information, acres, consent, agreement and signature.
   - **Farmer and Farm KYC**: bank account, land, the field on the map, land owner and land record.
3. **Baseline survey**: last 5 years, last year, coming year.
4. **AWD training** (after both parts of the KYC): opens https://awd-training-tool.vercel.app/
5. **End of season survey**: only the paddy season of this year. What the baseline survey already has is shown and not asked again; if there is a plan for this season, the farmer says whether it went like the plan. Else: variety, dates, fertiliser and yield.
6. **Measurement** (after both parts of the KYC), with two parts inside.
   - **How to fix the AWD pipe**: 30 cm long, the half with holes 15 cm in the soil, the other half 15 cm above it, the mud taken out. Then the farmer marks the place of the pipe on the map.
   - **Take a reading** (only after the pipe is fixed, as often as needed): farm ID, map with field, pipe and farmer, mud taken out, cm of the pipe above the ground, cm of water inside, photo of the scale, photo of the field and a note (both can be left out), location. The location fills itself in and is shown; the farmer does not choose it. The app shows how far the water is below or above the ground and whether it is time to give water.

## Farmers
The button "Farmers" at the top of the home page (in the app also on the first page) lists every farmer enrolled on this device, each under the mobile number. The list has a search field, tabs for the three stages, and lists to choose the village and the order. One tap opens a farmer with all answers, the pen changes them, and the cross removes the farmer at once, without a question. Until the page is left, "Bring it back" restores the one that was removed last. "New registration" on the home page starts the next farmer.

## Everything is open
All parts can be opened from the start, in any order. Under each part stands its stage: pre-monitoring (registration, pre-enrollment, KYC, baseline survey, AWD training), monitoring (Adviser, measurement) or post-monitoring (end of season survey). For real farmers set `DEMO` to false, in `app/build.gradle.kts` for the app and in `web/project.js` for the website: then the parts open one after the other.

## Screenshots
The Android app blocks screenshots and screen recordings (`FLAG_SECURE`), and the list of open apps shows an empty page. A website cannot block them fully.

## Website
`web/` is the same app as a website, with its own Adviser. Vercel builds it by itself from `vercel.json`: connect the repository and keep all settings as they are. See `web/README.md`.

Nothing is asked twice: name, phone, pre-enrollment answers, age and gender are carried over. The field drawn in step 2 is also the field of the Advisor. Back always goes one page back and never closes the app.

## Changed from 0.14
- The home page has three parts instead of seven; the seven parts became registration, pre-enrollment and the six steps.
- "Another farmer" on one phone is left out: the server knows a phone by one key, a second farmer would overwrite the first.
- **Demo mode is on** (`DEMO` in `app/build.gradle.kts`): the app always starts at registration, with a random number, and no farmer is open. All farmers stay in the list "Farmers". Every part is open, and "Skip" leaves a page without an answer. Set it to false for real farmers.
- New module `advisor/`.

## When a field is not eligible
The answers of the pre-enrollment are compared with the rice protocol of Isometric (Rice Methane Reduction v1.0) and Verra VM0051. A field is not eligible when it has only rain water, when no rice was grown on it in the last three years, when it was forest or wetland 10 years ago, when it is already in another carbon project, or when AWD is already done on it. Answers that are only unclear do not close the enrollment. The rules are in `ruledOut` in `Project.kt`.

## Fertilisers and varieties
Each crop shows only the fertilisers that are commonly given to it, after the Package of Practices of the Punjab Agricultural University (Kharif 2025, Rabi 2024-25). For each one the farmer writes the bags for one acre and the weight of a bag; the app shows the total. The lists are in `Project.kt` (`foods`, `varieties`) and have to be checked for other states.

## Voice
The app uses the voice of the phone. If the voice of a language is missing, the Hindi voice reads the text (not for English and Urdu). On the virtual phone the free program eSpeak NG is installed for this. Help speaks on every tap: it reads the questions of the opened page and the answers that can be chosen. If no voice is chosen in the settings of the phone, the app takes any voice that is installed. Help turns the media sound up to 80 percent if it is lower (not with earphones).

The training site is loaded in the background while the home page is open, so that step 4 opens at once.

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
- `Field.kt`: the measurement and the list of farmers
- `MapView.kt`: the satellite map
- `Names.kt`: the name of the farmer in the letters of the chosen language
- `Places.kt` and `app/src/main/assets/villages/`: all villages of India with their position (Local Government Directory, the same lists as in Padia Field). `towns.txt` has the towns. Towns, city areas and positions that the directory does not have come from [GeoNames](https://www.geonames.org), licence CC BY 4.0.
- `Mine.kt` and `app/src/main/assets/mine.txt`: how the Advisor knows a question about the own answers, and its answer. The website uses the same words.
- `Lang.kt`: the languages. English and Hindi stand in the code. `languages/` has the texts of all languages, also for the website: line 12 of `pa.txt` is line 12 of `en.txt` in Punjabi. A test checks that no text is missing.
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

## Two repositories
The shared repository (anordinarylefty-sketch) and the copy that Vercel builds (Satyamyadav19125) have the same content. `.github/workflows/send-to-other.yml` sends each push to the other one, in both directions. It needs the secret `SYNC_KEY` in both. `.github/workflows/bring-from-other.yml` needs no key: in both repositories it looks for new work in the other one and brings it in. It is set to every 10 minutes, but GitHub often starts it hours later. Both only add and never overwrite or delete. To take a change back, make a new commit that reverts it; an older version never replaces a newer one.

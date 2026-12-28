# Padia Farmers

The Android app for rice farmers. Version 0.15. The farmer answers everything alone, so all texts are short and simple. The first page asks for the language; the button at the top of every page changes it.

Languages: Hindi, English, Punjabi, Bengali, Odia, Telugu, Tamil, Marathi, Gujarati, Kannada, Malayalam, Assamese, Urdu.

The home page has eight parts. Each part is submitted by itself and opens the next one.

1. **Registration**: mobile number, name, state, district, block, village and the current location. The location fills in all of them from the lists in the app, without internet, and the six nearest villages are offered with their distance; every answer can be changed.
2. **Pre-enrollment**: shows whether the field is eligible, including earlier AWD and other carbon projects. A field that gets only rain water stops at that question.
3. **KYC**, with two parts inside.
   - **Project KYC**: who answers, ID card, project information, acres in the project, consent, agreement and signature. Then the farmer gets the farm ID.
   - **Farmer and Farm KYC**: gender, age, bank account, land, the field drawn on a satellite map or walked around, land owner and land record (the usual names in India, the one of the state first, or an own name).
4. **Baseline survey**: crops of the last 5 years (a year, then a season, then crop, acres and variety; the next season opens by itself), last year (every season is asked by itself), coming year (nothing in it is compulsory). After the third part the home page opens.
5. **AWD training**: opens https://awd-training-tool.vercel.app/ (after part 3).
6. **End of season survey**: variety, dates, fertiliser and yield of the current paddy season, filled in after the harvest. The plan of the coming year is already there.
7. **Adviser**: answers questions about paddy and AWD, written or spoken. It is always open.
8. **Measurement** (after part 3), with two parts inside.
   - **How to fix the AWD pipe**: 30 cm long, the half with holes 15 cm in the soil, the other half 15 cm above it, the mud taken out. Then the farmer marks the place of the pipe on the map.
   - **Take a reading** (only after the pipe is fixed, as often as needed): farm ID, map with field, pipe and farmer, mud taken out, cm of the pipe above the ground, cm of water inside, photo of the scale, photo of the field and a note (both can be left out), location. The app shows how far the water is below or above the ground and whether it is time to give water. This follows the KoboToolbox form of the project; the code of the pipe is not asked, because each farm has one pipe here.

## Adviser
The answers to 20 questions are stored in the app in all 13 languages (`app/src/main/assets/adviser/`) and work without internet. `words.txt` has the words by which a question is recognised, in all languages. An agronomist has to check the answers before farmers use them.

Any other question can be answered by Claude, an AI, over `api/adviser.mjs` of the website. This is off until a key is set, see `web/README.md`. For the Android app, also write the address of the website into `ADVISER` in `app/build.gradle.kts`. Names, numbers and answers of the farmer are not sent.

The microphone uses the listening service of the phone. Some phones and some languages do not have it; then the farmer writes.

## Demo forms
The Demo button at the top of the home page opens up to 10 demo forms. They are filled in by hand, everything in them is open (only the pipe comes before the readings), and each one can be removed. They do not touch the answers of the farmer.

## Screenshots
The Android app blocks screenshots and screen recordings (`FLAG_SECURE`), and the list of open apps shows an empty page. Another phone can still photograph the screen.

The answers are kept under the mobile number. "Another farmer" closes them; whoever writes the same mobile number in part 1 sees them again.

## When a field is not eligible
The answers of the pre-enrollment are compared with the rice protocol of Isometric (Rice Methane Reduction v1.0) and Verra VM0051. A field is not eligible when it has only rain water, when no rice was grown on it in the last three years, when it was forest or wetland 10 years ago, when it is already in another carbon project, or when AWD is already done on it. Answers that are only unclear do not close the enrollment. The rules are in `ruledOut` in `Project.kt`.

## Fertilisers and varieties
Each crop shows only the fertilisers that are commonly given to it, after the Package of Practices of the Punjab Agricultural University (Kharif 2025, Rabi 2024-25). For each one the farmer writes the bags for one acre and the weight of a bag; the app shows the total. The lists are in `Project.kt` (`foods`, `varieties`) and have to be checked for other states.

## Voice
The app uses the voice of the phone. If the voice of a language is missing, the Hindi voice reads the text (not for English and Urdu). On the virtual phone the free program eSpeak NG is installed for this. Help speaks on every tap: it reads the questions of the opened page and the answers that can be chosen. If no voice is chosen in the settings of the phone, the app takes any voice that is installed. Help turns the media sound up to 80 percent if it is lower (not with earphones).

The training site is loaded in the background while the home page is open, so that step 5 opens at once.

## Build
Needs Java 17, the Android SDK 36, build tools 36.1.0, NDK 30.0.16248370 and CMake 4.4.5. Put the SDK path in `local.properties` as `sdk.dir=...`.

    ./gradlew testDebugUnitTest assembleRelease

The APK is then in `app/build/outputs/apk/release/`.

## Where things are
`app/src/main/java/earth/padiahorizon/farmer/`
- `Project.kt`: all questions, their checks and texts, the order of the parts, the eligibility rules and the farm ID
- `ProjectPages.kt`: the pages of the questions, the answers, the map, photos and signatures
- `Farmers.kt`: language, home page, training and the helper
- `Field.kt`: the measurement and the demo forms
- `Adviser.kt`: the adviser
- `MapView.kt`: the satellite map
- `Names.kt`: the name of the farmer in the letters of the chosen language
- `Places.kt` and `app/src/main/assets/villages/`: all villages of India with their position (Local Government Directory, the same lists as in Padia Field)
- `Lang.kt`: the languages. English and Hindi stand in the code, the others in `app/src/main/assets/lang/`: line 12 of `pa.txt` is line 12 of `en.txt` in Punjabi. A test checks that no text is missing.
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

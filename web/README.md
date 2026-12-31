# Padia Farmers, website

The farmer app as a website: the same eight steps, questions, rules, pictures and 13 languages as the Android app. Below 900 pixels it looks like the Android app. From 900 pixels on, the eight steps stand on the left and the questions beside them.

`build.mjs` copies its texts, villages and pictures into `web/site`, so both versions share them.

**On this computer:** open `Open website.bat`, address http://localhost:4100.

**Vercel:** import the repository and press Deploy. The settings are in `vercel.json`: build command `node web/build.mjs`, output folder `web/site`.

**Median:** enter the address from Vercel, and switch on the permissions for location, camera and microphone. A website cannot block screenshots by itself, so switch on the screenshot protection of Median too, if your plan has it. Switch the setting "Offline page" off, otherwise Median shows its own page without internet instead of the stored app.

**Adviser on the Padia Horizon server:** since 30 December the Adviser asks `padiahorizon.earth/advisor/ask` (`ADVISOR` in `app.js`). It answers from the rice book, in all 13 languages, never names a spray or its amount, and needs no key. A photo can be sent with a question; it is made small first and is not stored. A photo alone is never a diagnosis: in our tests about half of the first guesses were wrong. Without internet, or when the free questions of the day are used up, the 20 stored answers are used. The part below about `api/adviser.mjs` is the older way; it is kept but not used.

**Adviser with AI:** without a key the Adviser uses the 20 stored questions and answers. With a key it answers every question. On Vercel, add `ANTHROPIC_API_KEY` under Settings, Environment Variables, and deploy again. Set a spending limit in the Claude Console, because every question costs money. The model (Claude Opus 5.6) needs the 30-day data retention of Anthropic. On this computer: `npm install`, then

    ant auth login   # or set ANTHROPIC_API_KEY, ant CLI: https://platform.claude.com/docs/en/cli-sdks-libraries/cli/quickstart

and start with `ADVISER=on`. `npm run dev` works without all this.

**Without internet:** the first opening needs internet, until "Works offline" stands under the eight steps (about 5 MB once). After that all steps, languages, villages, photos, the signature and the map work without internet. Only the AWD training page, satellite pictures that were not opened before and the natural voices of Help need internet. A new version is loaded in the background and opens with the home page. On Android service workers work directly in Median. On iPhone, Median has to add "App-Bound Domains" (https://docs.median.co/docs/service-workers).

**Updates:** with internet the website looks for a new version when it opens, when it comes to the front, and every 10 minutes, and changes to it on the home page. The round arrow button on the home page does the same at once. The answers stay. The icon for the home screen is in `icon-*.png` and `app.webmanifest`: when it changes, count `?v=2` up in `index.html` and `app.webmanifest`. Android then changes a saved icon by itself after some time; on an iPhone the page must be saved on the home screen again.

**Tests:** `node --test web/test.mjs`

## Good to know
- The questions and rules stand twice: in `Project.kt` for Android and in `project.js` for the website. A change has to be made in both. A new sentence also needs its line in the language files.
- The answers and photos stay in the browser of each device, under the mobile number. There is no server yet, so they do not appear in the Android app or on another device.
- Refreshing keeps the open page, with the same farmer, the same height, the filters of the list of farmers and the conversation with the Adviser (`keepOpen` and `reopen` in `app.js`). This is kept in the tab only, until the tab is closed. Photos sent to the Adviser are not kept. A newly opened website starts on the home page.
- **Screenshots:** a browser does not let a website block them. The page is covered when the app goes to the background, when it loses the focus and when Print Screen is pressed. Only the Android app blocks them completely.
- Listening in the Adviser is done by the browser. Chrome and Edge can do it, Firefox cannot, and apps made with Median often cannot. The microphone of the keyboard always works.
- Hindi on a computer is spoken by our own voice (Supertonic 3), which runs inside the browser and is loaded once from padiahorizon.earth (124 MB). Phones and all other languages: Help speaks with a voice of the browser. A voice from the internet gets no names, numbers or answers. The browser part inside Android apps has no voice of its own, so Help shows only the text there.

| File | What is in it |
|---|---|
| `app.js`, `style.css` | the pages and the look |
| `project.js` | questions, rules, farm ID |
| `lang.js`, `names.js`, `words.json` | languages, names in every script, sentences only of the website |
| `places.js`, `map.js` | towns and villages near the farmer (Local Government Directory, and GeoNames, CC BY 4.0), satellite map |
| `adviser.js`, `../api/adviser.mjs` | search in the stored answers; answers of the AI |
| `mine.js`, `../app/src/main/assets/mine.txt` | questions about the farmer's own answers. They are answered in the browser and never sent anywhere |
| `store.js`, `sw.js` | answers and photos in the browser, opening without internet |

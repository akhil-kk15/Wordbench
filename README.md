<p align="center">
  <img src="docs/screenshots/icon.png" alt="Wordbench Icon" width="112" />
</p>

<h1 align="center">Wordbench</h1>

<p align="center">
  <strong>A fast, 100% offline English dictionary &amp; thesaurus for Android.</strong><br/>
  211,000+ words • Phonetic &amp; IPA pronunciations • Offline audio • Usage in a sentence • Word of the Day • Word games
</p>

<p align="center">
  <a href="https://github.com/akhil-kk15/Wordbench/releases/latest"><strong>⬇ Download Latest APK</strong></a>
  &nbsp;•&nbsp;
  <a href="#for-users">For Users</a>
  &nbsp;•&nbsp;
  <a href="#for-developers">For Developers</a>
</p>

---

# For Users

**Wordbench** is built for personal, distraction-free, completely offline reference on Android — no ads, no trackers, and no internet connection required after installing.

## Screenshots

<table>
  <tr>
    <td align="center"><strong>Home &amp; Word Cloud</strong></td>
    <td align="center"><strong>Pronunciation &amp; Usage</strong></td>
    <td align="center"><strong>Built-in Thesaurus</strong></td>
    <td align="center"><strong>Word Games</strong></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/home.png" alt="Wordbench Home Screen with 2D Word Cloud" width="210" /></td>
    <td><img src="docs/screenshots/entry.png" alt="Wordbench Definition, Pronunciation, and Usage in a Sentence" width="210" /></td>
    <td><img src="docs/screenshots/thesaurus.png" alt="Wordbench Built-in Thesaurus" width="210" /></td>
    <td><img src="docs/screenshots/games.png" alt="Wordbench Flashcards and Quiz" width="210" /></td>
  </tr>
</table>

## What's Inside

- **211,168 Offline Words &amp; 276,540 Definitions** — Covers modern vocabulary, everyday words, literary &amp; technical terms, prepositions, pronouns, conjunctions, and inflected forms (`went`, `running`, `children`, `studied`, `happiest`).
- **Clear Pronunciations** — Dictionary.com-style phonetic respellings with highlighted stress (e.g. `[ ih-FEM-er-uhl ]`), optional **IPA** (`/ɪˈfɛm.ər.əl/`), a built-in **Pronunciation Guide**, and **offline audio playback** at normal or slow speed (US &amp; UK accents).
- **Usage in a Sentence** — Collapsible **Usage in a Sentence** panel on every word with the target word highlighted and one-tap audio playback for each sentence.
- **Tap-to-Define** — Tap any word inside a definition, example quote, or usage sentence to jump straight to its explanation (can be toggled in Settings).
- **Instant Search &amp; Reverse Search** — Search by headword prefix/substring, or switch to **Reverse / By Meaning** to find words from their definitions.
- **Word of the Day** — Curated daily word, 30-day archive, home screen widget, and optional daily notification reminder.
- **Built-in Thesaurus** — Tap **Thesaurus** in the top bar anytime for clickable Synonyms, Antonyms, and Related/Derived forms.
- **Word Games &amp; Saved Words** — 3D flip **Flashcards**, 10-question **Vocabulary Quizzes**, bookmarks with mastery badges, and search history.
- **Material You Adaptive Icon** — Crisp **W | B** open-book icon that adapts to Android 13+ Material You dynamic wallpaper themes.

## How to Install on Android

Requires **Android 8.0 (API 26) or newer**.

1. Open the [**Releases page**](https://github.com/akhil-kk15/Wordbench/releases/latest) on your phone and download the latest `Wordbench-v*.apk`.
2. Open the downloaded `.apk` file from your notifications or **Files** app.
3. If prompted, enable **Install unknown apps** for your browser or file manager, then tap **Install**.

### Optional Tips
- **Add the Word of the Day Widget**: Long-press your Android home screen → **Widgets** → **Wordbench** → drag **Word of the Day** onto your screen.
- **Enable Daily Reminder**: Open **Settings** (bottom-right gear icon) → turn on **Daily notification** and pick your preferred time.
- **Material You Icon**: On Android 13+, enable **Themed icons** in Android's **Wallpaper &amp; style** settings.

---

# For Developers

## Tech Stack &amp; Architecture

| Layer | Implementation |
|---|---|
| **Language &amp; UI** | Kotlin, Jetpack Compose (Material 3), custom 2D word-cloud `Layout` (`WordCloudPacker`) |
| **Offline Lexicon DB** | Pre-built gzipped SQLite (`app/src/main/assets/dictionary.db.bin`) unpacked atomically to `dictionary.db` on first launch |
| **User Data DB** | Separate read-write SQLite (`user_data.db`) for bookmarks, mastery levels, and search history — unaffected by lexicon upgrades |
| **Audio &amp; Background** | Offline Android `TextToSpeech` (`PronunciationSpeaker`), `WorkManager` daily notifications, `AppWidgetProvider` |
| **Build** | Gradle 9.1, AGP 9.0, Kotlin 2.3, compileSdk / targetSdk 36, minSdk 26, R8 release minification |

## Prerequisites

- **JDK 21** (or Android Studio with its bundled JDK)
- **Android SDK** with `platforms;android-36`, `build-tools;36.0.0`, and `platform-tools`
- **Python 3.10+** *(only needed if you want to rebuild or customize the bundled dictionary database)*

## Clone &amp; Compile

1. **Clone the repository:**
   ```bash
   git clone https://github.com/akhil-kk15/Wordbench.git
   cd Wordbench
   ```

2. **Point Gradle to your Android SDK** by creating `local.properties` at the repo root (Android Studio generates this automatically):
   ```properties
   sdk.dir=/path/to/your/Android/Sdk
   ```

3. **Run unit tests and build the debug APK:**
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
   Output: `app/build/outputs/apk/debug/app-debug.apk`

4. **Build the R8-minified release APK:**
   ```bash
   ./gradlew assembleRelease
   ```
   Output: `app/build/outputs/apk/release/app-release-unsigned.apk`

5. **Align and sign a release APK** (example using `zipalign` + `apksigner` with your keystore):
   ```bash
   BUILD_TOOLS="$ANDROID_HOME/build-tools/36.0.0"
   "$BUILD_TOOLS/zipalign" -f -p 4 \
     app/build/outputs/apk/release/app-release-unsigned.apk \
     app/build/outputs/apk/release/Wordbench-aligned.apk

   "$BUILD_TOOLS/apksigner" sign \
     --ks /path/to/your.keystore \
     --out app/build/outputs/apk/release/Wordbench-release.apk \
     app/build/outputs/apk/release/Wordbench-aligned.apk

   "$BUILD_TOOLS/apksigner" verify app/build/outputs/apk/release/Wordbench-release.apk
   ```

## Deploy to an Android Phone

### Via USB + ADB
1. Enable **Developer options** (**Settings → About phone → tap Build number 7 times**) and turn on **USB debugging**.
2. Connect your phone via USB, accept the debugging prompt, and install:
   ```bash
   adb devices
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
   *(Use `-r` to upgrade in-place while keeping saved words and search history.)*

### Via Android Studio
1. Open the cloned `Wordbench` folder in **Android Studio**.
2. Select your connected Android device or AVD emulator.
3. Click **Run** (`Shift + F10`).

## How to Update or Customize the Offline Dictionary

The bundled lexicon (`app/src/main/assets/dictionary.db.bin`) is generated deterministically by [`scripts/build_dictionary_db.py`](scripts/build_dictionary_db.py), which downloads and merges:
1. **Open English WordNet 2024** — modern vocabulary, definitions, example sentences, synonyms, antonyms, and irregular forms
2. **Princeton WordNet 3.1** — sense frequency counts (`index.sense`) and morphology exception lists (`*.exc`)
3. **GNU GCIDE 0.54** — unabridged classic, literary, technical, and closed-class grammar entries
4. **CMU Pronouncing Dictionary** — ARPAbet phonemes converted into Dictionary.com-style phonetic respellings and IPA

### Rebuilding the Database

1. *(Optional)* Customize the script:
   - Add custom words or modern definitions in `MODERN_FUNCTION_WORDS`
   - Add custom phonetic/IPA overrides in `EXTRA_PRONS`
   - Add or reorder Word of the Day picks in `CURATED_WOTD_SEEDS`
2. Run the builder (downloads are cached in `scripts/.cache/`, which is gitignored):
   ```bash
   python3 scripts/build_dictionary_db.py
   ```
   This writes the newly compressed SQLite asset directly to `app/src/main/assets/dictionary.db.bin`.
3. **Bump `CURRENT_DB_VERSION`** in [`DictionaryDatabaseHelper.kt`](app/src/main/kotlin/com/personal/dictionary/data/DictionaryDatabaseHelper.kt):
   ```kotlin
   private const val CURRENT_DB_VERSION = 4 // increment by 1
   ```
   When users install the updated APK, Wordbench automatically unpacks the new `dictionary.db` cleanly without touching their saved words or history in `user_data.db`.
4. Re-run tests and build:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

## Data Sources &amp; Attribution

- **Open English WordNet (2024)** — Creative Commons Attribution 4.0 (CC BY 4.0)
- **Princeton WordNet 3.1** — WordNet License
- **GNU Collaborative International Dictionary of English (GCIDE 0.54)** — GNU GPL v3
- **CMU Pronouncing Dictionary** — Simplified BSD License

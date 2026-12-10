# Wordbench

An offline English dictionary and thesaurus app for Android with phonetic pronunciations, Word of the Day, vocabulary games, and a dark minimalist UI.

## Features

- **100% Offline Lexicon**: 147,476 headwords and 207,270 definitions bundled locally (Princeton WordNet 3.1 + CMU Pronouncing Dictionary).
- **Pronunciations**: Dictionary.com-style phonetic respellings (e.g. `[ ih-FEM-er-uhl ]`), optional IPA toggle, built-in pronunciation guide, and offline Text-to-Speech audio (normal & slow speed, US/UK accents).
- **Word of the Day**: Daily curated word, 30-day archive, home screen widget, and optional daily notification reminder.
- **Built-in Thesaurus**: Switch between Dictionary and Thesaurus from the top bar with clickable synonyms, antonyms, and related words.
- **Search & Reverse Search**: Fast prefix/substring lookup plus reverse search by definition.
- **Word Games & Saved List**: 3D flip flashcards, multiple-choice quizzes, bookmarks with mastery tracking, and search history.

---

## How to Compile

### Prerequisites

- **JDK 21** (or Android Studio with its bundled JDK)
- **Android SDK** (API 36 platform and Build-Tools 36.0.0)
- Set `sdk.dir` in `local.properties` at the repo root (Android Studio creates this automatically):
  ```properties
  sdk.dir=/path/to/your/Android/Sdk
  ```

### Build from the Command Line

1. Clone the repository:
   ```bash
   git clone https://github.com/akhil-kk15/Wordbench.git
   cd Wordbench
   ```

2. Run unit tests and build the debug APK:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
   Output APK:
   ```
   app/build/outputs/apk/debug/app-debug.apk
   ```

3. *(Optional)* Build a smaller minified release APK:
   ```bash
   ./gradlew assembleRelease
   ```
   Output APK:
   ```
   app/build/outputs/apk/release/app-release-unsigned.apk
   ```

*(Optional)* To regenerate the bundled offline dictionary asset (`app/src/main/assets/dictionary.db.bin`) from WordNet + CMUdict using Python 3:
```bash
python3 scripts/build_dictionary_db.py
```

---

## How to Deploy to an Android Phone

### Option 1: Install via USB with ADB (Recommended)

1. On your Android phone, enable **Developer Options**:
   - Go to **Settings → About phone** and tap **Build number** 7 times.
2. Enable **USB debugging**:
   - Go to **Settings → System → Developer options → USB debugging**.
3. Connect your phone to your computer with a USB cable and accept the **"Allow USB debugging?"** prompt on the phone.
4. Verify your device is detected and install the APK:
   ```bash
   adb devices
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

### Option 2: Install Directly on the Phone (No Cable / No ADB)

1. Copy `app/build/outputs/apk/debug/app-debug.apk` to your phone (via LocalSend, Google Drive, email, or USB file transfer).
2. Open the APK file using your phone's **Files** app.
3. If prompted, allow **Install unknown apps** for your file manager and tap **Install**.

### Option 3: Deploy from Android Studio

1. Open the cloned `Wordbench` folder in **Android Studio**.
2. Select your connected Android phone (or an emulator) in the top device dropdown.
3. Click **Run** (`Shift + F10`).

### Adding the Word of the Day Widget

After installing Wordbench, long-press your phone's home screen → tap **Widgets** → find **Wordbench** → drag **Word of the Day** onto your home screen.

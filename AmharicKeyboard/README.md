# Amharic Keyboard (phonetic)

Type English letters, get Ge'ez. `selam` -> ሰላም, `amarnya` -> አማርኛ.

## Build
1. Open this folder in Android Studio (Koala or newer). It creates the Gradle wrapper and syncs.
2. Run on a phone or emulator (minSdk 24).
3. In the app: Open keyboard settings -> enable "Amharic Phonetic" -> Choose keyboard -> try it.

## How typing works
- A consonant shows its 6th-order form: `s` -> ስ
- A vowel then picks the order: `e` ሰ, `u` ሱ, `i` ሲ, `a` ሳ, `E` ሴ, `o` ሶ
- Digraphs: `sh` ሽ, `ch` ች, `ts` ፅ, `zh` ዥ, `ny` ኝ, `kh` ኽ
- Capitals: `T` ጠ, `C` ጨ, `S` ጸ, `P` ጰ, `H` ሐ
- Vowel with no consonant before it: `a` አ, `e` እ, `u` ኡ, `i` ኢ, `o` ኦ, `E` ኤ, `A` ኣ
- `ie` gives the 5th order too: `bie` ቤ, and `ie` alone ኤ
- Labialized letters: consonant + `u` + `a`: `mua` ሟ, `gua` ጓ, `qua` ቋ
- `ss` ሠ, `hh` ኀ
- `'` ends the current syllable (`s'ha` gives ስሃ instead of ሻ)
- Punctuation keys: ፡ ። ፣

## Files
- `FidelEngine.kt` the composer (pure Kotlin, unit tested)
- `AmharicImeService.kt` the input method service
- `KeyboardView.kt` the keyboard drawn in code, with fidel hints on keys
- `SetupActivity.kt` enable and test screen
- `FidelEngineTest.kt` run with `./gradlew test`

## Panels (bottom row)
- `EN` types plain English letters. `አ` switches back.
- `ፊደል` opens a grid of every Ge'ez letter.
- `?123` opens English symbols, Ge'ez punctuation and all Ge'ez numerals (፩ to ፺, ፻, ፼).
- The key left of the number row switches 1 2 3 to ፩ ፪ ፫.

Typing follows the same method as the Microsoft Amharic IME and the Keyman Amharic keyboard.

## Behavior
- Backspace steps back one sound: ሰ becomes ስ, then nothing.
- Long press `EN` to switch to your next keyboard. Long press the space bar to open the keyboard picker.
- Password, email and web address fields open in English. Number fields open digits and symbols.
- Keys vibrate, light up when pressed, and show a popup of the letter.
- In landscape the keyboard is shorter and does not take over the screen.
- The 😀 key opens emoji in 9 groups (smileys, people, hearts and symbols, animals and nature, food, activities, travel, objects, flags), plus a Recent tab. Emoji this phone cannot draw are hidden.
- Emoji by word. In English mode a strip above the keys offers emoji for the word you are typing (type `love` and get ❤️ 😍 🥰). In the emoji panel, tap 🔍, type a word with the letter keys, and tap an emoji from the strip. Tap ✕ to go back.
- Updates: every GitHub build also publishes a release (build-N). The app checks once a day while you type and shows a notification when a newer build exists. Open the app and tap Download and install to update. The first time, Android asks you to allow this app to install apps.
- Fonts: open the app and pick a keyboard font from one list of 17: text fonts (phone default, Noto Sans and Noto Serif Ethiopic, Abyssinica SIL) and 11 display fonts (the WashRa family: Jiret, Zelan, Hiwua, Fantuwua, Yebse, WashRa, Wookianos, Tint, Yigezu Bisrat Gothic and Goffer). The fonts are bundled under the SIL Open Font License (see `assets/fonts/OFL-*.txt`).

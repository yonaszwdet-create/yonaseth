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
- `'` ends the current syllable (`s'ha` gives ስሃ instead of ሻ)
- Punctuation keys: ፡ ። ፣

## Files
- `FidelEngine.kt` the composer (pure Kotlin, unit tested)
- `AmharicImeService.kt` the input method service
- `KeyboardView.kt` the keyboard drawn in code, with fidel hints on keys
- `SetupActivity.kt` enable and test screen
- `FidelEngineTest.kt` run with `./gradlew test`

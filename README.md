# Indian Medical Database

An offline Android app for looking up Indian medicines and prices.

- **Medicine database:** 248,218 medicines with uses, side effects, substitutes, action class, and therapeutic class.
- **Price list:** 256,645 Indian medicine listings with MRP, pack size, manufacturer, and chemical composition.
- **Works offline:** All data is bundled inside the app for instant offline access.

> **Disclaimer:** For reference and educational purposes only. This app is not medical advice, diagnosis, or treatment. Always consult a qualified medical doctor or pharmacist. Prices are indicative and may be subject to revision.

## Requirements

- JDK 17 or JDK 21
- Android SDK with platform 36
- Gradle wrapper included (Gradle 8.13)

Minimum Android version: 8.0 (API 26). Target: Android 16 (API 36).

## Build

```bash
./gradlew testDebugUnitTest   # run all 40 unit tests
./gradlew assembleDebug       # debug APK -> app/build/outputs/apk/debug/
```

### Release Build

Create `keystore.properties` in the project root (git-ignored):

```properties
KEYSTORE_PATH=drgenz-upload.jks
KEYSTORE_PASSWORD=...
KEY_ALIAS=...
KEY_PASSWORD=...
```

or export the same variables in the environment, then run:

```bash
./gradlew assembleRelease
./gradlew bundleRelease
```

An optional 180-day tester build is available with `-PtesterTrial=true`.

## Project Layout

```
app/src/main/java/com/drgenz/   App code (MainActivity, MedCard, PriceCatalog, MedicineCatalog, MedList, ...)
app/src/main/assets/
  medicine_catalog/             Encrypted, gzip-compressed shards (a.dgm ... z.dgm)
  medicine_prices/              prices_<letter>.tsv + ingredients.txt
  THIRD_PARTY_LICENSES/         Apache-2.0 text for the source data
app/src/test/java/com/drgenz/   JUnit unit tests (MedCardTest, MedConditionTest, MedListTest, MedOrderTest)
```

### Price File Format

One listing per line, 7 tab-separated columns:
`key` (lower-case name), `name`, `MRP` (rupees), `pack`, `prescription flag` (0/1), `manufacturer`, `composition`.
Files are streamed line-by-line for minimal RAM usage.

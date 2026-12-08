# Caller Insight (Android)

An Android utility for Pakistan phone numbers. It validates number formats, keeps a short local lookup history, manages a personal blocklist and can optionally screen incoming calls so that only numbers you blocked are rejected. **The app has no internet permission, so your data never leaves the phone.**

## Features

- **Pakistan number validation** for `+92`, `0092` and `0`-prefixed formats (for example `+92 300 1234567`, `0300-1234567`), normalized to one stored form (`+923001234567`) with clear error messages for invalid or foreign numbers
- **Recent lookups**: the last 20 numbers, stored locally
- **Local caller names** taken only from entries saved on the device. No remote caller-ID service is used
- **Blocklist**: add, search, remove and clear numbers, with optional labels and a limit of 500 entries
- **Optional call screening** using `CallScreeningService` and `RoleManager`. Calls are allowed by default. A call is rejected only if it is incoming, has a usable number, you turned blocking on, and the number is on your blocklist. Rejected calls remain in the call log
- **Caller details** screen to block or unblock, copy the number or open the dialer
- **Settings** with light, dark or system theme and the blocking switch

## Architecture

```
app/src/main/java/com/example/callerinsight/
 ├── ui/        MainActivity, Blocklist, CallerDetails, Settings screens + adapter
 ├── domain/    ScreeningPolicy, BlocklistFilter, CallerInfo (pure Kotlin logic)
 ├── data/      Blocklist and LookupHistory repositories, KeyValueStore abstraction
 ├── service/   CallerScreeningService
 └── util/      PakistanPhoneNumber parser, call-screening role helper
```

- The screening decision lives in a pure `ScreeningPolicy` function, so every rule can be unit tested without a device.
- Storage goes through a small `KeyValueStore` interface backed by SharedPreferences, which lets repositories be tested with an in-memory fake.

## Tests

Unit tests cover the number parser, blocklist and history repositories, blocklist filtering, caller lookup and the screening policy (`app/src/test`). Run them with:

```bash
./gradlew test
```

## Tech Stack

| Area | Technology |
|------|------------|
| Language | Kotlin |
| UI | XML, ViewBinding, Material Components, RecyclerView |
| Storage | SharedPreferences |
| Platform APIs | CallScreeningService, RoleManager |
| Testing | JUnit |
| SDK | minSdk 24, targetSdk 37 |

## Permissions and privacy

No internet permission. The call screening service is protected so that only the Android system can bind to it, and it works only after you enable blocking and grant the call screening role. Lookup history, blocklist and settings are stored on the device only.

## Getting Started

1. Clone the repo and open it in **Android Studio**.
2. Run on a device or emulator.
3. To test blocking, open Settings, turn blocking on and grant the call screening role. Call screening needs a real device with a SIM or a call source.

## Project status

Completed. See `ENGINEERING_REPORT.md` for engineering notes.

## Author

**Muhammad Umar** – Android Developer
[LinkedIn](https://linkedin.com/in/muhammad-umar-009048267) · umarajmal162@gmail.com

# Caller Insight: engineering report

This report covers the Phase 1 audit, the implementation work in this round, and what has and has not been verified.

**Read section 2 first.** The project has not been compiled or tested in this environment, so none of the new code is confirmed to build.

---

## 1. Summary

**Built this round**

- **Home:** redesigned on colour tokens. The hardcoded hex colours and the overclaiming copy from the previous redesign are removed.
- **Settings:** theme choice (System, Light, Dark) saved and applied at app start. Call-blocking switch, which is off by default and disabled until the call screening role is held. Clear lookup history, clear blocklist (both with confirmation). Privacy text and version.
- **Blocklist:** add (with validation), remove, search by number or name, clear all. Limit of 500 numbers. Connected to call screening.
- **Caller details:** shows the number, the name (only if saved on this phone), the source of that information, and blocking status. Block or unblock, open the dialer, copy the number.
- **Call screening service:** allows every call by default. Rejects a call only when blocking is on and the number is on the blocklist. Rejected calls stay in the call log.
- **Navigation:** Settings, Blocklist and Caller details are separate screens with parent navigation back to Home.

**Not built (deferred, reasons in section 4)**

Room, DataStore, MVVM/ViewModels, Fragments, incoming-call screen and notification, contacts access, remote caller-identification provider, full international phone parsing, performance profiling.

**Not verified**

Gradle build, JUnit test execution, behaviour on a device, performance timings.

---

## 2. Build and test status

### What was not done

- **Gradle was not run.** The sandbox has no Android SDK, and Google Maven and Maven Central return HTTP 403. No compile has been performed on the new code.
- **Unit tests were not run.** 16 new JUnit tests were written. The 19 existing tests are unchanged.
- **The only build artifact** is the debug APK from 12:25 in your upload. It predates this round's changes.
- **Per-phase build and test** (required by the brief) could not be done for the same reason.

### What was checked instead

| Check | Result |
|---|---|
| Static checks (`static_checks.py`): XML well-formedness, every `@string`, `@color`, `@dimen`, `@drawable`, `@style`, `@layout` and `R.*` reference resolves, binding IDs match each layout, imports of project symbols are declared, no hardcoded colours or text in layouts, token parity between light and dark | 0 failures |
| WCAG contrast of 20 text and background pairs in both themes | All pass. Text pairs need 4.5:1 and the lowest is 5.15:1 (light, primary text on surface). Input outlines need 3:1 under WCAG 1.4.11 and the lowest is 3.15:1 (dark, outline on card) |
| Checker self-test: four defects seeded into a copy (missing string, bad dimen, binding ID typo, hardcoded hex) | 4 of 4 caught |
| Logic mirror (`logic_mirror.py`): Python transcription of `ScreeningPolicy`, `BlocklistFilter` and `CallerRepository`, asserting the scenarios of the 16 new JUnit tests | 19 checks pass. This checks the expected values, not the Kotlin code |

The checker scripts are in the session scratchpad and are not part of the project.

---

## 3. Files changed

**New Kotlin**
- `CallerInsightApp.kt`: applies the saved theme before any screen is created.
- `data/AppPreferences.kt`: theme mode and blocking switch, both stored on the device.
- `data/CallerLookupSources.kt`: local source (names saved on the device), disabled remote source, and `defaultCallerRepository`.
- `domain/ScreeningPolicy.kt`: the blocking decision, separated from Android so it can be tested.
- `domain/BlocklistFilter.kt`: search over the blocklist.
- `domain/CallerInfo.kt`: caller information model, source labels, and the repository that asks sources in order.
- `util/PhoneErrorMessages.kt`: one wording for phone-number errors, shared by Home and the blocklist.
- `ui/BlocklistActivity.kt`, `ui/BlocklistAdapter.kt`, `ui/SettingsActivity.kt`, `ui/CallerDetailsActivity.kt`.

**Rewritten Kotlin**
- `MainActivity.kt`: Settings and Blocklist entry points, details after a search, shared error messages.
- `service/CallerScreeningService.kt`: decision via `ScreeningPolicy`, reads the blocklist only when blocking is on, allows the call if anything fails.

**Unchanged Kotlin**
`BlocklistRepository`, `LookupHistoryRepository`, `KeyValueStore`, `SharedPrefsKeyValueStore`, `StoredNumber`, `PakistanPhoneNumber`, `CallScreeningRole`.

**Resources**
- Layouts: `activity_main` (rewritten), `activity_blocklist`, `activity_settings`, `activity_caller_details`, `item_blocked_number`, `dialog_add_blocked_number` (new). `item_recent_lookup` unchanged.
- Values: `strings.xml` (full rewrite), `dimens.xml` (full rewrite), `colors_home_additions.xml` in both themes (rewritten), `styles.xml` (one style added, one literal size replaced with a dimen).
- Drawables: `bg_home_hero`, `bg_home_eyebrow`, `bg_home_hero_orb` (rewritten on tokens), `ic_add` (new), `bg_home_header_badge` (deleted, unused).

**Build and manifest**
- `AndroidManifest.xml`: application class, three activities with parent navigation, no INTERNET permission.
- `gradle/libs.versions.toml`: RecyclerView 1.2.1 declared explicitly. `app/build.gradle.kts`: RecyclerView dependency added. Nothing else changed.

**Tests (new)**
- `domain/ScreeningPolicyTest.kt` (5 tests), `domain/BlocklistFilterTest.kt` (6), `domain/CallerRepositoryTest.kt` (5).

---

## 4. Phase 1 audit findings and deferred work

**Existing functionality (before this round)**
Number validation for Pakistan numbers (+92, 0092, 0-prefix). Recent lookups (up to 20, stored on the device). Call screening card whose status is read from the system role every time. A call screening service that allowed every call.

**Incomplete**
Lookup returned only a "valid number" message and no caller information. The service did no blocking. Theme could not be chosen. The previous Home redesign had hardcoded colours and claims the app cannot support. The "details" action did not exist.

**Missing screens**
Settings, Blocklist and Caller details were missing and are now built. An incoming-call screen is not built (see deferred list).

**Architecture weaknesses**
`MainActivity` holds validation, storage and role handling together. Storage is synchronous on the main thread. Nothing holds state across rotation. The screening service reads the blocklist synchronously on each call.

**Performance**
Not measured (no device). The screening path reads two preference values and, only when blocking is on, the whole blocklist (up to 500 rows) per call.

**UI and UX**
Home headline and badge overclaimed. Hero colours were hardcoded. No theme choice, no data-clearing, no blocklist screen.

**Permissions and framework limits**
Call screening needs Android 10 (API 29) and the user must grant the role. No notification permission is requested. No INTERNET permission. Contacts access is not requested.

**Testing gaps**
No tests existed for screening, filtering or caller sources. No UI tests. The Kotlin tests have never run in this environment.

**Deferred, with reasons**
- **Room:** SharedPreferences is adequate for 20 history rows and 500 blocklist rows. A Room version could not be verified without a build.
- **DataStore:** not needed at this size.
- **MVVM / ViewModels:** factory APIs could not be compile-checked. Revisit once the build runs.
- **Fragments and bottom navigation:** separate activities are sufficient for this app.
- **Incoming-call screen and notifications:** needs a notification channel, a permission decision and UI design, all of which need a device to test.
- **Contacts:** not requested by the brief and needs a permission.
- **Remote caller-identification provider:** none is configured, and no API, key or response model was invented. A real provider must be asynchronous and must never run on the screening path.
- **Full international parsing (libphonenumber):** the app is Pakistan-only for now.
- **Profiling:** needs a device.
- **WhatsApp identification:** not promised and not implemented.

---

## 5. Brief constraints, one by one

| Constraint | How it was handled |
|---|---|
| Never silently block | Rejected calls are kept in the call log. No notification is posted yet (see 6.1). |
| Default to allowing calls | Blocking is off by default. The switch is disabled until the role is held. |
| No invented data, APIs or identities | No network code, no INTERNET permission. The only name source is one the user typed. |
| Keep credentials out of source | No credentials exist. |
| No phone numbers in production logs | The only log line records the exception class name. |
| Never show protection as active without the role | Status is read from `RoleManager` on every resume. |
| No fake statistics | None shown. The blocklist count is the real saved count. |
| No promise of WhatsApp identification | Not claimed anywhere in the app. |
| Generated folders are not source | `build`, `.gradle`, `.idea`, `local.properties` excluded from the package. |

---

## 6. Known issues and limitations

1. **Blocked calls produce no notification.** A rejected call is recorded in the call log, but the app does not alert the user. This should be added before release.
2. **Blocking applies only to Pakistan (+92) numbers.** Other numbers are never blocked.
3. **The screening path reads SharedPreferences synchronously.** The first read after the app starts loads the file on the calling thread, and each call parses the full blocklist. This is acceptable at the current size but needs a cache before wider use. It has not been measured.
4. **The add-number dialog does not survive rotation.** Typed text is lost.
5. **Clearing the blocklist also removes saved names,** because names live on blocklist entries.
6. **Four source labels are defined but never produced:** Verified, Remotely identified, Unverified, Hidden number. Only "Saved on this phone" and "No information" appear today.
7. **"Open dialer" only opens the dialer.** It does not place the call.
8. **Material APIs used in the new layouts have not been checked by a compiler:** `MaterialSwitch`, `ExtendedFloatingActionButton` with `app:icon`, `MaterialButtonToggleGroup` attributes, `MaterialToolbar` with `setSupportActionBar`. The first build may flag these.
9. **Launcher template icons** still contain hex colours. They are template artwork, not app UI, and were left unchanged.
10. **Vector icons** use `#FF000000` as a neutral base. The theme tint overrides it.
11. **TalkBack, font scaling and small-screen layouts** have not been tested on a device.

---

## 7. Next steps

1. **Build.** In Android Studio, sync the project, then run `./gradlew :app:testDebugUnitTest` and `./gradlew :app:assembleDebug`. Send any errors, with the first 30 lines of each.
2. **Test on a phone (Android 10 or newer):**
   - Home renders correctly in light and dark mode.
   - Changing the theme in Settings persists after the app is closed and reopened.
   - Grant the call screening role. Home shows "On".
   - Add a number to the blocklist, turn blocking on, and call from a second phone. Expect rejection and a call-log entry.
   - Turn blocking off and call again. Expect the call to ring.
   - Without the role, Home shows "Off", Settings disables the blocking switch, and no manage button appears on Home.
3. **Carried over from earlier work:** confirm the Status Saver `StatusAdapter` fix on a device. Confirm the ticket items (marked ⚠️) with MALİK TRAVEL SL and Turkish Airlines.

# AGENT_PROGRESS — CourtPulse refactor (read this after any compact)

Last update: 2026-12-13. Working dir: `/home/aboarab/AndroidStudioProjects/CourtPulse` (Linux).
Repo: `https://github.com/mahmoudaboarrab/CourtPulse.git`, branch `main`.

## Build / test command (approved)

```
JAVA_HOME=/opt/android-studio/jbr ./gradlew assembleDebug testDebugUnitTest --console=plain -q -Dorg.gradle.java.installations.paths=/opt/android-studio/jbr 2>&1 | grep -v '^w: ' | tail -60
```

- Run from the project dir (no `cd`). The default JDK (java-25) fails with `JAVA_COMPILER` capability error; always use the JBR.
- Empty output = success. Test results: `app/build/test-results/testDebugUnitTest/TEST-*.xml`.
- Some read-only bash commands (`ls`, chained greps) get auto-denied; prefer the Read tool.

## Work rules given by the user (keep them)

- Stack: Kotlin, Jetpack Compose (Material3), Room 2.8.5 + KSP, Hilt. No networking yet; data comes from `Fake*` repositories.
- Backend (colleague, Laravel) prefix `api/v1`.
- Implement phase by phase; build + tests after each phase; **commit after each successful phase**.
- **No push before Phase 7.** Never `git push --force`. If push is rejected or needs login: stop and tell the user.
- If build or tests fail: do not push, explain why.
- The repo may be public: no passwords / API keys / secrets in commits.
- If the local branch is behind or conflicts with origin/main: stop and tell the user.
- Check `git status` before commits; if files that exist on GitHub show as deleted, or huge diffs suggest an older copy: stop and ask.
- `.gitignore` excludes: build/, app/build/, .gradle/, .kotlin/, .idea/, local.properties, *.apk, *.aab, *.jks, *.keystore, *.zip, app/google-services.json.
- `legacy_ui/` is old: do not use or modify it.
- **Do NOT guess JSON field names.** Ask for backend code or sample responses; keep Fake as the default until then.
- Keep the design, RTL, Arabic + English strings. Don't rewrite unrelated code. Add / update tests.
- Write a README: local-only features, wired features, pending features.
- Final: an honest report of what was done, what is incomplete, and what is untested.
- Chat replies to the user: Arabic.

### Backend routes that exist (`api/v1`)

- `POST auth/register`, `auth/login`, `auth/logout`; `GET auth/me`
- `GET fields`, `fields/{id}`, `fields/{id}/slots`
- `GET bookings`, `bookings/{id}`; `POST bookings`, `bookings/{id}/cancel`
- `GET owner/bookings`, `owner/earnings`
- `GET`/`POST owner/fields`; `GET`/`PUT`/`PATCH`/`DELETE owner/fields/{id}`
- `POST owner/fields/{field}/photos`; `DELETE owner/fields/{field}/photos/{photo}`; `PATCH owner/fields/{field}/photos/{photo}/cover`

## Phases

| # | Phase | Status | Commit |
|---|---|---|---|
| 0 | Git snapshot | DONE | `630d5ba chore: snapshot before changes` |
| 1 | Remove Google sign-in + application/admin flow, Room migration | DONE | `0f2b256` |
| 2 | Multiple courts per owner | DONE | `078c301` |
| 4 | Earnings in owner stats | DONE | `01f28e9` |
| 5 | OTP gateway (Local default + Remote stub) | DONE | `feat: OTP gateway (local default, remote stub)` |
| 3 | Local-only features merged with server data | **POSTPONED until the user sends backend JSON samples** | — |
| 6 | Retrofit/OkHttp, BuildConfig base URL, secure token, Remote repos behind flag | **POSTPONED until JSON samples** | — |
| 7 | Final build/tests, review status/diff, commit `feat: multi-field, earnings, OTP gateway, API setup`, `git push origin main` | TODO | — |
| M | MediaStore shared files (receipts in Download, editable data file in Documents) | DONE (build + tests green) | `feat: shared-storage receipts and editable data file (MediaStore)` |

### Phase 1 (DONE, `0f2b256`)

- Google sign-in removed everywhere (UI, AuthEngine, repos, `GoogleAccount` model, strings, test, `ic_google.xml`).
- "سجّل ملعبك" application + admin approval removed (models, repos, DAO, entity, DevTools admin section, strings).
- Room v5: `MIGRATION_4_5` renames `owner_applications` -> `archived_owner_applications` (no data loss). Migrations are in `AppDatabase.MIGRATIONS`, added in `di/Modules.kt`.
- `OwnerRepository.addCourt(form, cancelPlayerBookings = false)` adds a live court directly; `upcomingPlayerBookingsCount()`.
- Owner promotion rule = ONE pure function `domain/OwnerPromotion.kt` (`OwnerPromotion.decide`), applied by `FakeOwnerRepository.checkOwnerPromotion` / `promoteToOwnerIfNeeded`:
  - banned (`bannedUntil > now`) -> `ErrorCode.BANNED_CANNOT_ADD_COURT` (clear message `err_banned_add_court`); **ban is never lifted**;
  - player with upcoming bookings and not confirmed -> `CONFIRM_CANCEL_PLAYER_BOOKINGS`; `AddCourtViewModel` shows a confirm dialog with the count and resubmits with `true`;
  - rule re-checked inside the transaction.
- Strings cleaned; `apply_submit` = "إضافة الملعب" / "Add court", `apply_submitted` = "تم إضافة ملعبك وبقى متاح للحجز".
- Tests: `OwnerPromotionTest` (9).

### Phase 2 (DONE, `078c301`)

- `OwnerRepository`: `observeMyCourts()`, `observeMyCourt(courtId)`, `deleteCourt`, `addPhotos`, `removePhoto`, `setCoverPhoto`; `updateCourt` no longer takes photos (`CourtEdit` has no photos).
- Room v6: `MIGRATION_5_6` adds `courts.deletedAt` (soft delete). Deleted courts hidden from players, favorites and owner list; booking a deleted court -> NOT_FOUND.
- Pure rules `domain/CourtRules.kt`: delete blocked by CONFIRMED bookings not ended yet (`COURT_HAS_UPCOMING_BOOKINGS`); photos 3..5 (`PHOTOS_LIMIT`); cover = first photo.
- UI: owner dashboard court picker (chips) + "إضافة ملعب تاني"; routes `OwnerBookingsRoute/ManageSlotsRoute/EditCourtRoute(courtId)`; Edit screen: photos saved one by one + set cover + delete with confirm dialog. `AddCourtRoute` is in both graphs; after adding, the dashboard selects the new court (`OwnerDashboardViewModel.KEY_COURT`).
- `updatePhone` syncs all owned courts; DevTools `nextBooking` looks across all owned courts.
- Tab label: "ملاعبي" / "My courts".
- Tests: `CourtRulesTest` (11).

### Phase 3 (POSTPONED)

Local-only features: favorites, profile photo, reminder, rating, slot/day locks, "أنا موجود", payment/attendance confirmation, no-show report, objection, owner reply, warnings/bans. They already live in Room. Missing: keying by backend IDs and merging with server data; a server refresh must never wipe local state; timing rules must not change. Needs backend JSON samples.

### Phase 4 (earnings)

"إجمالي الأرباح" in EGP inside owner stats next to total bookings and attendance. Value = sum of prices of ATTENDED bookings for the selected court. No separate screen, no call to `owner/earnings`.

DONE:
- `OwnerStats.earnings: Int = 0` (EGP). Pure rule `domain/Earnings.kt` -> `Earnings.attendedTotal(List<status to price>)`: ATTENDED only, each booking's own price, negative price = 0.
- `FakeOwnerRepository.observeStats` fills it per selected court.
- Dashboard: full-width stat card "إجمالي الأرباح" / "Total earnings" (`owner_stat_earnings`, icon Payments, value via `priceLabel` = `price_egp`) right under total + attended. `StatCard` now takes a String value.
- Tests: `EarningsTest` (6), all green.

### Phase 5 (OTP gateway)

Keep sign-up email verification and forgot-password behaviour. One `OtpGateway` interface (send, resend, verify, change email, set new password) with Local (default) and Remote. Remote uses a single route with an `"action"` field; route + request/response models in ONE file marked TODO. Switching = one flag + that file. **No network libraries, no guessed field names** (request shape is temporary with TODO).

DONE:
- `data/auth/OtpGateway.kt`: interface `OtpGateway` (send, resend, verify, changeEmail, setNewPassword, resendRemainingMs, peekCode).
  - `LocalOtpGateway(OtpManager, EmailSender)` = the old behaviour, unchanged (Room codes, 10 min, 60 s cooldown, 5 attempts, logcat mail).
  - `RemoteOtpGateway(OtpTransport)`: every op = one POST to `OtpApi.ROUTE` with an `OtpAction`; server error -> same `ErrorCode`; peek = null, cooldown = 0.
- `data/auth/OtpApi.kt` = THE TODO file: route placeholder `auth/otp`, `OtpAction` values, `OtpRequest`/`OtpResponse` (Kotlin names only, NOT JSON keys; toString masks code + new password), `OtpTransport`, `NotConnectedOtpTransport` (always NETWORK). No network library added.
- Flag: `AppModule.USE_REMOTE_OTP = false` in `di/Modules.kt` (provides `OtpGateway`).
- `AuthEngine(users, otp: OtpGateway, now, ...)`: all OTP calls go through the gateway; "keep a still-valid code" logic unchanged (uses `peekCode` + `resendRemainingMs`). Forgot password: password rules first, then `setNewPassword` (code), then the hash is stored locally.
- Tests: `AuthEngineTest` (13, unchanged behaviour), `LocalOtpGatewayTest` (6), `RemoteOtpGatewayTest` (6), all green.
- To go live: backend sends the OTP route + JSON samples -> replace `OtpApi.kt` only, add the HTTP `OtpTransport` (Phase 6), flip the flag.
- Note: the parameter for the new password is named `fresh` (as in AuthEngine).

### Phase 6 (POSTPONED)

Retrofit + OkHttp, base URL in BuildConfig, secure token storage, unified errors, loading/error states, Remote repos behind a Fake/Remote flag (Fake default). Needs JSON samples.

### Phase 7

Build + tests pass; review `git status` and `git diff --stat`; no secrets; commit `feat: multi-field, earnings, OTP gateway, API setup`; `git push origin main` (no force).
**Note:** the push URL is `git@github-old:mahmoudaboarrab/CourtPulse.git` (SSH alias, differs from the fetch URL) — tell the user before pushing.

### Phase M — MediaStore shared files (after Phase 5 push `79b187e`)

Decisions (user delegated them): images = booking receipt PNGs in `Download/CourtPulse/CourtPulse_<code>.png`; data file = `Documents/CourtPulse/courtpulse_data.json` (language + favoriteCourtIds only). Edits import SAFE fields only; a bad edit changes nothing (rebuild button). After reinstall: optional one-time system picker (OpenDocument) to re-link the old file.

Files: `domain/SharedFiles.kt` (TrackedFile, FileStateChecker), `domain/UserDataFile.kt` (UserDataCodec, ImportPlan), `domain/FileHints.kt` (hint steps + events), `data/storage/SharedStorage.kt` (AndroidSharedStorage: MediaStore Downloads API 29+, Files->Documents API 30+, legacy File API 26-29 for data / 26-28 images, IS_PENDING insert+cleanup), `data/storage/ReceiptRenderer.kt` (Canvas PNG), `data/storage/SharedFilesRepository.kt` (check on start/resume, import, debounced auto-sync, internal index `filesDir/shared_files_index.json` rebuilt via findOwn after Clear data), `ui/player/DeviceFiles.kt` (screen + VM). Wiring: `BackendModule` binds SharedStorage; manifest WRITE_EXTERNAL_STORAGE maxSdk 29 + requestLegacyExternalStorage; `MainActivity.onResume` -> `refreshInBackground()`; `DeviceFilesRoute` + Profile row "ملفاتي على الجهاز"; "احفظ صورة الإيصال" on booking success. Strings EN/AR (`files_*`, `receipt_*`, `success_save_receipt`, `profile_device_files`).

Tests: `FileStateCheckerTest` (8), `UserDataCodecTest` (9), `FileHintsTest` (6), all green. Committed, NOT pushed.

## Not tested yet

- Phase M: builds and pure tests pass, but no device test of: Clear data (index rebuilt via findOwn + favourites restored from the file), uninstall/reinstall (+ picking the old file), manual delete / rename / valid and invalid JSON edits, killed-mid-save IS_PENDING cleanup, API 26-29 legacy path + permission, Android 14 behaviour. No instrumented MediaStore test (no androidTest dir, no device).

- No manual UI test on a device/emulator for: add-court confirm dialog, banned message, court picker, delete, cover, return to new court.
- Migrations 4->5 and 5->6 not run on a database with old data (schemas 5.json / 6.json are generated and committed).
- Repository behaviour on Room (Fake repos) has no tests: only pure rules are unit-tested (no Robolectric / Room tests in the project).
- A player opening an old booking of a deleted court sees its details; booking it fails with NOT_FOUND.
- Earnings card not checked visually on a device (RTL layout / long numbers).
- `RemoteOtpGateway` never talked to a real server (no transport, no backend OTP route yet); only tested with a fake transport. With `USE_REMOTE_OTP = true` today every OTP call fails with NETWORK.
- Sign-up / forgot-password flows after the OtpGateway refactor not re-run by hand on a device (covered by AuthEngineTest only).

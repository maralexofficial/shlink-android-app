# LinkPilot improvements — detail screen, feedback, font size, copy, QR, wizard fix

Implemented on top of HEAD `c38560a` (2026-12-01, v0.1.0). Nothing in the
Shlink API layer, authentication, Keystore credential storage or network code
was changed.

## What changed

### Phase 1 — Details as a screen (not a modal)

- `AppDestination` is now a sealed interface; `ShortUrlDetail(shortCode, domain)`
  is a real destination with parameters. The old detail `LinkPilotAlertDialog`
  (`state.selected`, max 540 dp) in `ShortUrlsScreen` is gone.
- New `ShortUrlDetailScreen`: full-screen detail with back button, short link,
  destination, visits (total + human/bot split), tags and metadata, edit and
  delete. Delete is a single confirmation dialog over the screen — never a
  dialog over another dialog (the old stacking bug from the screenshots).
- Dates are formatted (`dd.MM.yyyy HH:mm`, local time) via
  `ShortUrlDateFormatter` instead of the raw ISO string
  (`2026-12-09T15:56:25+00:00`). Unparseable values fall back to the raw string.
- Edit still opens the existing editor dialog; the shell hands the item from
  the detail screen back to the list (`pendingEdit`).
- `ShortUrlsViewModel.open()` / `closeDetails()` / `state.selected` are now
  unused by the UI and are left in place deliberately — removing them is a
  separate cleanup (the `DETAIL_FAILED` error branch becomes unreachable then).

### Phase 2 — Feedback system

- One `SnackbarHost` in `MainNavigationShell`, fed by
  `ShortUrlsViewModel.feedbackEvents` (`SharedFlow<AppFeedback>`, locale keys
  only — no hardcoded strings in the ViewModel) and by the `showFeedback()`
  lambda passed to Settings / list / detail screens.
- Confirmations: language, theme, font size, copy (short/long URL), share,
  create, update, delete. Failures: save/delete failed (error flag carried).
- Global dismissible `AlertBanner` (new `AlertBanner`/`AlertKind` in
  `LinkPilotComponents`, reusing the `StatusBanner` styling) above the app
  content, mirroring the current short-URL error. The inline error Card in
  `ShortUrlsScreen` stays — it is still the retry location.

### Phase 3 — Font sizes + copy

- `STANDARD` is now slightly more compact than stock Material 3:
  headlineLarge 32→28 sp, headlineMedium 28→24 sp, headlineSmall 24→20 sp,
  titleLarge 22→18 sp, bodyLarge 16→15 sp. Everything else stays stock.
- New persisted setting `FontSize` (Kompakt / Standard / Groß, factors
  0.88 / 1.0 / 1.12, headlineLarge capped at 32 sp) in Settings → Appearance,
  stored in DataStore as `font_size`, following the `ThemeMode`/`AppLanguage`
  pattern. `FontSize` lives in the `:core:designsystem` module (same package
  `xyz.maralex.linkpilot`) because `LinkPilotTheme` needs the type and the
  module dependency runs app → designsystem.
- Copy buttons (`ClipboardManager`, no permission needed): icon button next
  to the short URL in card and list rows, text buttons in the detail screen
  for short URL and destination, each with a snackbar confirmation.

### Phase 4 — QR code

- Local QR generation with ZXing `core:3.5.4` (`QrCodeGenerator`, error
  correction M, white background, quiet zone). No server QR call — Shlink
  removed its server-side QR endpoint in Shlink 5.0.
- QR is shown on the detail screen (generated once per short URL via
  `remember`), tap enlarges it; share opens the system share sheet
  (`ACTION_SEND`, `text/plain`).

### Phase 5 — Create-wizard layout fix

- Root cause: the wizard passed its buttons through `LinkPilotAlertDialog`'s
  `confirmButton` / `dismissButton` slots, and Material 3 lays those out in
  its own `FlowRow` — so Cancel wrapped onto its own row (Alex's screenshot).
- Fix: all buttons live in a dedicated footer inside the dialog content
  (Back + Next/Create/Save in one row, Cancel full-width below, divider
  above). Three-in-a-row was rejected: labels would squeeze on narrow phones.
- The default domain is now shown resolved in step 2 and in the review step,
  e.g. `Standard-Domain (s.maralex.xyz)`, via the new `defaultDomain`
  parameter (resolved from `ShlinkDomain.isDefault`, no API change).
- The custom slug field is marked optional
  (`short_urls.customSlugHint`: "Leer lassen: Shlink erzeugt einen Code.").
  3-step flow, validation and the `ShortUrlDraft` payload are unchanged.
- Known cosmetic trade-off: Material 3 still reserves padding for the now
  empty AlertDialog button slot, leaving a small blank strip at the bottom
  of the dialog. If it looks off on device, the follow-up is a plain `Dialog`
  instead of `LinkPilotAlertDialog` for the wizard.

## Verification

No local build was run for this patch (no JDK/Android SDK in the authoring
environment) and none is claimed. Verification is the manually triggered
GitHub workflow **`.github/workflows/debug-build.yml` ("Manual Debug APK")**:
apply → commit/push to `main` (never a new branch) → Actions → "Manual Debug APK" → Run workflow →
download `linkpilot-debug-<run_number>` → install and test on a device.
`release-apk.yml` is for release candidates only; `ci.yml` uploads test
reports but no APK. The workflow also runs the new unit tests only via
`ci.yml` (dispatch) — `assembleDebug` itself does not run tests, so run the
test suite separately.

## Manual test checklist (device)

- List → tap a short URL → full-screen detail (title, short link, destination,
  visits incl. human/bot, tags/metadata with formatted dates) → back (system
  and in-app) returns to the list.
- Copy buttons (list, card, detail) copy the right URL and show a snackbar.
- Detail screen: QR renders, tap enlarges, Share opens the system sheet.
- Edit from the detail screen opens the editor with the item's values;
  delete asks once and removes the entry (snackbar confirms).
- Settings → Appearance → Schriftgröße Kompakt/Standard/Groß rescales the
  whole app and survives a restart; changing language/theme shows a snackbar.
- Create wizard: step 2 shows `Standard-Domain (s.maralex.xyz)` when that is
  the default; review shows the same; Cancel is full-width below Back/Next,
  never wrapped alone.
- Trigger a load error (e.g. wrong API key): dismissible banner above the
  list, inline error Card with Retry still present.

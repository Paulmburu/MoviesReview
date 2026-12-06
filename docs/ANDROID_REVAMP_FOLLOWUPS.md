# MoviesReview Android revamp follow-ups

Started: 2026-12-07. Branch: `chore/android-revamp-followups`. PR #15 merged as `d6b0dbb`.

This plan tracks the seven open items from [ANDROID_REVAMP_PLAN.md](ANDROID_REVAMP_PLAN.md). Mark a check `[x]` only after recording the device, steps, and result in the progress log. Record blockers without marking a check complete. Keep the existing app scope; search, watchlists, paging, and navigation replacement are separate work.

```mermaid
flowchart LR
    A["1. Upgrade and cache"] --> B["2. UI state and layout"]
    B --> C["3. End-to-end refresh"]
    C --> D["4. Close baseline gaps"]
```

## 1. Upgrade and cache preservation

- [ ] Obtain an installable pre-revamp APK with the same application ID and a signing key compatible with the new build; record its version and source.
- [ ] Populate and record cached Popular and Upcoming movies in the old app, then upgrade in place without clearing app data.
- [ ] Confirm both cached lists survive and remain readable with the device offline; record the old/new versions, device API, and result.
- [ ] Close the Room preservation and installed-upgrade items in the original plan only after the upgrade check passes.

**Gate:** Cached movies survive a real in-place upgrade. If no compatible old APK exists, record the evidence and leave the gate open.

## 2. UI state and layout

- [ ] Verify selected category and grid scroll position across rotation in both Popular and Upcoming.
- [ ] Open a movie from a scrolled list and return; confirm category and scroll position are restored. Fix any reproducible failure and add a focused check.
- [ ] Inspect populated browse and detail screens at narrow width and 1.5× font scale in light and dark mode; record screenshots or device results.
- [ ] Close the corresponding Browse and Detail items in the original plan only after these checks pass.

**Gate:** Category and scroll state persist, and populated content stays usable and readable in the specified layouts.

## 3. End-to-end refresh and navigation

- [ ] Check first launch, offline launch with cache, and an offline first launch with a retryable error.
- [ ] Check a failed refresh with cached content, then restore connectivity and confirm a successful retry updates Popular and Upcoming.
- [ ] Check category switching, detail/back navigation, and rotation as one user journey.
- [ ] Verify actual `RefreshDataWorker` execution updates the cache; distinguish this from the existing scheduling test.
- [ ] Close the Phase 6 scenario item in the original plan only after the full matrix passes.

**Gate:** Each scenario passes on a recorded emulator or device, including a completed background worker run.

## 4. Historical baseline gaps

- [ ] Check whether the old browse, detail, and error states can be captured from an installable historical build. Existing `screenshots/1.png`–`8.png` cover browse and detail; record any missing state and why.
- [ ] Check whether pre-revamp tests can run with a compatible historical JDK/toolchain. Record the command and result, or the reason they remain unavailable.
- [ ] Update the two Baseline items in the original plan with evidence. Do not label unavailable checks as passed.

**Gate:** Historical evidence is captured where reproducible, and unavailable checks have an explicit rationale.

## Progress log

- 2026-12-07: PR #15 merged after Android and GitGuardian checks passed. Follow-up branch and plan created; verification tasks remain open.

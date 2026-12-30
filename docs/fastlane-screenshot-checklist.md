# Refresh Android store screenshots

Use this checklist when a release changes a screen shown in the store listing.
The current set lives in [en-US phone screenshots](../fastlane/metadata/android/en-US/images/phoneScreenshots/).

## Prepare the capture

- [ ] Record the release commit and use a clean, full checkout. Back up the existing images outside the checkout before running the [Fastlane lane](../fastlane/Fastfile). It sets `clear_previous_screenshots: true`.
- [ ] Match the [screenshot workflow](../.github/workflows/screenshots.yml) on a Pixel 6 emulator with Google APIs, animations disabled and locale `en-US`. Check both API 26 and API 35. Choose one API level for a consistent published set.
- [ ] Confirm the release scope. Only `en-US` phones are configured. For another locale, confirm its store code, switch the device language and review translated text. Keep each set under `fastlane/metadata/android/<locale>/images/`. If tablet shots are requested, capture native layouts on 7-inch or 10-inch devices and use `sevenInchScreenshots/` or `tenInchScreenshots/` respectively.
- [ ] Start with a clean emulator and fictional data. For example, add a lemon rice recipe with a timer, schedule it for Tuesday and add rice and lemons to the grocery list. Use only images cleared for publication. Disable notifications and keep personal accounts, private URLs and real imports out of the session.

## Capture and name the files

With one emulator running, run these commands from the repository root.

```sh
bundle install
./gradlew assembleDebug assembleDebugAndroidTest
bundle exec fastlane screenshots
```

- [ ] Find the fresh `01_home` capture from [ScreenshotTest](../app/src/androidTest/java/com/example/annapurna/ScreenshotTest.java). This is the only automated shot. Check its content before using it for the vault.
- [ ] Capture the remaining views manually using the emulator screenshot control. Save each run outside the metadata tree before switching API levels. Keep orientation, scale and status bar appearance consistent.
- [ ] Assemble the reviewed set in `phoneScreenshots/` using the existing [gallery](../README.md) order. Keep unchanged shots if they still match the release.

| File | Theme | Screen to verify |
| --- | --- | --- |
| `1.png` | Light | Recipe vault with sample recipes |
| `2.png` | Light | Recipe detail and timers |
| `3.png` | Light | Weekly meal planner with a scheduled meal |
| `4.png` | Light | Grocery and pantry list |
| `5.png` | Dark | Hands-free cooking mode with a visible step |
| `6.png` | Dark | Add and auto-import recipe |
| `7.png` | Dark | Settings and spice themes |
| `8.png` | Dark | Recipe vault |

## Before upload

- [ ] Open all eight PNGs in order at full size and in a store preview. Check dimensions, readable text, clipping, theme, language and contrast. Remove debug overlays, permission prompts, personal details and notification banners.
- [ ] Run the following checks from the repository root and inspect the listed files and sizes.

```sh
python3 scripts/run_fastlane_screengrab.py
python3 scripts/check_fastlane_frames.py
git status --short -- fastlane/metadata/android
```

- [ ] Confirm each intended replacement is present and no raw captures, duplicates or accidental deletions remain. Leave the icon, feature graphic and separate `docs/screenshots/` gallery unchanged unless included in the release scope.
- [ ] Verify the actual files even when CI passes. Its PNG count can include existing assets, and the artifact pattern `**/images/*.png` misses files inside `phoneScreenshots/`.
- [ ] Have a reviewer confirm the final order and locale before handing the set to the release owner. The `deploy_internal` lane skips image and screenshot uploads.

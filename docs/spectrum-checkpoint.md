# Spectrum for Android

This December 12 record covers the development preview of the five existing calculators. The public v1.1.0 APK predates this design.

## Try it alongside the published app

From the repository root in PowerShell, run `.\gradlew.bat -PspectrumPreview=true assembleDebug`. The output is `app/build/outputs/apk/debug/app-debug.apk`. The preview installs as **Lab Calculator · Spectrum** with the application ID `com.dyfl.labcalculator.spectrum`. It has its own presets and cannot read settings from the installed release. Build the instrumentation APK with the same property for device tests.

## What changed

- All five calculators are available from the bottom navigation. Each has its own accent and a text label. The tabs wrap into two rows when the text needs more room. On short screens the keyboard can temporarily hide navigation.
- Numeric inputs have persistent labels. Larger text and narrow screens put the label above the field. **Calculate** stays within reach, including when repeating a calculation. **± E** switches keyboards for signed numbers and scientific notation.
- Results appear above the inputs. Tap the copy icon to copy a result. **Calculation Steps** has its own copy button and **Formula and assumptions** explains the method.
- **Presets** shows the settings stored under each name. Dilution, conversion, MS/MSD and molarity support presets. Existing four-field molarity recipes use M and g by default.

## Calculator details

| Calculator | What to look for |
| --- | --- |
| Dilution | The stock transfer is the main result. The final total volume, stock and target are included in the preparation instruction when copied. Approximate results and cases where rounding would hide the dilution have separate guidance. |
| RPD | The heading identifies the replicate comparison. The result, rounding notes and steps stay with that comparison. |
| Convert | The starting and destination units can be swapped while preserving a valid quantity. Mass concentration includes µg/mL and mg/mL. |
| MS/MSD | Copy individual results or a labelled QC summary with the preparation settings and RPD basis. **Next sample** keeps preparation settings and returns to the unspiked measurement. Both MS/MSD and dilution now support ng/L. |
| Molarity | Choose M, mM or µM and display the mass in g or mg. The selected units are saved with the recipe. |

See [calculation assumptions](calculation-assumptions.md) for unit families, rounding and method limitations. Additional calculators, calibration planning, pipette limits, serial dilution and purity adjustment are outside this preview.

## Emulator screenshots

These captures show the Android interface at 360 dp with the default font size. Select a thumbnail to see the full capture.

| Calculator | Light | Dark |
| --- | --- | --- |
| Dilution | [<img src="screenshots/spectrum/dilution-light.png" width="240" alt="dilution light">](screenshots/spectrum/dilution-light.png) | [<img src="screenshots/spectrum/dilution-dark.png" width="240" alt="dilution dark">](screenshots/spectrum/dilution-dark.png) |
| RPD | [<img src="screenshots/spectrum/rpd-light.png" width="240" alt="rpd light">](screenshots/spectrum/rpd-light.png) | [<img src="screenshots/spectrum/rpd-dark.png" width="240" alt="rpd dark">](screenshots/spectrum/rpd-dark.png) |
| Convert | [<img src="screenshots/spectrum/convert-light.png" width="240" alt="convert light">](screenshots/spectrum/convert-light.png) | [<img src="screenshots/spectrum/convert-dark.png" width="240" alt="convert dark">](screenshots/spectrum/convert-dark.png) |
| MS/MSD | [<img src="screenshots/spectrum/ms-msd-light.png" width="240" alt="ms msd light">](screenshots/spectrum/ms-msd-light.png) | [<img src="screenshots/spectrum/ms-msd-dark.png" width="240" alt="ms msd dark">](screenshots/spectrum/ms-msd-dark.png) |
| Molarity | [<img src="screenshots/spectrum/molarity-light.png" width="240" alt="molarity light">](screenshots/spectrum/molarity-light.png) | [<img src="screenshots/spectrum/molarity-dark.png" width="240" alt="molarity dark">](screenshots/spectrum/molarity-dark.png) |

## Verification

Both the standard debug build and the separate Spectrum build passed all 111 local JVM tests. The standard debug app and instrumentation APKs compiled. Android lint reported zero errors and five warnings covering two dependency updates, backup configuration and two unused backup resources.

The isolated debug package was tested on BlueStacks Pie64 running Android 9. The original display and keyboard settings were restored after testing.

| Display | Checks | Result |
| --- | --- | --- |
| 360 × 740 dp, 100% text | Empty, filled, invalid and calculated states in both themes, all five calculators | Passed and captured |
| 360 × 740 dp, 130% text | Full Android suite | 65 of 65 passed in one run |
| 320 × 640 dp, 150% text | UI, navigation, dilution presets and MS/MSD workflows | 23 of 23 passed |
| 320 × 640 dp, 200% text | UI, navigation and dilution presets | 13 of 13 passed |
| Landscape, 1280 × 720 px | Manual check of a focused dilution input with the on-screen numeric keyboard | Editor, keyboard switch and Calculate remained visible |

Several early runs were interrupted when BlueStacks disconnected. A tab-switching failure during layout work was fixed before the complete run. At 200% text, the first run passed 12 of 13 checks. The remaining test tried to tap a menu item outside the visible part of the dropdown. The test now scrolls to it and checks that the menu closes. The 13-test rerun used the same app APK.

The standalone release smoke runner compiled. It targets the ordinary installed package and changes its active inputs, so it was not run against the existing installation. A physical phone, TalkBack, Android 7 and the optimized release build have not been verified for Spectrum. For subsequent release checks see the [1.2.0 record](releases/1.2.0.md).

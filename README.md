# Lab Calculator

Lab Calculator is an offline Android app that brings a handful of everyday laboratory calculations together in one place.

I’m an analyst at an environmental sciences laboratory, and I started this project to make calculations I use at work a little easier to work through and check. Each calculator shows its units and calculation steps, so the result isn’t just a number on a screen.

The app requires Android 7.0 or newer and works without an account or internet connection.

## Download and install

[Download Lab Calculator v1.2.0 for Android](https://github.com/DyFl/LabCalculator/releases/download/v1.2.0/LabCalculator-v1.2.0.apk). Open the APK from your phone’s Files app and allow installation from that source if Android prompts you. The [release page](https://github.com/DyFl/LabCalculator/releases/tag/v1.2.0) includes the SHA-256 checksum and build details.

If you already have Lab Calculator installed, read [Updates and signing](#updates-and-signing) before installing. **The 1.0.0 preview uses a different signing certificate and cannot be updated in place with the newer APKs.**

## Spectrum

[Version 1.2.0](docs/releases/1.2.0.md) brings Spectrum to all five calculators. The bottom tabs keep every calculator in reach, and results appear above the inputs. Open **Presets** to review saved settings.

<img src="docs/screenshots/spectrum/dilution-light.png" width="270" alt="Dilution result with stock transfer and final volume"> <img src="docs/screenshots/spectrum/ms-msd-dark.png" width="270" alt="MS/MSD recoveries, RPD and QC summary">

[All five calculators in light and dark themes](docs/spectrum-checkpoint.md#emulator-screenshots) · [Release notes](docs/releases/1.2.0.md)

These screenshots come from the Spectrum development preview. If you installed that separate preview, re-enter any recipes you want to keep in the regular app before removing the preview.

## Five calculators

| Calculator | What it helps you work out |
| --- | --- |
| Dilution | How much stock solution to use for a target concentration and final solution volume. |
| Relative percent difference (RPD) | The difference between a sample result and its replicate, expressed as a percentage. |
| Unit conversions | Metric mass, volume, and concentration conversions within a category. |
| Matrix spike / matrix spike duplicate (MS/MSD) | Source concentration, spike recoveries, and RPD of the measured MS/MSD results. |
| Molarity / mass | How much reagent to weigh from the desired molarity, final volume, and molar mass. |

Tap **± E** while editing a number to request a keyboard with signs and exponents. Tap **123** to return to the numeric keypad. The keyboard’s **Done** action and the app’s **Calculate** button run the calculation. Copy results with their units or expand the calculation steps to check the working. Editing an input clears its previous result.

Named presets let you reuse preparation settings without storing sample results or calculation history. In MS/MSD, **Next sample** clears the measurements and results while keeping the preparation settings. Presets stay on the device and are lost if app data is cleared or the app is uninstalled.

## Using the app

Lab Calculator has been tested extensively, but no software is perfect. Before relying on a result, verify the calculation and make sure it’s appropriate for your method and laboratory procedures. Users are responsible for validating the app for their intended use and using it at their own risk.

Each calculator has assumptions about its inputs and how results are displayed. For example, dilution uses the final solution volume, and MS/MSD assumes the spike was added after dilution. Read the [calculation assumptions, rounding policies, and input limits](docs/calculation-assumptions.md) before using the app for a method.

## Testing

Version 1.2.0 passed 111 JVM tests. An isolated debug build passed all 67 Android tests on an Android 9 emulator at 360 dp with 130% text. The signed APK passed an in-place upgrade from 1.1.0 and smoke checks of all five calculators. See the [1.2.0 verification record](docs/releases/1.2.0.md#verification) for reruns and remaining device coverage gaps.

## Updates and signing

Version 1.2.0 retains the signing certificate used by 1.1.0 and the 1.0.1 and 1.0.2 previews. Install over any of these versions to retain local storage and presets. The APK is optimized and non-debuggable. It uses the historical Android debug certificate for update compatibility.

**Published preview 1.0.0 has a different certificate.** Do not uninstall it or clear its data to work around an update failure if you need its saved state. No automatic migration between those certificates is provided.

A locally built APK may use a different key, so do not assume it can update a published installation. Signing credentials are not stored in this repository. See the [build and signing guidance](docs/technical-information.md#build-from-source).

## Technical details and feedback

The app is written in Kotlin with Jetpack Compose. [Technical information](docs/technical-information.md) covers building from source, storage, and CI. The [audit record](docs/audit.md) contains calculation checks and earlier findings.

To report a problem, include the calculator, app version, units, example inputs, and expected result. Use synthetic examples and leave out client, sample, or other confidential information.

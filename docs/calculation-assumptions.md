# Calculation assumptions and limits

These rules describe the current source. The timing fixes, keyboard controls and rounding safeguards below postdate the original 1.1.0 candidate. The published `v1.0.2-preview.1` APK also predates the quantity-preserving unit changes. See [release and verification status](verification.md).

Check results against the applicable approved SOP, analytical method, and laboratory QA system. Automated tests do not establish suitability for every method. Validate the app for your intended use and laboratory procedures.

Dilution uses the **final solution volume**, not the volume of solvent added. The result highlights the stock transfer and gives the final total volume. Copying it includes the stock and target concentrations with their units and the full preparation instruction. Stock and target must use the same concentration family and underlying basis. The app converts exactly within either **PPM/PPB** (1 PPM = 1,000 PPB on the same parts-per basis) or **mass per volume** (1 mg/L = 1,000 µg/L = 1,000,000 ng/L). For ppm and ppb, confirm the method permits volume-based dilution. Matching mass fractions alone cannot account for different stock and final solution densities. It never equates PPM with mg/L or PPB with µg/L and does not infer density or which parts-per ratio basis your method uses. Existing PPM/PPB presets retain their original interpretation.

Changing a concentration unit converts populated numeric values exactly to preserve the quantity. MS/MSD converts source, spike, MS and MSD together; dilution converts the selected field. Blank fields stay blank. Invalid numeric text or an out-of-range conversion blocks the entire change, leaving values and units unchanged. Numeric values that fail a calculation rule (such as a zero spike) keep that value and its validation error after conversion. Changing concentration family clears all concentrations for re-entry while retaining dilution volume or MS/MSD dilution factor and their errors. If any affected concentration contains nonblank text, including invalid text, **Clear and change** requires confirmation; all-blank concentrations change family immediately. Cancel keeps the form unchanged. Changes clear results and steps while preserving unrelated validation errors. Selecting the current unit preserves state.

Molarity’s concentration and volume selectors and the standalone converter's starting selector and swap follow the same quantity-preserving policy. A converter destination change only selects an output unit; a category change requires confirming reset/re-entry when input is nonblank and changes immediately when empty. Preset loading replaces the saved preparation quantities with their saved units and clears results; it does not convert them from the previous form.

Terminating dilution quantities with up to 12 significant digits are displayed exactly. Other quantities, including repeating fractions, are marked `≈` and rounded half up to six significant digits. Scientific notation is used when plain notation exceeds 16 characters. Unit selection uses the exact stock volume before display rounding. Calculation Steps retain exact stock and final volumes, with reduced fractions for nonterminating results. Copying includes the entered stock and target concentrations with units, the complete preparation instruction and any approximation marks. This display policy does not describe pipette capability or measurement uncertainty; no intermediate arithmetic is rounded.

If rounding would make a smaller stock transfer appear equal to or larger than the total, the preparation instruction explains why it shows both exact volumes. A repeating transfer appears as a fraction. The same instruction is copied with the result.

RPD uses `|A − B| / |(A + B) / 2| × 100`. A zero average is undefined. Signed results are accepted, but near-zero results and non-detects need your method's rules. The display uses two decimal places.

For RPD and MS/MSD percentages, an exact zero reads `0.00%`. A nonzero percentage that rounds to zero includes its direction, for example `0.00% (negative before rounding)`. The qualifier appears in the result, copied text and final calculation step.

The MS/MSD calculator assumes **the spike was added after dilution**. Enter uncorrected source, MS, and MSD results on the same dilution basis, with the spike as its final added concentration. The dilution factor only reconstructs the original source concentration. RPD compares measured concentrations, not percent recoveries. This assumes the spike volume does not materially change the native sample concentration. When the MS/MSD average is zero, RPD is shown as undefined; source concentration, recoveries, and their calculation steps remain available. There are no automatic QC pass/fail limits.

Mass from molarity uses `m = M × V × FW`. The calculator converts M, mM or µM to mol/L and mL or L to liters. Use the molar mass in g/mol of the actual reagent, including hydration. The output unit can be g or mg. It converts the exact mass before display rounding. No purity correction is applied. Five significant figures are a display choice, not an assessment of the precision of your measurements.

Arithmetic uses decimal numbers rather than binary floating point. Input accepts a decimal point and scientific notation, with a 256-character limit and decimal scale from −1000 to 1000. Commas and non-detect qualifiers such as `<0.1` aren't interpreted as numbers. Exact arithmetic doesn't replace measurement uncertainty or your SOP's rounding rules.


## Additional input and workflow limits

With a number field focused, tap **± E** beside Calculate to request a full keyboard for signs and scientific notation. Tap **123** to return to the decimal keypad or **Done** to calculate. Available keys depend on the installed keyboard. Calculation, unit changes and preset saves read the latest entries and units together, including when two actions arrive before the next screen update.

- Dilution requires a positive stock concentration and final volume; target concentration may be zero but cannot exceed stock. A calculated zero-stock transfer is arithmetic, not a validated blank-preparation procedure.
- MS/MSD requires a positive added-spike concentration and factor. Factors below one are accepted by the implementation; confirm whether that interpretation fits the method. Signed results, negative recoveries, and recoveries above 100% are not automatically rejected.
- The converter supports µg/mg/g, µL/mL/L, and mass concentrations in ng/L, µg/L, mg/L, g/L, µg/mL and mg/mL. It does not convert between mass, volume, and concentration categories.
- No pre-dilution spike model, significant spike-volume correction, recovery-based RPD mode, density conversion, purity correction, serial-dilution planner, instrument capability check, or automatic QC acceptance limits are provided.

The [historical audit](audit.md#calculation-verification) includes equations, dimensional checks, and worked examples. The [concentration-unit notes](concentration-units.md) explain compatible conversions and reset behavior; the [dilution notes](dilution-presets.md) give the full transfer-display policy.

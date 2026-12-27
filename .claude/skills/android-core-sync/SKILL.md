---
name: android-core-sync
description: Update Tehreer-Android after the Tehreer Core API changed. Use when Core headers (Headers/Tehreer) changed or the tehreer-core submodule has to move to a newer Core commit, to bump the submodule and the vendored libraries with it, find broken call sites, check the constants that Kotlin mirrors, run the TR_PUBLIC coverage check and adopt new Core capabilities. Writing the wrappers themselves is covered by docs/bridging.md and docs/text-layout.md.
---

# Update the wrapper after a Core change

Repo rules (principles, style, build, tests, commits) are in `AGENTS.md`; wrapper conventions are in `docs/bridging.md` and `docs/text-layout.md`.

1. `git -C tehreer-core fetch origin`, then `git -C tehreer-core diff <old>..<new> -- Headers/Tehreer`; read the Doxygen of each change (ownership, ranges, `stop`). A change of behaviour may show only in `Source/`, so read the log too.
2. Move the submodule (a Core commit that is not pushed is not on GitHub, so it has to be fetched from a repository that has it):
   ```bash
   git -C tehreer-core checkout <sha>
   ```
   Core changes are made and tested in the Core repo, never in the submodule copy.
3. **Move the vendored libraries with it.** `git -C tehreer-core diff <old>..<new> -- CMakeLists.txt` shows the pins of SheenBidi, HarfBuzz, FreeType and libunibreak. `sheenbidi/`, `harfbuzz/`, `freetype/` and `unibreak/` are plain copies, so copy the new sources of a changed pin into them, and update the file lists of `tehreer-android/src/main/jni/CMakeLists.txt` if files were added or removed. Core does not build, or behaves differently, against an older copy.
4. Build and let the compiler find the call sites, natives first:
   ```bash
   ./gradlew :tehreer-android:buildCMakeDebug
   ```
   ```bash
   ./gradlew :tehreer-android:assembleDebug :tehreer-android:assembleAndroidTest :demo:assembleDebug
   ```
5. **Check what the compiler cannot.** Kotlin mirrors numbers of Core, which compile even when they are wrong: `AttributeType` in `NativeAttributes.kt` (`TRAttribute.h`), the packing of `toBits` and `makeAttribute` in `Typesetter.cpp`, the `value` or `ordinal` of the enums that are passed to natives, the attributes that have to be read back (`Typesetter.createAttribute`), and the order of the registered attributes (`CustomAttributes.h` and `AttributeType`).
6. **Coverage check.** List the `TR_PUBLIC` functions that no native calls (bash or zsh, from the repo root):
   ```bash
   for f in tehreer-core/Headers/Tehreer/TR*.h; do grep TR_PUBLIC $f | grep -oE 'TR[A-Za-z0-9]+\(' | tr -d '(' | sort -u | while read fn; do grep -rqw $fn tehreer-android/src/main/jni || echo "$(basename $f .h): $fn"; done; done
   ```
   What remains must be deliberate (`Retain`/`Release` pairs that are not needed, getters of values that Kotlin holds itself, `TRReplacementComputeRoom`, `TRSheenBidi`).
7. **Adopt, don't just port**: delete wrapper logic that Core now owns; expose new Core capabilities with Android names; run `android-cocoa-parity`, and update the affected doc, skill or `AGENTS.md` when a rule changes.
8. No new warnings; then the JVM unit tests, the instrumented tests and the demo (see "Build, test and commit" in `AGENTS.md`).
9. Commit as `AGENTS.md` says.

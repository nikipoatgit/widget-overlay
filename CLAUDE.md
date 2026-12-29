# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Widget Overlay is a JavaFX 21 desktop app (Java 21, Gradle Kotlin DSL) that overlays ArduPilot telemetry on flight video. The user goes through a wizard: pick video → trim/adjust it → pick a telemetry log → place widgets over the video → export.

## Project rules

Set by the project owner; follow them in all new work.

- **Keep the current simple theme:** the plain, light, mostly white look the app has now is what the owner wants, permanently. The top navigation bar (plain text, bold current step, grey for the rest) is the approved reference. Reuse the colour variables at the top of `css/theme.css` and add no colours. Controls are flat and grey without borders, areas are separated by thin lines or space, never by boxes inside boxes. Blue only marks the keyboard focus; the owner rejected a blue play button. No gradients, decorative accents, or high-fidelity restyling. The aim is the simplicity of Google's and Apple's tools.
- **Keep the UI simple:** easy to use, professional, and uncluttered. When unsure, choose the plainer option.
- **Test the Java logic:** parsers and other non-UI code need JUnit tests. Add or update them along with any change to that code.
- **Use SOLID principles and reuse code:** one clear responsibility per class; extend or share existing classes instead of copying logic.
- **Keep the structure minimal:** few packages, readable code, only what is needed now. No placeholder classes, unused options, or speculative layers; delete code that becomes unused.
- **GitHub workflows run only by hand:** every file in `.github/workflows` has `workflow_dispatch` as its only trigger. Never add a trigger for pushes, tags, pull requests or schedules; the owner starts them.
- **Do not add security hardening:** this is a simple local desktop app. Clear error messages for bad files are enough. The one exception is anything the app loads from the internet, such as widgets and the release check: keep its checks and limits.

## Documentation

The documentation is written for people and is the only description of the code, so nothing is repeated here. **Read the page of a module before changing it, and update it together with the code.**

- `docs/install.md` and `docs/use.md`: for the people who use the app
- `docs/modules/`: `project`, `telemetry`, `media`, `overlay`, `export` and `ui`, with the traps of each module
- `docs/how-to.md`: adding a widget, style, setting, log format or page
- `docs/testing.md`: what to test for which change, and the list for a release
- `docs/code-checks.md`: ArchUnit, Error Prone, Spotless and Dependabot. Run `./gradlew spotlessApply` after changing Java code
- `docs/releasing.md`: version numbers, compatibility and installers. Read it before changing anything that is saved
- `docs/known-issues.md`: what is untested or wrong; keep it up to date
- `docs/design/`: the original plan. It describes the target of that time, not the code

The basics:

@docs/architecture.md

@CONTRIBUTING.md

## Commands

```bash
./gradlew run                 # launch the app (needs a display)
./gradlew build               # compile, Error Prone, tests
./gradlew test --rerun        # force the tests to run
./gradlew test --tests '*CsvParserTest.parsesCommonTelemetryColumnsAndSeconds'   # one test
./gradlew installer           # deb, exe or dmg for this system, in build/installer
```

There are no UI tests. `BinParserTest` and `ProjectStoreTest` read the real log `src/test/resources/logs/arduplane.bin`, so keep that file.

README.md is short on purpose: what the app is, how to install and use it, and where the documentation is.

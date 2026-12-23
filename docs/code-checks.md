# Code checks

Four tools look for problems. They were tried with Java 21 and Gradle 9.3. Please do not add Checkstyle, PMD, SpotBugs
or SonarQube.

| Tool | Finds | Runs |
|---|---|---|
| ArchUnit | Packages that use each other in the wrong direction | With `./gradlew test` |
| Error Prone | Common programming mistakes | With every compilation |
| Spotless | Code that is not formatted | Only by hand |
| Dependabot | Outdated libraries | On GitHub, monthly |

## ArchUnit

`ArchitectureTest` allows each package to be used only by those above it, forbids circles, and keeps the style families
apart. [Architecture](architecture.md#packages) shows it as a picture.

Run it alone: `./gradlew test --tests '*ArchitectureTest'`

**When it fails**, the message names the class and the line. Usually the class is in the wrong package, or it needs a value
that the caller could pass to it. Change the rules only if the design really should change, and then change the picture
too.

## Error Prone

Errors stop the compilation. Warnings do not, but there are none at the moment, so please keep it that way.

**When it reports something**, open the link in the message. It explains the problem and the fix. If it is wrong in one
place, use `@SuppressWarnings("NameOfTheCheck")` there, with a comment that says why.

These checks are off in `build.gradle.kts`, because they found only noise:

| Check | Why it is off |
|---|---|
| `ReferenceEquality` | Styles compare settings with `==` on purpose. Each setting is a single object, and two with equal content are still different settings |
| `OperatorPrecedence` | Asks for brackets around `&&` inside `\|\|` and in colour arithmetic. This is a matter of taste |
| `MissingSummary` | Asks for an extra sentence where a comment that only describes a parameter is enough |
| `ImmutableEnumChecker` | Does not see that maps made with `Map.of` and lists made with `List.of` cannot change |

`UnusedMethod` is on, but ignores methods with `@FXML`, because they are called from FXML files.

## Spotless

Formats the code with the Eclipse formatter and the rules in `config/formatter.properties`: 4 spaces, at most 120
characters in a line. Line breaks that people made are kept, so it stays close to how the code is written. It also removes
unused imports.

```bash
./gradlew spotlessCheck     # lists files that are not formatted
./gradlew spotlessApply     # formats them
```

**The existing code has not been formatted with it yet**, so `spotlessCheck` fails and is not part of
`./gradlew build`. Do not run `spotlessApply` as part of another change. It would hide your change among
hundreds of others.

Once the code has been formatted, in a commit of its own, delete the line `isEnforceCheck = false` in
`build.gradle.kts`. From then on, `build` fails for unformatted code, and `spotlessApply` repairs it.

## Dependabot

`.github/dependabot.yml` makes GitHub look for newer Gradle libraries and GitHub Actions once a month. It opens a pull
request for each.

**When a pull request arrives**, read the release notes, wait for the build, and start the app once. Take special care with:

- **JavaCV, JavaCPP and FFmpeg** belong together. Change `javacvVersion` and `ffmpegVersion` at the same time. Then do the
  video, sound and export parts of the [release list](testing.md#before-a-release).
- **JavaFX** is set in the `javafx` block, where Dependabot may not find it. Stay with version 21, which belongs to Java 21.
- **Error Prone** gets new checks. Fix what they find, or switch a check off and explain it in the table above.

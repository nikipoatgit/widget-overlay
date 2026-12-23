# Getting started

## What you need

- A Java 21 JDK, such as [Temurin 21](https://adoptium.net/temurin/releases/?version=21)
- Git
- Windows, macOS or Linux with a display

Gradle and all libraries are downloaded by the first build. FFmpeg is one of them, so it does not have to be installed.

## Commands

On Windows, write `gradlew.bat` instead of `./gradlew`.

```bash
./gradlew run                    # start the app
./gradlew build                  # compile, check and test
./gradlew test                   # only the tests; skipped if nothing changed
./gradlew test --rerun           # the tests, even if nothing changed
./gradlew test --tests '*CsvParserTest'                                   # one class
./gradlew test --tests '*CsvParserTest.parsesCommonTelemetryColumnsAndSeconds'   # one test
./gradlew spotlessCheck          # which files are not formatted
./gradlew installer              # the installer for this system, in build/installer
./gradlew installer -PinstallerType=app-image    # the finished app as a folder, without installing it
```

In IntelliJ IDEA, open the folder as a Gradle project and run the task `application > run`.

## A first look at the app

1. Start it, choose **New Project** and select any video, or skip the video.
2. As telemetry, take `src/test/resources/logs/arduplane.bin`, a real flight.
3. Add some widgets, play the video, and export it.

## Finding an error

The app writes a log to the console and to `.ardupilot-telemetry-overlay/app.log` in the user's home folder. Ask
for that file when somebody reports a problem. It contains file names of the user, so do not publish it.

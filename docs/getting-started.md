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
./gradlew spotlessApply          # format the code
./gradlew installer              # the installer for this system, in build/installer
./gradlew installer -PinstallerType=app-image    # the finished app as a folder, without installing it
```

In IntelliJ IDEA, open the folder as a Gradle project and run the task `application > run`.

## A first look at the app

1. Start it, choose **New Project** and select any video, or skip the video.
2. As telemetry, take `src/test/resources/logs/arduplane.bin`, a real flight.
3. Add some widgets, play the video, and export it.

## Finding an error

The app writes a log to the console and to `.ardupilot-telemetry-overlay/app.log` in the user's home folder. Ask for that
file when somebody reports a problem. It holds names of the user's files and folders, so do not publish it.

It contains the version and system, the files that were opened, each export with its encoder, every error with its cause,
and the first errors of each kind from FFmpeg. At 2 MB, the file is renamed to `app.1.log` and a new one is started, so it never grows large.

**When you write code**, use SLF4J: `private static final Logger logger = LoggerFactory.getLogger(MyClass.class);`

| Level | For |
|---|---|
| `error` | Something the user wanted did not work. Always pass the exception |
| `warn` | It went on, but not as it should, such as a damaged log or a graphics card that refused |
| `info` | Rare events that help to understand a report. Never once for each picture or value |

Never catch an exception without logging it, throwing it on or explaining in a comment why it does not matter. An error
that the user should know about also needs `Dialogs.showError`.

# Project

Packages `project`, `settings` and `util`.

```mermaid
classDiagram
    ProjectManager --> Project : current
    ProjectManager --> VideoEngine : owns, opens and closes
    ProjectStore ..> Project : JSON save / load
    Project *-- VideoInfo : trim, mute, rotation, colour
    Project *-- OverlayDocument : widgets, sync, unitSystem
    Project *-- ExportSettings
    Project --> Telemetry : not saved, parsed again on open
```

| Class | Job |
|---|---|
| `Project` | Everything the user set up |
| `ProjectManager` | Holds the open project and its video. There is only one |
| `ProjectStore` | Reads and writes the project file |
| `Settings` | Preferences for the whole app, such as autosave and the alignment aids |
| `RecentProjects` | The last four projects, for the home page |
| `AppPreferences` | Where `Settings` and the others are stored |
| `AppVersion` | The version, taken from `build.gradle.kts` |

## The project file

```json
{
  "version" : 3,
  "appVersion" : "1.0.0",
  "name" : "Morning flight",
  "videoFile" : "/videos/morning.mp4",
  "telemetryFile" : "/logs/morning.csv",
  "csvMapping" : { "TIME" : { "name" : "time_ms", "unit" : "MILLISECONDS" } },
  "videoInfo" : { }, "overlay" : { }, "export" : { }
}
```

- `version` is the version of the **format** and decides whether a file can be opened. `appVersion` is only
  information. [Releasing](../releasing.md#the-project-file) explains when to raise the format version.
- Every property with a getter and a setter is saved. Mark anything else with `@JsonIgnore`.
- Style ids, property keys and the names of saved enum values are part of the format. Never rename them.
- `csvMapping` holds the columns of a CSV log. It is null for other logs, and for projects from version 1.0, whose columns
  are guessed.
- `overlay.sync` is a `LogSync`. Projects from version 1.0 have `syncOffsetMs` instead, which is still read.
- Video and log are saved as absolute paths. If one is missing, opening fails with a message, and the project that is
  open stays open.
- Files are written to a `.part` file first and then replaced in one step, so a crash cannot damage them.
- A JSON file without a whole number as `version` and an `overlay` is refused, because it belongs to another app and
  autosave would replace its content.
- A file from a newer format is refused, because saving it again would lose what this version does not know.

## Saving

- Unsaved changes are found by comparing the project's JSON with the JSON saved last. New properties are included
  without extra work.
- `ProjectSaver` in `ui` saves every 2 seconds once the project has a file. Without a file, or with autosave off, it
  asks before the project is closed.
- The name of the file and the name of the project are independent. Always save to `Project.getFile()`.

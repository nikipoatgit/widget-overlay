# Architecture

Widget Overlay is a JavaFX 21 desktop app in Java 21, built with Gradle. The user goes through a few pages: choose a video, trim it,
choose a flight log, place widgets, export.

Four ideas hold the code together:

1. **One `Project` holds everything the user set up** and is saved as one JSON file.
2. **Parsers turn every log format into the same `Telemetry`.** Nothing after them knows the format.
3. **One renderer draws the widgets** for the editor and for the export, so both look the same.
4. **`Player` is the only clock.** Picture, sound and widgets all follow it.

## Packages

All code is below `com.nikipo.widgetoverlay`. An arrow means "uses". Arrows only point downwards.

```mermaid
flowchart TD
    Main --> ui
    page["ui.page<br>one class per page"] --> ui["ui<br>window, navigation, saving"]
    page --> editor["overlay.editor<br>the editor and its undo commands"]
    page --> export["export<br>draws and encodes the video"]
    ui --> control["ui.control<br>shared controls and dialogs"]
    editor --> control
    ui --> project
    ui --> update["update<br>looks for a new release and new widgets"]
    update --> widget
    editor --> project
    export --> project["project<br>project data and project file"]
    editor --> overlay["overlay<br>list of all widgets, painter"]
    export --> overlay
    overlay --> families["overlay.style.glass, .hud, ...<br>one package per category"]
    families --> shared["overlay.style<br>what styles share"]
    shared --> widget["overlay.widget<br>what a widget and a style are, renderer"]
    widget --> model["overlay.model<br>saved widgets"]
    project --> model
    project --> exportmodel["export.model<br>saved export settings"]
    project --> media["media<br>video, sound, player"]
    exportmodel --> media
    control --> media
    control --> settings["settings<br>remembered between runs"]
    model --> telemetry["telemetry, telemetry.parser"]
    project --> telemetry
```

Some arrows that follow from others are left out. `util` is below everything. `ArchitectureTest` checks the
directions and fails if a circle appears, see [code checks](code-checks.md#archunit).

`ui` never names a page class. It loads the page's FXML file, and that names the class. This is why `ui.page` can
use `ui` without a circle. What `ui` needs from the widgets, a page gives to it as a `WidgetStore`.

**Where does my code go?**

- Would it be useful without a window? Then it does not belong in `ui`.
- Is it saved in the project file? Then it is a plain class in `project` or in a `model` package.
- Is it needed by two packages? Put it in the lowest one that makes sense, not in `util`.

## What happens from start to finish

```mermaid
sequenceDiagram
    actor User
    participant Page as ui.page
    participant PM as ProjectManager
    participant Tel as telemetry.parser
    participant Ed as overlay.editor
    participant Ex as Exporter
    User->>Page: chooses a video
    Page->>PM: loadVideo
    PM->>PM: opens a VideoEngine, creates the Project
    User->>Page: chooses a log
    opt CSV file
        Page->>Tel: read the columns
        User->>Page: matches the columns
    end
    Page->>PM: loadTelemetry
    PM->>Tel: parse
    Tel-->>PM: Telemetry
    User->>Ed: adds and changes widgets
    Ed->>PM: changes the Project, saved automatically
    User->>Page: starts the export
    Page->>Ex: export the Project
    Ex-->>User: video file
```

## Threads

| Thread | Work | Rule |
|---|---|---|
| JavaFX | Everything on the screen, and all changes to the project | Never do slow work here |
| `loader` | Opening files | Started with `UIOrchestrator.runInBackground` only |
| `video-decoder`, `audio-playback` | Playback | Owned by `VideoPlayer` |
| `updates`, `download` | Loading downloaded widgets and asking GitHub for a new release and new widgets, once after the start. Downloading widgets after a click | Only a failed download of widgets is shown, other failures are logged |
| `widget-check` | Trying out one downloaded widget | Given up after 10 seconds |
| `export`, `video-reader`, `video-encoder` | Export | The export dialog blocks the window, so the project cannot change |

Reading a time series moves its cursor, so one `Telemetry` must not be read by two threads at once. Drawing widgets
is safe on any thread.

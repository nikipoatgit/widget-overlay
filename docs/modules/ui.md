# User interface

Packages `ui`, `ui.page` and `ui.control`.

| Package | Content |
|---|---|
| `ui` | Window, navigation bar, `UIOrchestrator`, saving, settings dialog |
| `ui.page` | One controller for each page. Its layout is in `resources/fxml` |
| `ui.control` | Controls and dialogs used in more than one place |

## Pages

```mermaid
stateDiagram-v2
    [*] --> Home
    Home --> MediaSelector: New Project
    Home --> Overlay: Open Project or a recent one, has telemetry
    Home --> ProjectConfig: Open Project or a recent one, otherwise
    MediaSelector --> ProjectConfig: video chosen or skipped
    ProjectConfig --> TelemetrySelector: Next
    TelemetrySelector --> Overlay: parse OK, for a CSV file after matching its columns
    Overlay --> Export
```

- `UIOrchestrator.show(step)` is the only way to change the page. `canNavigateTo` decides from the project's data what is
  allowed, and the navigation bar uses the same rule.
- Pages are created new each time, so they keep nothing. Everything lives in `Project`.
- `setOrchestrator` runs after `initialize`. The orchestrator is null inside `initialize`.
- A page that owns a player or a timer stops it in `Navigable.close()`.
- Open files with `UIOrchestrator.runInBackground`. It shows "Loading..." and reports errors. Never load a video while a
  page is playing one.
- For a `.csv` file, `TelemetrySelectorController` reads the `CsvTable` first and shows `CsvMappingDialog`. It starts with
  the last mapping (of the project, or of a try that failed to load) if the file has all of its columns, otherwise with
  `CsvTable.suggest()`. A new `CsvField` or `CsvUnit` appears in the dialog by itself.
- `Overlay.fxml` is an empty shell. The editor is built in Java, see [Overlay](overlay.md#the-editor).
- The home page lists the last four projects from `RecentProjects`. Files that do not exist at the moment are left out
  but not forgotten, because they may be on a drive that is not connected.

## Controls

| Class | Use it for |
|---|---|
| `Symbol` | All icons |
| `SymbolButton`, `SymbolToggle` | Buttons with an icon and a tooltip. A toggle is dark while it is on |
| `TimelineSlider`, `PlayerButtons` | Everything that plays |
| `VideoStage` | Showing the video. Widgets go into its `widgetLayer` |
| `NumberSpinner` | Entering a number. The value is stored on Enter or when the field loses the focus |
| `FileDialogs` | Choosing files. Remembers the last folder for each kind of file and adds a missing extension when saving |
| `Dialogs` | Error messages. Your own dialogs need `Dialogs.applyTheme`, because they are windows of their own |

## Theme

`css/theme.css` is the whole look. The rules are in [Contributing](../../CONTRIBUTING.md#look-of-the-app).

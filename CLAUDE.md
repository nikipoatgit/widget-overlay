# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A JavaFX 21 desktop app (Java 21, Gradle Kotlin DSL) that overlays ArduPilot telemetry on flight video. The user goes through a wizard: pick video → trim/adjust it → pick a telemetry log → place widgets over the video → export. Everything up to the overlay editor works; **export is not implemented**.

## Project rules

Set by the project owner; follow them in all new work.

- **Keep the current simple theme:** the plain, light, mostly white look the app has now is what the owner wants, permanently. The top navigation bar (plain text, bold current step, grey for the rest) is the approved reference. Reuse the colour variables at the top of `css/theme.css` and add no colours. Controls are flat and grey without borders, areas are separated by thin lines or space, never by boxes inside boxes. Blue only marks the keyboard focus; the owner rejected a blue play button. No gradients, decorative accents, or high-fidelity restyling. The aim is the simplicity of Google's and Apple's tools.
- **Keep the UI simple:** easy to use, professional, and uncluttered. When unsure, choose the plainer option.
- **Test the Java logic:** parsers and other non-UI code need JUnit tests. Add or update them along with any change to that code.
- **Use SOLID principles and reuse code:** one clear responsibility per class; extend or share existing classes instead of copying logic.
- **Keep the structure minimal:** few packages, readable code, only what is needed now. No placeholder classes, unused options, or speculative layers; delete code that becomes unused.
- **Do not add security hardening:** this is a simple local desktop app. Clear error messages for bad files are enough.

## Commands

```bash
./gradlew run                 # launch the app (needs a display)
./gradlew build               # compile + test
./gradlew test                # tests (JUnit 6); skipped as UP-TO-DATE if nothing changed
./gradlew test --rerun        # force the tests to run
./gradlew test --tests 'com.nikipo.ardupilotoverlay.telemetry.parser.CsvParserTest'                # one class
./gradlew test --tests '*CsvParserTest.parsesCommonTelemetryColumnsAndSeconds'                     # one test
```

There is no linter or formatter. Tests cover the parsers, time series, widget registry and styles, unit conversion, project files and `VideoEngine` (on small clips it generates); there are no UI tests. `BinParserTest` and `ProjectStoreTest` read the real ArduPlane log `doc/log_0_2026-7-10-15-49-50.bin`, so keep that file. The `.tlog` files in `src/test/resources` were written with pymavlink.

## Architecture

All code is under `com.nikipo.ardupilotoverlay`.

```mermaid
flowchart TD
    Main --> MainApplication --> MainWindow --> UIOrchestrator
    UIOrchestrator -->|loads and caches FXML pages| Controllers[ui.controllers.*]
    Controllers --> PM[ProjectManager singleton]
    PM --> Project
    PM --> VideoEngine
    Project --> VideoInfo
    Project --> Telemetry
    PM --> TelemetryLoader -->|BinParser, TLogParser or CsvParser| Telemetry
    Controllers -->|OverlayController| Editor[OverlayEditorView]
    Editor --> Player[Player: VideoPlayer or ClockPlayer]
    Player --> VideoEngine
    Player --> AudioEngine
    Editor --> Sync[TelemetrySynchronizer]
    Sync -->|samples| Telemetry
    Sync -->|setValue| OverlayCanvas
```

Packages: `project` (project data, file format, current project), `telemetry` + `telemetry/parser`, `overlay` (`model` saved data, `command` undo/redo, `widget` definitions and rendering, `style` everything that draws, `view` editor UI), `videoplayer`, `ui` + `ui/controllers`, `util`.

### Project file

`Project` holds everything the user set up. `ProjectStore` reads and writes it as one JSON file; `ProjectManager` (singleton) holds the open project and its `VideoEngine`.

```mermaid
classDiagram
    ProjectManager --> Project : current
    ProjectManager --> VideoEngine : owns, opens and closes
    ProjectStore ..> Project : JSON save / load
    Project *-- VideoInfo : trim, mute, rotation, colour
    Project *-- OverlayDocument : widgets, syncOffsetMs, unitSystem
    Project --> Telemetry : not saved, parsed again on open
```

- To save a new setting, add a property with getter and setter to `Project`, `VideoInfo`, `OverlayDocument` or `WidgetInstance`; Jackson picks it up. Mark runtime-only state `@JsonIgnore`. Extend `ProjectStoreTest`.
- Video and telemetry are stored as absolute paths. Opening fails with a message, keeping the current project, if a file is missing.
- `Project.version` is 2. Unknown JSON fields are ignored; bump the version only for incompatible changes and convert older files in `ProjectManager.upgrade`.
- Unsaved changes are found by comparing the project's JSON with the last saved JSON, so new saved properties are covered automatically. `ProjectSaver` autosaves every 2 seconds once the project has a file; otherwise, or with autosave off, it asks before New, Open and closing the window.
- A project's file name and its `name` are independent. Always save to `Project.getFile()` when it is set.
- `Settings` holds app-wide preferences (currently only `autosave`, on by default), remembered between runs. `SettingsDialog`, opened from the navigation bar, shows them; for a new on/off preference add a property to `Settings` and a `createSwitch` line there. Do not put toggles in the top bar.

### Wizard

`WizardStep` order is `HOME, VIDEO, PROJECT, TELEMETRY, OVERLAY, EXPORT`. `UIOrchestrator.show(step)` is the only way to change page. `canNavigateTo` decides from the project's data: PROJECT and TELEMETRY need a project, OVERLAY and EXPORT need telemetry. The navigation bar steps are clickable and disabled by the same rule.

```mermaid
stateDiagram-v2
    [*] --> Home
    Home --> MediaSelector: New Project
    Home --> Overlay: Open Project, has telemetry
    Home --> ProjectConfig: Open Project, otherwise
    MediaSelector --> ProjectConfig: video chosen or skipped
    ProjectConfig --> TelemetrySelector: Next
    TelemetrySelector --> Overlay: parse OK
    Overlay --> Export: placeholder page
```

- Pages are not cached. `show` closes the current page, then creates the next one, so all state must live in `Project` and only one player uses the `VideoEngine` at a time.
- `Navigable.setOrchestrator()` runs after `initialize()`, so the orchestrator is null inside `initialize()`. Pages that own players or timers release them in `Navigable.close()`.
- Load files with `UIOrchestrator.runInBackground`; it shows "Loading..." and reports errors. Never load a video while a page is playing one.
- `Overlay.fxml` is only an empty shell; the editor UI is built in Java in `overlay/view`. The other pages are real FXML.

### Telemetry

```mermaid
classDiagram
    class TelemetryParser { <<interface>> +parse(Path) Telemetry }
    TelemetryParser <|.. BinParser
    TelemetryParser <|.. TLogParser
    TelemetryParser <|.. CsvParser
    TelemetryLoader ..> TelemetryParser : picks by extension
    class Telemetry {
        -EnumSet~TelemetryCapability~ capabilities
        +ContinuousTimeSeries roll, altitude, ...
        +DiscreteTimeSeries armed, flightMode
        -Home home
    }
    TimeSeries <|-- ContinuousTimeSeries
    TimeSeries <|-- DiscreteTimeSeries
    Telemetry *-- ContinuousTimeSeries : NONE / LINEAR / ANGLE interpolation
    Telemetry *-- DiscreteTimeSeries : last value holds
    Telemetry --> TelemetryCapability
```

- All telemetry time is **microseconds**; video time is **seconds** (double). Telemetry time = `getStartTimeUs()` + video time + `syncOffsetMs`, so offset 0 means the log and the video file start together.
- Parsers record values with `Telemetry.add(capability, series, timeUs, value)`, which also marks the capability as available (null values are skipped). Widgets are offered only for available capabilities.
- `sample()` keeps a moving cursor, so series are stateful, not thread-safe, and need samples added in time order.
- `BinParser` reads fields by name from the log's own FMT records. An empty channel usually means a field was renamed in that firmware. Only the first battery, GPS, etc. is read. Assumptions are marked `ASSUMPTION` in the code.
- `TLogParser` reads MAVLink 1 and 2, checks each packet's CRC and skips damaged bytes. Flight mode names are shared with `BinParser` through `Vehicle`.
- `CsvParser` matches normalized header aliases. Time headers ending in `us` are microseconds, all others seconds. The mapping wizard described in `doc/` does not exist.

### Overlay editor

```mermaid
classDiagram
    OverlayEditorView *-- EditorState : selection, grid, snap
    OverlayEditorView --> OverlayDocument : from the project
    OverlayEditorView *-- CommandStack
    OverlayEditorView *-- WidgetRegistry
    OverlayEditorView *-- OverlayCanvas
    OverlayEditorView *-- TelemetrySynchronizer
    OverlayEditorView *-- Player
    OverlayDocument *-- WidgetInstance : index 0 is the front layer
    WidgetInstance : style id, changed properties
    WidgetInstance --> TelemetryCapability : looks up its WidgetType
    CommandStack o-- Command
    WidgetRegistry o-- WidgetType
    WidgetType o-- WidgetStyle : first is the default
    WidgetRegistry --> StyleFamily : asks each for styles of a Subject
    StyleFamily <|.. GlassFamily : and nine more, one per StyleCategory
    StyleFamily ..> WidgetStyle : creates
    WidgetStyle <|.. BaseStyle : size, opacity, shadow
    BaseStyle *-- Panel : background, border
    BaseStyle <|-- TextStyle
    BaseStyle <|-- MapStyle
    BaseStyle <|-- AttitudeStyle
    BaseStyle <|-- GaugeStyle : and the other drawings
    BaseStyle --> Reading : formats the value
    Reading <|.. NumberReading
    Reading <|.. AttitudeReading
    Reading <|.. StatusReading
    Reading <|.. PositionReading
    WidgetStyle --> StyleProperty : offers
    StyleProperty --> Section : grouped in the inspector
    WidgetRenderer ..> WidgetStyle : paints to an image
```

- `WidgetType` is the stateless definition (how to sample the value, and its styles); `WidgetInstance` is a placed widget. They are joined by `TelemetryCapability`, so there can be only **one widget type per capability**; the registry throws on duplicates.
- Instance x/y are normalized 0..1 across the free space (canvas size minus widget size), so layouts survive resizing.
- Document edits should go through `CommandStack` to be undoable. Only list changes and selection changes refresh the canvas automatically; property changes appear on the next synchronizer tick, and undo/redo refreshes the canvas and inspector explicitly.
- Values are recorded in metric. `UnitSystem` converts by unit text (`m`, `m/s`) just before rendering. A `NumberProperty` with a `unit` is part of a scale: its default follows the unit system in round numbers, so always read settings with `StyleInput.get`.
- Styles draw with Java2D in units of a 1080 px high video and never touch JavaFX. `WidgetRenderer` scales them to any resolution on any thread, so export must reuse it. `WidgetView` shows the image in the editor.
- A `WidgetStyle` lists its `StyleProperty` settings; `InspectorPanel` groups them by `Section` (the part of the widget they change) and `PropertyRow` builds the control. No UI code is needed for a new property, only for a new kind of property. Settings that have no effect at the moment are hidden: a style says so in `contentApplies`, which must depend on settings only, never on the telemetry value.
- Background, border and shadow belong to `BaseStyle` and are the same for every style. Never draw your own plate behind the content; choose a `PanelLook`. The owner could not find the background opacity before, so keep it easy to find.
- Ten `StyleCategory` values, each with one `StyleFamily` in `overlay/style`; classes start with the name of their category. Each family returns the styles for a `Subject` (kind of value, reading, icon, usual limits), the best one first, and must cover every kind (tested). The tray's Style filter adds `WidgetType.firstStyle(category)`; the tray shows names only, because the owner does not want previews there. `StyleGallery` shows previews by category. "Use ... for all widgets" changes only the style, as one undo step.
- The selected widget has no border or other mark on the video. The owner does not want one; the inspector shows what is selected.
- `POSITION` and `MAP` are derived from latitude and longitude: parsers record positions with `Telemetry.addPosition`, and `hasCapability` reports both. `Telemetry.getRoute()` is the simplified flown path in metres that `MapStyle` draws. The map has no background imagery; most map styles are `MapStyle` with another `MapLook`.
- `WidgetInstance.properties` stores only changed values, by property key. Styles that use the same key share the user's value when the style is switched, so use a different key when that makes no sense. Style ids and property keys are saved in project files; do not rename them.
- A `Reading` turns the raw value into what is shown and is shared by all styles of a widget. Every number needs its own multiplier and offset (`Adjustment`) in the "Value correction" section of every style; `StyleFamilyTest` checks this. `StatusReading` decides the colour of states such as flight modes.
- 100 % size is the size that suits the widget on the video, and `WidgetType.x/y` is where it belongs: attitude in the middle, speed left, height right, heading at the top, states in the upper corners, battery bottom left. `WidgetPlacer` moves new widgets to the nearest free place.
- `NaN` or `null` means "no value": text shows `--`, and graphical styles must show it as well.

**Look of the widgets** (the owner's wish; separate from the app's own plain theme): modern, aesthetic and mature, every category clearly different, one accent colour per category, green/amber/red only for states and levels. The soft blurred shadow is off by default; the owner wants users to turn it on themselves. No hard dark outlines around text or lines, and no square outlines around widgets. No neon, bezels, blinking or decoration without meaning. Coloured limits are off by default for speed and height, because only the user knows the limits of the aircraft. Without a value, never draw something that looks real, such as a needle at zero or a level horizon. Reuse `Drawing`, `Lettering` (digits of equal width, `fitting` for long text), `Icon`, `Limits`, `LevelColors` and `StateColors`. Fonts are SIL OFL, with their licences in `resources/fonts`.

**Adding a style:** extend `BaseStyle` (or `TextStyle`, `MapStyle`, `AttitudeStyle`) and return it from its family. Keys that only this style has are `key(ID, "name")`. `StyleFamilyTest` checks every style: missing values, extreme settings, and that every offered setting changes the picture.

**Adding a widget:** add a line to `WidgetRegistry.BUILT_IN` with `number(...)`, `status(...)` or one of the other helpers there. A new capability also needs the enum value, a `Telemetry` series and parser support. `WidgetRegistryTest` fails if a capability has no widget.

### Playback and threading

```mermaid
sequenceDiagram
    participant FX as JavaFX thread
    participant D as video-decoder thread
    participant A as audio-playback thread
    FX->>D: seek
    D->>FX: exact frame for that time
    FX->>A: play from the same time
    A->>FX: sound has started, start the clock
    loop each AnimationTimer pulse
        FX->>FX: Player advances currentTime
        FX->>FX: show the newest frame that is due
        FX->>FX: TelemetrySynchronizer samples, OverlayCanvas renders
    end
```

- `Player` is the only clock. Use it from the JavaFX thread and bind to `currentTimeProperty` and `playingProperty`. `VideoPlayer` adds picture and sound; `ClockPlayer` is for projects without a video.
- `TimelineSlider` is the shared seek bar for any `Player`. `PlaybackBar` is the player row of the overlay editor. `PlayerButtons` makes the play and mute buttons for both player pages.
- All icons are in `Symbol`; `SymbolButton` shows one with a tooltip and also works in FXML. Dialogs need `Dialogs.applyTheme`, because they are windows of their own.
- `VideoEngine` is synchronized and decodes a preview scaled to at most 720 px high. `grabFrameAt` returns the exact frame, by decoding forward from an earlier keyframe. Export will need its own full-resolution path. `AudioEngine` opens a separate grabber on the same file.
- `VideoEngine` belongs to `ProjectManager`; `VideoPlayer.dispose()` stops its threads but leaves the engine open.
- `VideoStage` is the shared video view: `showFrame` draws a frame, `apply(VideoInfo)` applies rotation, opacity and colour, and `widgetLayer` always matches the box around the rotated video. Widgets go in that layer.

## Known issues (checked 2026-12-23; remove entries as they are fixed)

- **Export is not implemented:** the Export page only says so.
- `TLogParser` has only been tested with generated files, not with a log from a real ground station.
- The default range of the voltage widget (9.9 to 12.6 V) fits a 3S battery; the cell count is not detected.
- `BinParser` assumes RSSI is a fraction from 0 to 1. The sample log has no RSSI, so this is unverified.

## Design intent

`doc/ardutelemoverlay.md` (user flow) and `doc/ardutelemoverlayTECH.md` (architecture) describe the target, not the current code; names such as `TelemetryFrame`, `OverlayEngine` and `ExportManager` do not exist. The principles to keep:

- One `Project` holds all state and is saved as JSON.
- Parsers normalize every format, so nothing downstream knows the source format.
- One renderer should serve both preview and export. `WidgetRenderer` is that renderer; the video picture itself (rotation, colour) is still only drawn by JavaFX.

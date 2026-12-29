# Overlay

The largest module: what widgets are, how they are drawn, and the editor.

| Package | Content |
|---|---|
| `overlay` | `WidgetRegistry`, the list of all widgets, `WidgetLibrary`, the downloaded ones, and `OverlayPainter`, which draws them for the export |
| `overlay.model` | What is saved: `OverlayDocument`, `WidgetInstance`, `UnitSystem` |
| `overlay.widget` | What a widget and a style are, `WidgetRenderer`, `Placement` |
| `overlay.style` | What all styles share |
| `overlay.style.json` | Reads widget files and draws them. `Parts` lists what a file can put into a widget |
| `overlay.editor` | The editor page and its undo commands |

## Widgets and styles

```mermaid
classDiagram
    WidgetRegistry o-- WidgetType
    WidgetRegistry --> JsonStyles : asks for the styles of a Subject
    WidgetType o-- WidgetStyle : first is the default
    WidgetInstance : style id, changed properties
    WidgetInstance --> TelemetryCapability : finds its WidgetType
    JsonStyles o-- StyleFile : one for each widget file
    StyleFile ..> JsonStyle : creates
    WidgetStyle <|.. BaseStyle : size, opacity, shadow
    BaseStyle *-- Panel : background, border
    BaseStyle <|-- JsonStyle
    JsonStyle *-- Part : text, ring, tape, map and more
    Part --> Reading : formats the value
    Reading <|.. NumberReading
    Reading <|.. AttitudeReading
    Reading <|.. StatusReading
    Reading <|.. PositionReading
    Reading <|.. PictureReading
    WidgetStyle --> StyleProperty : offers
    StyleProperty --> Section : grouped in the inspector
    WidgetRenderer ..> WidgetStyle : paints to an image
```

- `WidgetType` describes a kind of widget. `WidgetInstance` is one that the user placed. They belong together by their
  `TelemetryCapability`, so there is **one type for each capability**.
- **Every style is a widget file.** Java has no class for a single style, only the parts that files put together.
- A `Subject` says what is to be shown: the kind of value, its reading, icon and usual limits.
- `resources/gallery.json` lists the styles for each kind of value, in the order of the gallery. The first one of a
  category is used for new widgets, and `first` names another one for single widgets. Every category needs at least one
  style for every kind, except for `MESSAGE`, `STICKS`, `CHANNELS`, `SURFACES` and `WAYPOINT`. These have Glass, Minimal
  and HUD, and the gallery offers only the categories that a widget has.
- A `Reading` turns the raw value into what is shown. Every number has a multiplier and an offset (`Adjustment`), so
  users can correct it. The offset is in the unit that is shown, such as feet. Corrected directions stay from 0 to 360,
  and roll from -180 to 180.
- `WidgetInstance.properties` holds only what the user changed. Styles that use the same key share the value when the
  user switches between them. Use another key where that makes no sense.
- `PictureReading` is for values without a text, such as the map, the sticks and the channels.
- An empty text means that there is nothing to show now, such as between two messages. `BaseStyle` then draws nothing. The
  editor shows `--` instead, so that the widget can be moved.
- `NaN` and `null` mean "no value". Show `--`, and never something that looks real, such as a needle at zero.

## Widget files

A widget file describes one style as JSON. `StyleFile` reads it and refuses everything it does not know.

| Field | Meaning |
|---|---|
| `format` | What the app must understand, now 1. Apps read this and all lower formats, up to `StyleFile.FORMAT` |
| `id` | The style id, which is also the name of the file. It never changes |
| `version` | Rises with every change of a published file |
| `kinds` | The kinds of value that the style suits |

- The files that come with the app are in `resources/widgets`. Downloaded ones are in `.widget-overlay/widgets` in the
  home folder, as `id.json`.
- `WidgetLibrary` checks a file before it is saved and each time it is loaded. It builds the style and draws it with and
  without a value for everything it suits. A bad file is skipped with a WARN in the log, and the built-in style is used.
- A downloaded file counts only if its version is higher than the built-in one. It takes the place of that style. A new id
  comes after the other styles of its category.
- `StyleFile` limits the depth and the number of parts. A check that takes longer than 10 seconds fails.
- A `WidgetRegistry` changes only with `refresh`. The editor calls it after a download. An export keeps its widgets.
- A project may use a style that is not installed. The standard style is shown, and the project keeps the id.

## Drawing

- Styles draw with Java2D, in units of a video that is 1080 pixels high, and never use JavaFX. `WidgetRenderer` scales
  them to any size on any thread.
- `BaseStyle` draws background, border and shadow. A file only describes its content and its `panel`. **Never put a
  plate of your own behind the content.**
- Read settings with `StyleInput.get`, never their default. The defaults of scales follow the unit system.
- `applies` in a file hides settings that change nothing at the moment. It may depend on other settings and on whether
  the log has the data (`HAS_WAYPOINTS`, `HAS_WANTED`), but never on a value that changes during playback, or controls
  would come and go.
- Every colour has an opacity slider, so respect the alpha of colours. Blend with `Drawing.mix`, and draw lines made of
  overlapping parts with `Drawing.joined`.
- `Lettering` switches to Noto Sans for text that its font cannot show, such as Cyrillic. None of the
  fonts has Chinese.
- Reuse `Drawing`, `Lettering` (digits of equal width, `fitting` for long text), `Icon`, `Limits`, `LevelColors` and
  `StateColors`.

**Flipping.** `WidgetRenderer` mirrors the whole widget. `Lettering` and `Icon` turn themselves back so that they stay
readable. A value with its unit, arrows and compass parts beside a value need `Drawing.unflipped`. Write `"flip": false`
in the file if a mirrored widget would show wrong data, like a map or a
horizon, or if it is symmetric.

**Rotation.** The image grows to the box around the rotated widget. The shadow still falls down.

## Position

- `x` and `y` of a widget run from 0 to 1 across the free space, which is the size of the video minus the size of the
  widget. Layouts therefore fit any resolution. Values from -0.75 to 1.75 are allowed, and the widget is then partly
  outside. **Always convert with `Placement`.**
- `WidgetType.x` and `y` are where a widget belongs. `WidgetPlacer` moves new ones to the nearest free place.

## The editor

```mermaid
classDiagram
    OverlayEditorView *-- EditorState : selection, grid, snap
    OverlayEditorView --> OverlayDocument : from the project
    OverlayEditorView *-- CommandStack
    OverlayEditorView *-- OverlayCanvas
    OverlayEditorView *-- TelemetrySynchronizer
    OverlayEditorView *-- Player
    OverlayDocument *-- WidgetInstance : index 0 is the front layer
    CommandStack o-- Command
```

- Every change to the document goes through `CommandStack`, so that it can be undone. This includes the sync
  and the unit system.
- Changes to the list and the selection refresh the canvas at once. Changed properties appear with the next tick of
  `TelemetrySynchronizer`. Undo and redo refresh canvas and inspector themselves.
- `OverlayEditorView` takes the undo and redo keys before a text field can. It moves the focus to the canvas first, so
  that text still being typed is stored as its own step.
- `LogTimeline` only shows the sync. The offset that `SyncPanel` shows is that of the trimmed video, as the bars are.
- The document lives as long as the project, but every visit builds a new editor. Listen to the document only through
  weak listeners, and keep the listener itself in a field.
- `WidgetsPanel` lists all widgets. Those without data in the log come last, grey, and cannot be added.
- `InspectorPanel` groups the settings of a style by `Section`, and `PropertyRow` builds the control. A new setting needs
  no code in the editor, only a new *kind* of setting does.
- `Snapper` finds the line at which a dragged widget stops. It lines up what the user sees
  (`WidgetRenderer.visibleSize`), not the image with its transparent margin.

# Overlay

The largest module: what widgets are, how they are drawn, and the editor.

| Package | Content |
|---|---|
| `overlay` | `WidgetRegistry`, the list of all widgets, and `OverlayPainter`, which draws them for the export |
| `overlay.model` | What is saved: `OverlayDocument`, `WidgetInstance`, `UnitSystem` |
| `overlay.widget` | What a widget and a style are, `WidgetRenderer`, `Placement` |
| `overlay.style` | What all styles share |
| `overlay.style.glass`, `.minimal`, `.arc`, `.cards`, `.launch`, `.broadcast`, `.racing`, `.cockpit`, `.classic`, `.hud` | The styles of one category each |
| `overlay.editor` | The editor page and its undo commands |

## Widgets and styles

```mermaid
classDiagram
    WidgetRegistry o-- WidgetType
    WidgetRegistry --> StyleFamily : asks each for styles of a Subject
    WidgetType o-- WidgetStyle : first is the default
    WidgetInstance : style id, changed properties
    WidgetInstance --> TelemetryCapability : finds its WidgetType
    StyleFamily <|.. GlassFamily : and nine more, one per StyleCategory
    StyleFamily ..> WidgetStyle : creates
    WidgetStyle <|.. BaseStyle : size, opacity, shadow
    BaseStyle *-- Panel : background, border
    BaseStyle <|-- TextStyle
    BaseStyle <|-- MapStyle
    BaseStyle <|-- AttitudeStyle
    BaseStyle --> Reading : formats the value
    Reading <|.. NumberReading
    Reading <|.. AttitudeReading
    Reading <|.. StatusReading
    Reading <|.. PositionReading
    WidgetStyle --> StyleProperty : offers
    StyleProperty --> Section : grouped in the inspector
    WidgetRenderer ..> WidgetStyle : paints to an image
```

- `WidgetType` describes a kind of widget. `WidgetInstance` is one that the user placed. They belong together by their
  `TelemetryCapability`, so there is **one type for each capability**.
- A `Subject` tells a family what is to be shown: the kind of value, its reading, icon and usual limits. The family
  returns its styles for it, the best one first. Every family must have one for every kind.
- A `Reading` turns the raw value into what is shown. Every number has a multiplier and an offset (`Adjustment`), so
  users can correct it. The offset is in the unit that is shown, such as feet. Corrected directions stay from 0 to 360,
  and roll from -180 to 180.
- `WidgetInstance.properties` holds only what the user changed. Styles that use the same key share the value when the
  user switches between them. Use another key where that makes no sense.
- `NaN` and `null` mean "no value". Show `--`, and never something that looks real, such as a needle at zero.

## Drawing

- Styles draw with Java2D, in units of a video that is 1080 pixels high, and never use JavaFX. `WidgetRenderer` scales
  them to any size on any thread.
- `BaseStyle` draws background, border and shadow. A style only draws its content and chooses a `PanelLook`. **Never
  draw a plate of your own behind the content.**
- Read settings with `StyleInput.get`, never their default. The defaults of scales follow the unit system.
- `contentApplies` hides settings that change nothing at the moment. It may depend on other settings, but not on the
  telemetry value, or controls would come and go during playback.
- Every colour has an opacity slider, so respect the alpha of colours. Blend with `Drawing.mix`, and draw lines made of
  overlapping parts with `Drawing.joined`.
- `Lettering` switches to Noto Sans for text that its font cannot show, such as Cyrillic. None of the
  fonts has Chinese.
- Reuse `Drawing`, `Lettering` (digits of equal width, `fitting` for long text), `Icon`, `Limits`, `LevelColors` and
  `StateColors`.

**Flipping.** `WidgetRenderer` mirrors the whole widget. `Lettering` and `Icon` turn themselves back so that they stay
readable. A value with its unit needs `Lettering.drawWithUnit` to keep its order. Arrows and compass parts beside a value
need `Drawing.unflipped`. Return false from `canFlip` if a mirrored widget would show wrong data, like a map or a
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
- `InspectorPanel` groups the settings of a style by `Section`, and `PropertyRow` builds the control. A new setting needs
  no code in the editor, only a new *kind* of setting does.
- `Snapper` finds the line at which a dragged widget stops. It lines up what the user sees
  (`WidgetRenderer.visibleSize`), not the image with its transparent margin.

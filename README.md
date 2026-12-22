# telemetry-overlay

`telemetry-overlay` is a small application for displaying ArduPilot telemetry data as an on-screen overlay.

## Projects

A project is one JSON file holding the video and telemetry paths, trim and colour
settings, the placed widgets, and the telemetry offset. Use **Save Project** in the
top bar, and **Open Project** on the home page to continue later. The video and
telemetry files are referenced, not copied, so keep them where they are.

After the first save, changes are saved to the same file automatically.

## Adding a widget or style

Widgets are listed in `BUILT_IN` in `overlay/widget/WidgetRegistry`. Their looks are in
`overlay/style`, with one `...Family` class for each of the ten style categories. To add a
new look, extend `BaseStyle` and return it from its family. The settings it declares
appear in the properties panel automatically. Only widgets
whose data exists in the loaded telemetry are offered in the editor.

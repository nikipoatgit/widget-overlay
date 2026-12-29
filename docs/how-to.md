# How to

Each recipe ends with the tests that prove it works.

## Add a widget for a value that is already read

1. Add a line to `BUILT_IN` in `overlay/WidgetRegistry`, with `number(...)`, `state(...)`, `scaled(...)` or one of the
   other helpers there.
2. Choose the place where a pilot would look for it.

It gets a style in every category without extra work. Tests: `WidgetRegistryTest`, `BuiltInStylesTest`.

## Read a new value

1. Add it to `TelemetryCapability`.
2. Add a time series to `Telemetry` with the right interpolation: `LINEAR` for quantities, `ANGLE` for directions,
   `NONE` for counts.
3. Fill it in each parser whose format has it, with `Telemetry.addExtra`, which keeps the start of the log. For CSV files, add it to `CsvField` with its usual
   column names, and to `CsvParser.add`.
4. Add a widget as described above. `WidgetRegistryTest` fails until every capability has one.
5. Raise the version of the project file, because older apps do not know the new name. See
   [Releasing](releasing.md#the-project-file).

Tests: extend the test of each parser you changed.

## Add a style

A style is one JSON file. Java is only needed for a new kind of part.

1. Copy the most similar file in `resources/widgets` and give it a new `id`, which will never change and is also the name
   of the file. Begin it with the category, such as `glassRing`. Set `version` to 1.
2. Change `name`, `kinds`, `settings` and `content`. Keys that only this style has begin with its id: `glassRing.width`.
   `Parts` lists what `content` may use, and the comment of each part explains its fields. The app names the field if
   there is a mistake.
3. Add the id to `resources/gallery.json` for each of its kinds, at the position it should have in the gallery.
4. Look at it with a normal value, without a value, flipped, very small, very large, and half see-through.

Tests: `BuiltInStylesTest` finds the style by itself. It checks missing values and extreme settings, and that every setting
changes the picture. `WidgetRegistryTest` compares `gallery.json` with the files.

For a new part, implement `Part` in `overlay.style.json` and add a line to `Parts`. Older apps cannot show a downloaded
widget that uses it. So raise `StyleFile.FORMAT` with the release that brings the part, and write the new number as
`format` in the files that use it. Older apps then skip them.

## Publish a widget

Users can download widgets without a new release. Apps read the folder `widgets` of the branch `main`, so a widget is
published as soon as it is merged.

1. Copy the widget file to `widgets/<id>-<version>.json`. Start with version 1 for a new id. For a better version of a
   widget, raise `version` in the file. The id begins with a small letter and has only letters and digits, and the file
   has at most 64 KB.
2. **Never change or delete a published file**, not even a space. Make a new version instead.
3. Get the checksum with `sha256sum widgets/<id>-<version>.json`.
4. Add an entry to `widgets/index.json`, or change the one with this id. There is only one for each id:

   ```json
   {"id": "glassRing", "name": "Ring", "file": "glassRing-2.json", "version": 2, "sha256": "...", "format": 1,
    "kinds": ["RANGE", "BATTERY"]}
   ```

   `name`, `format` and `kinds` are the same as in the file.
5. Run `./gradlew test --tests '*PublishedWidgetsTest'`. It checks every entry and draws every widget.
6. Copy a better version of a built-in widget to `resources/widgets/<id>.json` too, so that the next release brings it.
   `PublishedWidgetsTest` fails if you forget it.

## Add a setting to a style

Add it to `settings` in the file and use it in `content` with `$` and its key. The inspector shows it by itself. Hide it
with `applies` while it has no effect.

## Save something new in the project

Add a property with getter and setter to `Project`, `VideoInfo`, `OverlayDocument`, `ExportSettings` or
`WidgetInstance`. Give it a default that suits existing projects. Then follow
[Releasing](releasing.md#the-project-file). Tests: extend `ProjectStoreTest`.

## Add a preference for the whole app

Add a property to `Settings` and a `createSwitch` line to `SettingsDialog`. Never rename its key. Tests: `SettingsTest`.

## Support another log format

1. Implement `TelemetryParser` in `telemetry.parser`. Throw `ParserException` with a message that a pilot understands.
2. Add the extension to `TelemetryLoader`, and to `TELEMETRY` in `FileDialogs`.
3. Add a small real file to `src/test/resources`, and test values that you checked with another program.

## Recognise more columns of CSV files

Add the name to its value in `CsvField`, in lower case letters and digits only and without the unit. Never add it to the
first list, which is for projects of version 1.0. A new unit goes to `CsvUnit` with the ways it is written. Tests:
`CsvTableTest`.

## Add a page

1. Add a step to `WizardStep`, and decide in `UIOrchestrator.canNavigateTo` when it is allowed.
2. Add the FXML file and its name in `UIOrchestrator.fxmlFor`.
3. Write the controller in `ui.page`. It implements `Navigable`.
4. Add the step to the navigation bar.

## Add a codec or a file format for the export

Extend `VideoCodec` or `FileFormat` in `export.model`. `ExporterTest` exports with each combination. Play the file in at
least two players, one of them the standard player of a system.

## Change the documentation

The website is made from `docs/`, and the pages about the code from the comments in it. Add a new page to a list in
`docs/index.md`. Look at the result before you hand it in:

```bash
pip install -r docs/requirements.txt
sphinx-build -W -c docs . docs/_build    # then open docs/_build/index.html
doxygen                                  # then open build/docs/html/index.html
```

GitHub publishes both when somebody chooses **Actions > Documentation > Run workflow**.

# How to

Each recipe ends with the tests that prove it works.

## Add a widget for a value that is already read

1. Add a line to `BUILT_IN` in `overlay/WidgetRegistry`, with `number(...)`, `state(...)`, `scaled(...)` or one of the
   other helpers there.
2. Choose the place where a pilot would look for it.

It gets a style in every category without extra work. Tests: `WidgetRegistryTest`, `StyleFamilyTest`.

## Read a new value

1. Add it to `TelemetryCapability`.
2. Add a time series to `Telemetry` with the right interpolation: `LINEAR` for quantities, `ANGLE` for directions,
   `NONE` for counts.
3. Fill it in each parser whose format has it, with `Telemetry.add`. For CSV files, add it to `CsvField` with its usual
   column names, and to `CsvParser.add`.
4. Add a widget as described above. `WidgetRegistryTest` fails until every capability has one.
5. Raise the version of the project file, because older apps do not know the new name. See
   [Releasing](releasing.md#the-project-file).

Tests: extend the test of each parser you changed.

## Add a style

1. Extend `BaseStyle`, or `TextStyle`, `MapStyle` or `AttitudeStyle`, in the package of its category. Begin the name with
   the category, such as `GlassRingStyle`.
2. Give it an id that will never change. Create keys that only this style has with `key(ID, "name")`.
3. Return it from the family of the category, at the position it should have in the gallery.
4. Look at it with a normal value, without a value, flipped, very small, very large, and half see-through.

Tests: `StyleFamilyTest` finds the style by itself. It checks missing values and extreme settings, and that every setting
changes the picture.

## Add a setting to a style

Create a `StyleProperty` with a `Section`, return it from `contentProperties`, and read it with `StyleInput.get`. The
inspector shows it by itself. Hide it in `contentApplies` while it has no effect.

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

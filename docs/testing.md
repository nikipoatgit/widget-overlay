# Testing

## What the automatic tests cover

`./gradlew test` checks parsers, time series, project files, settings, widget placement, all styles, the video reader and
the export of small clips it creates itself. `ArchitectureTest` checks the packages, and
`PublishedWidgetsTest` the widgets in the folder `widgets`.

**The user interface has no automatic tests.** Mouse, keyboard, playback and sound must be tried by hand with the lists
below.

Write a test for everything that is not user interface. For a bug, first write a test that fails because of it, and then
fix it. Name tests after what should happen, such as `failedSavingKeepsTheOldFile`.

- Compare with values from another source, not with what the code returned.
- Use `@TempDir` for files, and never the settings of the person who runs the tests. `SettingsTest` shows how.
- Do not test by exact pixels. Drawing differs a little between systems.

## Before you hand in a change

1. `./gradlew spotlessApply` and then `./gradlew build` succeed, without new warnings.
2. You started the app and used what you changed.
3. You tried the part of the list below that belongs to it.
4. Documentation and `CHANGELOG.md` are up to date.

| Changed | Try by hand |
|---|---|
| Parser | Open a real log. Compare height, speed, mode and voltage at two moments with another program |
| CSV columns | Open a `.csv` file. Change columns and units with the mouse and with the keyboard, cancel, and open it. Save, close and open the project: it must not ask again |
| Style or widget | With a value, without one, flipped, turned, at 20 % and 500 %, on a bright and a dark video. Compare the editor with an export |
| Editor | Drag, snap, undo and redo, delete, change the order of layers. Undo must restore exactly what was there |
| Sync | Match an event, enter an offset and a speed, turn the mouse wheel over both, undo each. Move the video before and behind the log. Export, and compare a moment with the editor |
| Video or sound | Seek to several places, play to the end, trim, mute. Try a phone video that is stored rotated |
| Project file | Save, close, open. Open a project of the last release |
| Export | One export with the graphics card and one with the processor. Check the length, sound at the end, and widgets against the editor |
| Looking for updates | Set `version` to `0.9.0` for a moment and start the app: the bell appears and opens the download page. Without internet, and with the setting off, nothing appears |
| Download of widgets | Publish a widget on a test address: the bell offers it, and after the click it is in the gallery of the open project and still there after a restart. Without internet, the panel says that it failed |
| Page or theme | Smallest window size, keyboard only, long file names |

## Before a release

Do this with the **installed** app of each system, not with `./gradlew run`. An installed app has its own Java, no console
and other folders.

- [ ] Installs, and starts from the menu. Icon and version are right
- [ ] Installs over the last release. Settings and recent projects are still there
- [ ] New project with video and log. The recent projects list shows it after saving
- [ ] New project without a video
- [ ] Opens a project of the last release, and one from every older format version
- [ ] Opens a `.bin`, a `.tlog` and a `.csv` file
- [ ] Shows a clear message for a damaged file, and for a project whose video was moved
- [ ] Playback with sound stays together with the widgets for five minutes
- [ ] Widgets from at least three categories look the same in editor and export
- [ ] Export as MP4 with H.264 and H.265, with the graphics card and with the processor
- [ ] The exported file plays in the standard player of the system
- [ ] Cancelling an export leaves no file behind
- [ ] Paths with spaces and letters such as `ü` or `न` work
- [ ] Uninstalls, and the user's projects are still there

Write down which systems and graphics were tested, and put the rest in [Known issues](known-issues.md).

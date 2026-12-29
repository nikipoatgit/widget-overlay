# Contributing

Thank you for helping. Start with [Getting started](docs/getting-started.md) and [Architecture](docs/architecture.md). All
other pages are listed in the [documentation](docs/README.md).

## How to hand in a change

1. Create a branch from `main`, such as `fix-csv-time`.
2. Make one change. Small changes are reviewed sooner. For something large, open an issue first.
3. Follow the [checklist](docs/testing.md#before-you-hand-in-a-change).
4. Open a pull request. Say what changed and how you tested it, and add a picture if it can be seen.

GitHub checks nothing by itself. Before a merge, the maintainer starts **Actions > Build** for the branch, and it must be
green on Linux, Windows and macOS.

## Code

| Do | Do not |
|---|---|
| Give a class one clear job | Copy code. Extend or share what exists |
| Write what is needed now | Add options, layers or placeholders for later |
| Delete code that is not used any more | Comment it out |
| Test everything that is not user interface | Change a parser without a test |
| Put code in the package where it [belongs](docs/architecture.md#packages) | Loosen `ArchitectureTest` to get it past |
| Show users a clear message when a file is bad | Add security measures. This is a simple app that runs on one computer. The exception is what it [loads from the internet](docs/modules/ui.md#notices) |
| Explain in a comment why something is unusual | Describe in a comment what the code already says |
| Do slow work with `runInBackground` | Block the JavaFX thread |
| Update the documentation with the code | Rename style ids, property keys or saved enum values |

Use Java's `Path` for files, never text with `/` or `\`. Do not use anything that only one system has without another way for
the others.

A new library needs a good reason. Its licence must fit GPLv3, and it must work on all three systems.

## Look of the app

White, flat and quiet, as simple as the tools of Google and Apple. When unsure, choose the plainer option.

- Use only the colours at the top of `css/theme.css`. Blue marks the keyboard focus and nothing else.
- Controls are flat and grey, without borders. Space or thin lines separate areas, never boxes inside boxes.
- No gradients and no decoration.
- Prefer a good default to another option.
- The navigation bar has only text, and no toggles. The only icon is the bell, which is there only while there is a notice.
  General preferences belong in the settings dialog. The alignment aids
  are above the video, because they are needed often.
- The selected widget has no border or mark on the video. The inspector shows what is selected.
- The widget tray shows names only. Pictures of styles are in the gallery.

## Look of the widgets

This is separate from the plain look of the app. Widgets are modern and mature.

- Categories are clearly different from each other, and each has one accent colour.
- Green, amber and red are only for states and levels.
- No hard dark outlines around text and lines, no square outlines around widgets, no neon, bezels, blinking or decoration
  without meaning.
- The shadow is off until the user turns it on.
- Coloured limits for speed and height are off, because only the user knows the limits of the aircraft.
- Fonts must have the SIL Open Font License. Put the licence beside the font in `resources/fonts`.

## Texts

Use short sentences and simple words that a pilot knows. Say what happened and what to do: "This project was saved with a
newer version of the app. Update the app to open it."

## Licence

The project is licensed under the [GPLv3](LICENSE), and so is what you contribute.

# Documentation for developers

For everyone who works on this app. To use it, read [Install the app](install.md) and
[Make your first video](use.md). Read the first two pages before your first change.

| Page | Answers |
|---|---|
| [Getting started](getting-started.md) | How do I run, test and debug the app? |
| [Architecture](architecture.md) | How is the code organised, and which part may use which? |
| [Contributing](../CONTRIBUTING.md) | What are the rules, and how do I hand in a change? |
| [How to](how-to.md) | How do I add a widget, a style, a log format, a setting or a page? |
| [Testing](testing.md) | What must I test, and how? Checklists for a change and for a release |
| [Code checks](code-checks.md) | What do ArchUnit, Error Prone, Spotless and Dependabot do, and what if one fails? |
| [Releasing](releasing.md) | Version numbers, compatibility, installers, signing |
| [Known issues](known-issues.md) | What is untested or known to be wrong? |

One page for each module:

| Module | Packages | Job |
|---|---|---|
| [Project](modules/project.md) | `project`, `settings`, `util` | What the user set up, and the project file |
| [Telemetry](modules/telemetry.md) | `telemetry` | Flight logs and their values over time |
| [Media](modules/media.md) | `media` | Reading, showing and playing video and sound |
| [Overlay](modules/overlay.md) | `overlay` | Widgets, their styles, and the editor |
| [Export](modules/export.md) | `export` | Writing the finished video |
| [User interface](modules/ui.md) | `ui` | Window, pages, controls and theme |

[design/](https://github.com/nikipoatgit/widget-overlay/tree/main/docs/design) holds the original plan from before the app was written. It is history: many names in it do
not exist.

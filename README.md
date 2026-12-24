# Widget Overlay

Puts the data of an ArduPilot flight log on your flight video: speed, height, horizon, map, battery and more. Runs on
Windows, macOS and Linux.

## Install

Download the file for your computer from the [Releases page](https://github.com/nikipoatgit/widget-overlay/releases) and
open it. On Debian and Ubuntu, run `sudo apt install ./Widget-Overlay-*.deb`. Windows and macOS warn about the app,
because it is not signed; [this is how to allow it](docs/install.md#if-the-system-warns-you).

## Use

1. Choose a video and set where it begins and ends.
2. Choose the log of the flight: `.bin`, `.tlog` or `.csv`.
3. Match the two in the **Sync** tab, and place your widgets.
4. Export the video.

The [guide](docs/use.md) explains each step.

## Documentation

**[Read the documentation](https://nikipoatgit.github.io/widget-overlay/)**: how to use the app and how the code works. The
same pages are in [`docs/`](docs/README.md).

To run the app from its code, you need Java 21:

```bash
./gradlew run
```

[Contributing](CONTRIBUTING.md) explains how to hand in a change. Licensed under the [GPLv3](LICENSE).

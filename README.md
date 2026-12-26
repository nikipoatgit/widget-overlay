# Widget Overlay

Puts the data of an ArduPilot flight log on your flight video: speed, height, horizon, map, battery and more. Runs on
Windows, macOS and Linux.

<p align="center">
  <a href="test_sample/sampleTest1%20overlay.mp4"><img src="test_sample/overlay-preview.webp" width="800" alt="Flight video with widgets for speed, height, heading, battery and map"></a><br>
  <a href="test_sample/sampleTest1%20overlay.mp4">Sample video in full quality</a><br>
  <sub>Made with Widget Overlay from the <a href="test_sample/sampleVideo1.mp4">flight video</a> and <a href="test_sample/sampleLog1.bin">log</a> of <a href="https://github.com/Newaysfactory/ArdupilotTelemetryOverlay">Newaysfactory/ArdupilotTelemetryOverlay</a>.</sub>
</p>

## Install

Download the file for your computer from the [Releases page](https://github.com/nikipoatgit/widget-overlay/releases) and
open it. On Debian and Ubuntu, run `sudo apt install ./Widget-Overlay-*.deb`. Windows and macOS warn about the app,
because it is not signed; [this is how to allow it](https://nikipoatgit.github.io/widget-overlay/docs/install.html#if-the-system-warns-you).

## Use

1. Choose a video and set where it begins and ends.
2. Choose the log of the flight: `.bin`, `.tlog` or `.csv`.
3. Match the two in the **Sync** tab, and place your widgets.
4. Export the video.

The [guide](https://nikipoatgit.github.io/widget-overlay/docs/use.html) explains each step.

<p align="center">
  <a href="test_sample/overlay-editor.png"><img src="test_sample/overlay-editor.png" height="200" alt="Placing widgets on the video"></a>
  <a href="test_sample/export-settings.png"><img src="test_sample/export-settings.png" height="200" alt="Export settings"></a>
</p>

## Documentation

**[Read the documentation](https://nikipoatgit.github.io/widget-overlay/)**: how to use the app and how the code works.

To run the app from its code, you need Java 21:

```bash
./gradlew run
```

[Contributing](https://nikipoatgit.github.io/widget-overlay/CONTRIBUTING.html) explains how to hand in a change. Licensed under the [GPLv3](LICENSE).

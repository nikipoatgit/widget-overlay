# Export

Packages `export` and `export.model`.

```mermaid
flowchart LR
    R[video-reader thread: VideoEngine, ColorAdjustment] --> P[export thread: FramePainter, OverlayPainter]
    P --> E[video-encoder thread: VideoEncoder, SoundTrack]
```

| Class | Job |
|---|---|
| `Exporter` | Runs the export from start to end |
| `FramePainter` | Draws one picture: the video, then the widgets |
| `VideoEncoder` | Compresses pictures and sound with FFmpeg |
| `SoundTrack` | Reads the sound of the video |
| `VaapiDevice` | Intel and AMD graphics on Linux |
| `model.ExportSettings` | What the user chose, saved in the project |
| `model.OutputFormat` | Size, frame rate and bitrate that follow from the settings |

## Good to know

- `ExportSettings.output(...)` is used by the page and by the exporter, so the page shows what will really happen.
- The resolution is that of the whole picture. Widgets are drawn at that size. A resolution above that of the video
  gives finer widgets, and the video is enlarged.
- Recommended bitrates are those YouTube recommends for H.264. `VideoCodec.bitrateFactor` lowers them for newer codecs.
  AV1 gets at most 100 Mbit/s, because its encoder for the processor accepts no more.
- FFmpeg lists encoders that do not work on the computer. Each one is tried with a short test first. **Never offer an
  encoder without `VideoEncoder.available`.**
- Automatic tries NVIDIA, Apple, AMD and Intel, and then the processor.
- Intel and AMD use Quick Sync and AMF on Windows, and VAAPI on Linux. FFmpeg brings a libva that is too old for current
  drivers, so `Main` loads that of the system before anything else uses FFmpeg. Keep it first.
- `VideoEncoder` calls FFmpeg directly. JavaCV's recorder writes wrong sound durations in MKV and WebM, and cannot set
  the `hvc1` tag that Apple's players need.
- The video is written as `.part` and renamed when it is complete. If the old file cannot be replaced, because a player
  on Windows has it open, the new video is kept as `name (2).mp4` and the user is told.
- x264 and x265 come from the GPL version of FFmpeg. This is allowed because this project is GPLv3. It also means that
  the app cannot become closed source while it contains them.

# Media

Package `media`: video and sound.

| Class | Job |
|---|---|
| `VideoEngine` | Opens a video file and returns frames |
| `AudioEngine` | Plays the sound of the same file, with a reader of its own |
| `Player` | The clock. Bind to `currentTimeProperty` and `playingProperty` |
| `VideoPlayer` | A `Player` with picture and sound |
| `ClockPlayer` | A `Player` for projects without a video |
| `VideoInfo` | Saved settings: trim, mute, rotation, opacity, colour |
| `PixelConverter` | Scales frames and converts their colours |
| `FFmpegLog` | Writes FFmpeg's errors to the log |
| `ColorAdjustment`, `RotatedBox` | Calculations shared by editor and export |

```mermaid
sequenceDiagram
    participant FX as JavaFX thread
    participant D as video-decoder thread
    participant A as audio-playback thread
    FX->>D: seek
    D->>FX: exact frame for that time
    FX->>A: play from the same time
    A->>FX: sound has started, start the clock
    loop each AnimationTimer pulse
        FX->>FX: Player advances currentTime
        FX->>FX: show the newest frame that is due
        FX->>FX: TelemetrySynchronizer samples, OverlayCanvas renders
    end
```

## Good to know

- Use `Player` from the JavaFX thread only.
- `VideoEngine` belongs to `ProjectManager`. `VideoPlayer.dispose()` stops the threads but leaves the engine open. Only
  one page may use the engine at a time.
- The preview is at most 720 pixels high. The export opens a `VideoEngine` of its own with the size it needs.
- `grabFrameAt` returns the exact frame. It decodes forward from an earlier keyframe. In a gap without frames it returns
  the frame before the gap, but only up to about 10 seconds after that frame.
- MKV and WebM files often start slightly before time zero, and the sound may begin later than the picture. Use
  `VideoEngine.seekSound` to move to a time in the sound, not JavaCV's `setAudioTimestamp`.
- `AudioEngine` and `SoundTrack` play silence before late sound and in gaps of more than 0.1 seconds. **Change both together.**
- Interrupted recordings store no length. `VideoEngine` then reads the whole file once to find it.
- Do not use JavaCV's own colour conversion. It shifts colours, because it ignores the colour standard of the video.
- The editor shows the video with JavaFX (`VideoStage`), the export draws it with Java2D (`FramePainter`). **Change both
  together.**
- Only the FFmpeg part of JavaCV is included, for the system the app is built on. Classes that need OpenCV do not work.

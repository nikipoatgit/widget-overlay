# Changelog

What changed for users, the newest version first. [Releasing](docs/releasing.md) explains the version numbers.

## Not released yet

- The **Sync** tab shows how the video and the log lie on one time line, and the mouse wheel changes the offset
- Takeoff, landing, the first movement and throttle up can be matched too, not only arming and flight modes
- The log can run faster or slower than the video, for example for slow motion
- A bell beside **Settings** tells when a new release is available. **Look for updates** in the settings turns this off
- New and better widgets can be downloaded with the bell and used at once, without a new release
- New widgets: throttle, battery used, power, G-force, vibration, angle of attack, sideslip, GPS accuracy, height above
  ground, load and temperature of the autopilot, messages of the autopilot, RC sticks, RC channels, servo outputs, control
  surfaces, and direction and distance of the waypoint
- Maps can show the waypoints of a mission, and horizons the roll and pitch that the autopilot wants
- Airspeed, wind and climb rate also work for planes without an airspeed sensor. Estimated values are marked with "EST."
- The list of widgets also shows, in grey, those for which the log has no data
- A message names the widget styles of a project that are not installed. The project keeps them

## 1.0.0 (2026-12-25)

The first version.

- Reads ArduPilot `.bin`, `.tlog` and `.csv` logs, with or without a video
- Matches the columns and units of any `.csv` file in a dialog, filled in with the best guess
- Widgets for flight data in ten style categories, with snapping, rotation, flipping and undo
- Exports MP4, MKV, MOV and WebM, up to 4K and 144 pictures per second, with NVIDIA, AMD, Intel or Apple graphics if
  available
- The home page lists the last four projects
- Installers for Windows, macOS and Linux

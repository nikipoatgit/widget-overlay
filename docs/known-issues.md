# Known issues

Checked on 2026-12-25. Remove entries as they are fixed.

- Only Linux on Intel and AMD has been tried by hand. For the other systems, GitHub only tests that the app installs and
  starts.
- The export was tested with NVIDIA graphics, and with Intel graphics on Linux. AMD, Apple, and Intel on Windows are
  untested.
- The app does not use the proxy settings of the system, so behind a proxy it does not notice new releases.
- The download of widgets was only tested with a server on the same computer, not with the real folder on GitHub, because
  that is not on `main` yet. The notice, the panel and the message about missing styles were not tried by hand.
- A downloaded widget file that never finishes drawing is refused after 10 seconds, but keeps one processor core busy
  until the app is closed.
- HDR videos are exported as normal videos without tone mapping, so their colours look flat.
- In a video with a gap of more than 10 seconds between two pictures, a jump into the gap shows the later picture.
- AVI files that do not store the time of every picture can show a wrong one after a jump.
- A video without a stored length, such as an interrupted recording, is read completely each time it is opened.
- The start size of the window on small screens, such as 1280 x 720, is untested.
- `TLogParser` was compared with pymavlink on two real copter flights of 2015 (MAVLink 1) and three simulated ones
  (MAVLink 2). A recent real flight, and real wind and signal values, are untested.
- A `.tlog` whose ground station clock jumped during the recording can have a wrong length.
- The guesses for CSV columns were made from the usual names of other programs, not from their real files.
- The default range of the voltage widget (9.9 to 12.6 V) fits a 3S battery. The number of cells is not detected.
- The times of **Takeoff**, **Landing**, **Starts moving** and **Throttle up** in **Sync** can be wrong by a second or more,
  because they come from a quick change of height, speed and throttle. `.csv` logs need a matched throttle column for
  **Throttle up**.
- G-force comes from the slow `IMU` records, about two in a second, so short peaks are missing.
- Waypoints of a mission were tested only with invented logs, because no real log at hand has a mission.
- The `.tlog` messages for sticks, outputs, target, battery used, vibration, G-force, messages of the autopilot, angle of
  attack and sideslip were tested only with packets that follow the MAVLink definition, not with a real file.
- That the yaw stick to the right gives the higher pulse is assumed, as for ArduPilot without `RC4_REVERSED`.
- Control surfaces show the commands of the autopilot. What the servos really do is not in the log.
- Battery power is wrong if the autopilot measures the voltage wrongly. The multiplier in the settings corrects it.
- Widgets of estimated values that a project already had are not marked with "EST.", and **Reset style** removes the mark.
- `BinParser` assumes that RSSI is a fraction from 0 to 1. The sample log has no RSSI, so this is unverified.

# Known issues

Checked on 2026-12-25. Remove entries as they are fixed.

- Only Linux on Intel and AMD has been tried by hand. For the other systems, GitHub only tests that the app installs and
  starts.
- The export was tested with NVIDIA graphics, and with Intel graphics on Linux. AMD, Apple, and Intel on Windows are
  untested.
- HDR videos are exported as normal videos without tone mapping, so their colours look flat.
- In a video with a gap of more than 10 seconds between two pictures, a jump into the gap shows the later picture.
- AVI files that do not store the time of every picture can show a wrong one after a jump.
- A video without a stored length, such as an interrupted recording, is read completely each time it is opened.
- The start size of the window on small screens, such as 1280 x 720, is untested.
- `TLogParser` has only been tested with generated files, not with a log from a real ground station.
- The default range of the voltage widget (9.9 to 12.6 V) fits a 3S battery. The number of cells is not detected.
- `BinParser` assumes that RSSI is a fraction from 0 to 1. The sample log has no RSSI, so this is unverified.

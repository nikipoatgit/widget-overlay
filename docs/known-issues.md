# Known issues

Checked on 2026-12-23. Remove entries as they are fixed.

- Only Linux has been tried. The installers for Windows, macOS and Linux on ARM have not been built or tested yet.
- The export was tested with NVIDIA graphics, and with Intel graphics on Linux. AMD, Apple, and Intel on Windows are
  untested.
- HDR videos are exported as normal videos without tone mapping, so their colours look flat.
- `TLogParser` has only been tested with generated files, not with a log from a real ground station.
- The default range of the voltage widget (9.9 to 12.6 V) fits a 3S battery. The number of cells is not detected.
- `BinParser` assumes that RSSI is a fraction from 0 to 1. The sample log has no RSSI, so this is unverified.

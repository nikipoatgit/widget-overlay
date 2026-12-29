# Telemetry

Packages `telemetry` and `telemetry.parser`.

```mermaid
classDiagram
    class TelemetryParser { <<interface>> +parse(Path) Telemetry }
    TelemetryParser <|.. BinParser
    TelemetryParser <|.. TLogParser
    TelemetryParser <|.. CsvParser
    TelemetryLoader ..> TelemetryParser : picks by extension
    CsvParser --> CsvMapping : which column holds which value
    CsvTable ..> CsvMapping : suggests
    class Telemetry {
        -EnumSet~TelemetryCapability~ capabilities
        +ContinuousTimeSeries roll, altitude, ...
        +DiscreteTimeSeries armed, flightMode, message
        +ChannelLog rcChannels, servoOutputs
        -List~Waypoint~ waypoints
        -Home home
    }
    TimeSeries <|-- ContinuousTimeSeries
    TimeSeries <|-- DiscreteTimeSeries
    Telemetry *-- ContinuousTimeSeries : NONE / LINEAR / ANGLE / SIGNED_ANGLE interpolation
    Telemetry *-- DiscreteTimeSeries : last value holds
    Telemetry --> TelemetryCapability
```

## Time

Telemetry time is in **microseconds**, video time in **seconds**.

> telemetry time = `getStartTimeUs()` + offset + video time x speed

Offset and speed are in `LogSync`. With `LogSync.NONE`, the log and the video file start together.
`WidgetType.sample` does this calculation with `LogSync.logSeconds`. Do not repeat it.

## Values

- Parsers store a value with `Telemetry.add(capability, series, timeUs, value)`. This also marks the capability as
  available, and only widgets of available capabilities can be added. Null is skipped.
- **Values that version 1.0 did not read go through `Telemetry.addExtra`** or `addChannel`. They do not move
  `getStartTimeUs()`, from which the sync of saved projects counts. `BinParser` adds them after all others.
- A series shows its first value also before the time of it. Values that become known late are therefore collected with
  `NaN` while they are unknown, and added with the `addExtra` that takes a series. It adds nothing if all are unknown, so
  that the widget stays grey. This is done for the target, the wind, and angle of attack and sideslip.
- Positions go through `Telemetry.addPosition`. `POSITION` and `MAP` come from latitude and longitude.
- Values are metric. `UnitSystem` converts them just before drawing.
- Angles take the shortest way between two samples. `ANGLE` gives 0 to 360, for headings. `SIGNED_ANGLE` gives -180 to
  180, for roll and longitude.
- `sample()` keeps a moving cursor. Samples must be added in the order of time, and a series must not be read by two
  threads.
- `FlightEvents` finds the moments for the sync panel: changes of armed and flight mode, and for each flight when the
  throttle goes up, the aircraft moves, takes off and lands.
- `Telemetry.getRoute()` is the simplified path in metres that the map draws, with the waypoints of the mission.
- `ChannelLog` has one series for each channel of the receiver or of the servo outputs, in microseconds. 0 means no signal.
  `used()` has only channels that ever had one.
- `Telemetry.isEstimated` tells that nothing measured a value. The editor then adds `EST.` to the label of a new widget.

## Formats

| Parser | Notes |
|---|---|
| `BinParser` | ArduPilot DataFlash logs. Finds fields by the names in the log itself. If a channel is empty, the field was probably renamed in that firmware. Reads only the first battery, GPS and so on. Guesses are marked `ASSUMPTION`. A record only counts when another one or the end of the file follows it, so damaged parts are skipped. Home is the last home position before landing. The signal is that of the receiver, or of the telemetry radio if there is no other |
| `TLogParser` | MAVLink 1 and 2. Checks the checksum of each packet and skips damaged bytes. Shares the names of flight modes with `BinParser` through `Vehicle`, which shows unknown modes as `MODE` and their number. Home is the last home position before landing |
| `CsvParser` | Reads the columns that a `CsvMapping` names, see below. Empty cells, texts such as `NaN` or `null`, and cells missing at the end of a row are skipped, and so are rows without a time |

Some values need more than reading one field. Both `BinParser` and `TLogParser` use these classes at the end of the log:

| Class | Job |
|---|---|
| `ControlSetup` | Names the channels and turns pulses into positions of the sticks, with the parameters `RCMAP_*`, `RCn_*` and `SERVOn_FUNCTION`. Without parameters, channels 1 to 4 with 1100, 1500 and 1900 µs |
| `MessageLog` | Keeps messages from arming until 10 seconds after disarming, or all if the log has no arming. Each is shown for 5 seconds, with an empty text after it |
| `FlowAngles` | Angle of attack and sideslip, unknown below 5 m/s of airspeed, where they mean nothing |

Where values of `.bin` logs come from:

- **Airspeed** is `ARSP`, or `CTUN.As` if there is no sensor. It is estimated unless `CTUN.AsT` is 1.
- **Climb rate** is that of `CTUN`, or `BARO.CRt`.
- **Wind** is `WIND`, or that of the EKF (`XKF2`), which is estimated. `VWN` and `VWE` say where the wind blows **to**.
- **Target** (`NTUN`) counts only in modes that fly to a point (`Vehicle.hasTarget`). In others ArduPilot goes on to log an
  old one. `.tlog` files have no target in Manual, so each heartbeat of such a mode ends the last one.
- **Waypoints** are the `CMD` records with a place. Number 0 is home and left out.
- **Control surfaces** (`AETR`) are commands of the autopilot, not what the servos do.
- **Wanted roll and pitch** come from `ATT`, or from `NAV_CONTROLLER_OUTPUT` in `.tlog` files. In Manual they are the real
  ones.

`.tlog` files have no control surfaces, waypoints and height above ground. `.csv` files have throttle, battery used and
power of the newer values.

## CSV files

Every program names its columns differently and uses other units, so the user matches the columns in a dialog. The project
saves the result.

| Class | Job |
|---|---|
| `CsvField` | The values that can be read, with the units and the usual column names of each |
| `CsvUnit` | A unit, how it is written in column names, and how to convert it |
| `CsvMapping` | The column and unit of each value. Saved in the project |
| `CsvReader` | Reads rows. Finds the separator (comma, semicolon or tab) and the character set, and names the columns |
| `CsvConverter` | Turns the text of a cell into a value |
| `CsvGuess` | What a column probably holds, judged by its name |
| `CsvTable` | What the dialog shows: the columns, the best guess, and an example of each |

- Without a mapping, `CsvParser` uses the best guess. Projects from version 1.0 depend on this, so the names that version
  knew (`firstNames` in `CsvField`) always win. Do not change them or their order.
- The example of a column is its first value that is not zero, because 0 looks the same in every unit. A column is not
  guessed if this value cannot be read.
- Without a unit in the name, the unit is that of the app, unless the value shows another one: dates by their text, times
  since 1970 by their size, positions above 180 are whole numbers, and percentages below 1 are fractions.
- A time without a unit that does not count from 1970 is read as seconds, even if the program wrote milliseconds. Only the
  user can see this, in the example.
- Rows must be in time order. A log that ends earlier than it starts is refused.
- A time of day without a date continues with the next day after midnight.
- Decimal commas are accepted if the separator is not a comma.
- `CsvTable` reads the first 1000 rows only. `suggestUnit` is for a column that the user chose.
- EdgeTX writes latitude and longitude into one column, `GPS`. This cannot be read yet.

The files in `src/test/resources` are `logs/arduplane.bin`, a real flight, and two `.tlog` files written with
pymavlink.

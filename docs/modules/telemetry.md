# Telemetry

Packages `telemetry` and `telemetry.parser`.

```mermaid
classDiagram
    class TelemetryParser { <<interface>> +parse(Path) Telemetry }
    TelemetryParser <|.. BinParser
    TelemetryParser <|.. TLogParser
    TelemetryParser <|.. CsvParser
    TelemetryLoader ..> TelemetryParser : picks by extension
    class Telemetry {
        -EnumSet~TelemetryCapability~ capabilities
        +ContinuousTimeSeries roll, altitude, ...
        +DiscreteTimeSeries armed, flightMode
        -Home home
    }
    TimeSeries <|-- ContinuousTimeSeries
    TimeSeries <|-- DiscreteTimeSeries
    Telemetry *-- ContinuousTimeSeries : NONE / LINEAR / ANGLE interpolation
    Telemetry *-- DiscreteTimeSeries : last value holds
    Telemetry --> TelemetryCapability
```

## Time

Telemetry time is in **microseconds**, video time in **seconds**.

> telemetry time = `getStartTimeUs()` + video time + `syncOffsetMs`

With an offset of 0, the log and the video file start together. `WidgetType.sample` does this calculation. Do not
repeat it.

## Values

- Parsers store a value with `Telemetry.add(capability, series, timeUs, value)`. This also marks the capability as
  available, and only available capabilities are offered as widgets. Null is skipped.
- Positions go through `Telemetry.addPosition`. `POSITION` and `MAP` come from latitude and longitude.
- Values are metric. `UnitSystem` converts them just before drawing.
- `sample()` keeps a moving cursor. Samples must be added in the order of time, and a series must not be read by two
  threads.
- `Telemetry.getRoute()` is the simplified path in metres that the map draws.

## Formats

| Parser | Notes |
|---|---|
| `BinParser` | ArduPilot DataFlash logs. Finds fields by the names in the log itself. If a channel is empty, the field was probably renamed in that firmware. Reads only the first battery, GPS and so on. Guesses are marked `ASSUMPTION` |
| `TLogParser` | MAVLink 1 and 2. Checks the checksum of each packet and skips damaged bytes. Shares the names of flight modes with `BinParser` through `Vehicle` |
| `CsvParser` | Finds columns by many usual names. Time columns ending in `us` are microseconds, all others seconds |

The files in `src/test/resources` are `logs/arduplane.bin`, a real flight, and two `.tlog` files written with
pymavlink.

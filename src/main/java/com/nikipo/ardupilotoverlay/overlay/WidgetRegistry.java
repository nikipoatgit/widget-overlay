package com.nikipo.ardupilotoverlay.overlay;

import com.nikipo.ardupilotoverlay.overlay.style.AttitudeReading;
import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.MapReading;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PositionReading;
import com.nikipo.ardupilotoverlay.overlay.style.StatusReading;
import com.nikipo.ardupilotoverlay.overlay.style.StatusReading.Level;
import com.nikipo.ardupilotoverlay.overlay.style.StyleFamily;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.style.Subject.Kind;
import com.nikipo.ardupilotoverlay.overlay.style.arc.ArcFamily;
import com.nikipo.ardupilotoverlay.overlay.style.broadcast.BroadcastFamily;
import com.nikipo.ardupilotoverlay.overlay.style.cards.CardsFamily;
import com.nikipo.ardupilotoverlay.overlay.style.classic.ClassicFamily;
import com.nikipo.ardupilotoverlay.overlay.style.cockpit.CockpitFamily;
import com.nikipo.ardupilotoverlay.overlay.style.glass.GlassFamily;
import com.nikipo.ardupilotoverlay.overlay.style.hud.HudFamily;
import com.nikipo.ardupilotoverlay.overlay.style.launch.LaunchFamily;
import com.nikipo.ardupilotoverlay.overlay.style.minimal.MinimalFamily;
import com.nikipo.ardupilotoverlay.overlay.style.racing.RacingFamily;
import com.nikipo.ardupilotoverlay.overlay.widget.Attitude;
import com.nikipo.ardupilotoverlay.overlay.widget.MapPosition;
import com.nikipo.ardupilotoverlay.overlay.widget.Position;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetPlacer;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetType;
import com.nikipo.ardupilotoverlay.telemetry.Route;
import com.nikipo.ardupilotoverlay.telemetry.Telemetry;
import com.nikipo.ardupilotoverlay.telemetry.TelemetryCapability;
import com.nikipo.ardupilotoverlay.telemetry.TimeSeries;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

import static com.nikipo.ardupilotoverlay.telemetry.TelemetryCapability.*;

/**
 * All widgets of the app. Add a line to {@link #BUILT_IN} for a new one.
 *
 * <p>The default positions follow cockpit displays: attitude in the middle,
 * speed on the left, height on the right, direction at the top. States go to
 * the upper corners, and the battery and position to the lower edge. Widgets with
 * the same position line up next to each other, see {@link WidgetPlacer}.
 */
public final class WidgetRegistry {

    /** Distance from the edges of the video, as a position. */
    private static final double LEFT = 0.02;
    private static final double RIGHT = 0.98;
    private static final double TOP = 0.03;
    private static final double BOTTOM = 0.97;
    private static final double MIDDLE = 0.5;
    private static final double UPPER = 0.2;
    private static final double CLIMB_Y = 0.26;
    private static final double LOWER = 0.8;

    /** One for each category, in the order of the gallery. */
    private static final List<StyleFamily> FAMILIES = List.of(new GlassFamily(), new MinimalFamily(), new ArcFamily(),
            new CardsFamily(), new LaunchFamily(), new BroadcastFamily(), new RacingFamily(), new CockpitFamily(),
            new ClassicFamily(), new HudFamily());

    /** In the order of the widget tray. */
    private static final List<WidgetType> BUILT_IN = List.of(
            widget(ROLL_PITCH, MIDDLE, MIDDLE, WidgetRegistry::rollAndPitch,
                    new Subject(Kind.ATTITUDE, new AttitudeReading(), Icon.ATTITUDE, false)),
            state(FLIGHT_MODE, LEFT, TOP, Icon.MODE, new StatusReading("MODE", StatusReading::flightMode),
                    single(t -> t.flightMode)),
            speed(GROUND_SPEED, "GROUND SPEED", MIDDLE, t -> t.groundSpeed),
            speed(AIR_SPEED, "AIRSPEED", LOWER, t -> t.airSpeed),
            height(RELATIVE_ALTITUDE, "HEIGHT", MIDDLE, t -> t.relativeAltitude),
            height(ALTITUDE, "ALTITUDE", LOWER, t -> t.altitude),
            direction(HEADING, MIDDLE, TOP, Kind.HEADING, Icon.COMPASS, "HEADING", t -> t.heading),
            climb(CLIMB_RATE, "CLIMB RATE", t -> t.climbRate),
            climb(VERTICAL_SPEED, "VERTICAL SPEED", t -> t.verticalSpeed),
            battery(BATTERY_REMAINING, new NumberReading("BATTERY", "%", 0), 0, 100, 20, t -> t.batteryRemaining),
            battery(BATTERY_VOLTAGE, new NumberReading("VOLTAGE", "V", 1), 9.9, 12.6, 0.5, t -> t.batteryVoltage),
            scaled(BATTERY_CURRENT, LEFT, BOTTOM, Kind.RANGE, Icon.CURRENT, new NumberReading("CURRENT", "A", 1),
                    0, 60, 10, t -> t.batteryCurrent),
            state(ARMED, LEFT, TOP, Icon.POWER, new StatusReading("STATUS",
                    state -> state.equals("ARMED") ? Level.GOOD : Level.NEUTRAL), WidgetRegistry::armedState),
            number(HOME, RIGHT, BOTTOM, Icon.HOME, new NumberReading("HOME", "m", 0),
                    WidgetRegistry::distanceToHome),
            widget(MAP, RIGHT, BOTTOM, WidgetRegistry::mapPosition,
                    new Subject(Kind.MAP, new MapReading(), Icon.LOCATION, true)),
            widget(POSITION, MIDDLE, BOTTOM, WidgetRegistry::position,
                    new Subject(Kind.POSITION, new PositionReading(), Icon.LOCATION, false)),
            number(LATITUDE, 0.385, BOTTOM, Icon.LOCATION, new NumberReading("LATITUDE", "°", 6),
                    single(t -> t.latitude)),
            number(LONGITUDE, 0.615, BOTTOM, Icon.LOCATION, new NumberReading("LONGITUDE", "°", 6),
                    single(t -> t.longitude)),
            state(GPS, RIGHT, TOP, Icon.LOCATION, new StatusReading("GPS", WidgetRegistry::gpsLevel),
                    WidgetRegistry::gpsFix),
            scaled(SATELLITES, RIGHT, TOP, Kind.SIGNAL, Icon.SATELLITE, new NumberReading("SATELLITES", "", 0),
                    0, 20, 5, t -> t.satellites),
            scaled(RSSI, RIGHT, TOP, Kind.SIGNAL, Icon.SIGNAL, new NumberReading("SIGNAL", "%", 0),
                    0, 100, 20, t -> t.rssi),
            scaled(WIND_SPEED, LEFT, UPPER, Kind.RANGE, Icon.WIND, new NumberReading("WIND", "m/s", 1),
                    0, 20, 5, t -> t.windSpeed),
            direction(WIND_DIRECTION, LEFT, UPPER, Kind.WIND_DIRECTION, Icon.WIND, "WIND FROM", t -> t.windDirection)
    );

    private final Map<TelemetryCapability, WidgetType> types = new LinkedHashMap<>();

    public WidgetRegistry() {
        for (WidgetType type : BUILT_IN) {
            if (types.put(type.capability(), type) != null) {
                throw new IllegalStateException("Duplicate widget for " + type.capability());
            }
        }
    }

    public WidgetType get(TelemetryCapability capability) {
        WidgetType type = types.get(capability);
        if (type == null) {
            throw new IllegalArgumentException("No widget for " + capability);
        }
        return type;
    }

    /** Only widgets whose data exists in the log, so the palette has no empty entries. */
    public List<WidgetType> available(Telemetry telemetry) {
        return types.values().stream()
                .filter(type -> telemetry.hasCapability(type.capability()))
                .toList();
    }

    private static WidgetType widget(TelemetryCapability capability, double x, double y,
                                     BiFunction<Telemetry, Long, Object> sampler, Subject subject) {
        return new WidgetType(capability, x, y, sampler,
                FAMILIES.stream().flatMap(family -> family.styles(subject).stream()).toList());
    }

    private static WidgetType speed(TelemetryCapability capability, String label, double y,
                                    Function<Telemetry, TimeSeries<?, ?>> channel) {
        return scaled(capability, LEFT, y, Kind.RANGE, Icon.SPEED, new NumberReading(label, "m/s", 1),
                0, 40, 10, channel);
    }

    private static WidgetType height(TelemetryCapability capability, String label, double y,
                                     Function<Telemetry, TimeSeries<?, ?>> channel) {
        return scaled(capability, RIGHT, y, Kind.RANGE, Icon.ALTITUDE, new NumberReading(label, "m", 1),
                0, 200, 20, channel);
    }

    private static WidgetType climb(TelemetryCapability capability, String label,
                                    Function<Telemetry, TimeSeries<?, ?>> channel) {
        return scaled(capability, RIGHT, CLIMB_Y, Kind.CLIMB, Icon.CLIMB, new NumberReading(label, "m/s", 1),
                -10, 10, 5, channel);
    }

    private static WidgetType battery(TelemetryCapability capability, NumberReading reading, double empty,
                                      double full, double step, Function<Telemetry, TimeSeries<?, ?>> channel) {
        return scaled(capability, LEFT, BOTTOM, Kind.BATTERY, Icon.BATTERY, reading, empty, full, step, channel);
    }

    private static WidgetType direction(TelemetryCapability capability, double x, double y, Kind kind, Icon icon,
                                        String label, Function<Telemetry, TimeSeries<?, ?>> channel) {
        return widget(capability, x, y, single(channel),
                new Subject(kind, new NumberReading(label, "°", 0), icon, false));
    }

    /** A number with usual limits. */
    private static WidgetType scaled(TelemetryCapability capability, double x, double y, Kind kind, Icon icon,
                                     NumberReading reading, double min, double max, double step,
                                     Function<Telemetry, TimeSeries<?, ?>> channel) {
        return widget(capability, x, y, single(channel),
                new Subject(kind, reading, icon, onRight(x), min, max, step));
    }

    private static WidgetType number(TelemetryCapability capability, double x, double y, Icon icon,
                                     NumberReading reading, BiFunction<Telemetry, Long, Object> sampler) {
        return widget(capability, x, y, sampler, new Subject(Kind.NUMBER, reading, icon, onRight(x)));
    }

    private static WidgetType state(TelemetryCapability capability, double x, double y, Icon icon,
                                    StatusReading reading, BiFunction<Telemetry, Long, Object> sampler) {
        return widget(capability, x, y, sampler, new Subject(Kind.STATE, reading, icon, onRight(x)));
    }

    /** Text of widgets on the right lines up with that edge. */
    private static boolean onRight(double x) {
        return x > 0.7;
    }

    /** Reads the value of a single time series. */
    private static BiFunction<Telemetry, Long, Object> single(Function<Telemetry, TimeSeries<?, ?>> channel) {
        return (telemetry, timeUs) -> {
            TimeSeries<?, ?> series = channel.apply(telemetry);
            return series.isEmpty() ? null : series.sample(timeUs);
        };
    }

    private static Object position(Telemetry telemetry, long timeUs) {
        return telemetry.hasCapability(POSITION)
                ? new Position(telemetry.latitude.sample(timeUs), telemetry.longitude.sample(timeUs)) : null;
    }

    private static Object mapPosition(Telemetry telemetry, long timeUs) {
        Route route = telemetry.getRoute();
        return route == null ? null : new MapPosition(route,
                route.east(telemetry.longitude.sample(timeUs)), route.north(telemetry.latitude.sample(timeUs)),
                route.pointsUntil(timeUs), telemetry.heading.isEmpty() ? 0 : telemetry.heading.sample(timeUs));
    }

    private static Object rollAndPitch(Telemetry telemetry, long timeUs) {
        if (telemetry.roll.isEmpty() || telemetry.pitch.isEmpty()) {
            return null;
        }
        return new Attitude(telemetry.roll.sample(timeUs), telemetry.pitch.sample(timeUs));
    }

    private static Object distanceToHome(Telemetry telemetry, long timeUs) {
        if (telemetry.getHome() == null || telemetry.latitude.isEmpty() || telemetry.longitude.isEmpty()) {
            return null;
        }
        return telemetry.getHome().distanceTo(
                telemetry.latitude.sample(timeUs), telemetry.longitude.sample(timeUs));
    }

    private static Object armedState(Telemetry telemetry, long timeUs) {
        if (telemetry.armed.isEmpty()) {
            return null;
        }
        return telemetry.armed.sample(timeUs) ? "ARMED" : "DISARMED";
    }

    /** ArduPilot and MAVLink number the kinds of GPS fix in the same way. */
    private static Object gpsFix(Telemetry telemetry, long timeUs) {
        if (telemetry.gpsFix.isEmpty()) {
            return null;
        }
        int fix = (int) Math.round(telemetry.gpsFix.sample(timeUs));
        return switch (fix) {
            case 0 -> "NO GPS";
            case 1 -> "NO FIX";
            case 2 -> "2D FIX";
            case 3 -> "3D FIX";
            case 4 -> "DGPS";
            case 5 -> "RTK FLOAT";
            case 6 -> "RTK FIXED";
            default -> "FIX " + fix;
        };
    }

    private static Level gpsLevel(String fix) {
        return switch (fix) {
            case "NO GPS", "NO FIX" -> Level.BAD;
            case "2D FIX" -> Level.WARNING;
            default -> Level.GOOD;
        };
    }
}

package com.nikipo.widgetoverlay.overlay;

import com.nikipo.widgetoverlay.overlay.model.OverlayDocument;
import com.nikipo.widgetoverlay.overlay.model.WidgetInstance;
import com.nikipo.widgetoverlay.overlay.style.AttitudeReading;
import com.nikipo.widgetoverlay.overlay.style.Icon;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.style.PictureReading;
import com.nikipo.widgetoverlay.overlay.style.PositionReading;
import com.nikipo.widgetoverlay.overlay.style.Reading;
import com.nikipo.widgetoverlay.overlay.style.StatusReading;
import com.nikipo.widgetoverlay.overlay.style.StatusReading.Level;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.style.Subject.Kind;
import com.nikipo.widgetoverlay.overlay.style.json.JsonStyles;
import com.nikipo.widgetoverlay.overlay.style.json.StyleFile;
import com.nikipo.widgetoverlay.overlay.widget.Attitude;
import com.nikipo.widgetoverlay.overlay.widget.Channels;
import com.nikipo.widgetoverlay.overlay.widget.Channels.Channel;
import com.nikipo.widgetoverlay.overlay.widget.MapPosition;
import com.nikipo.widgetoverlay.overlay.widget.Position;
import com.nikipo.widgetoverlay.overlay.widget.Sticks;
import com.nikipo.widgetoverlay.overlay.widget.Surfaces;
import com.nikipo.widgetoverlay.overlay.widget.Target;
import com.nikipo.widgetoverlay.overlay.widget.WidgetPlacer;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;
import com.nikipo.widgetoverlay.overlay.widget.WidgetType;
import com.nikipo.widgetoverlay.telemetry.ChannelLog;
import com.nikipo.widgetoverlay.telemetry.ContinuousTimeSeries;
import com.nikipo.widgetoverlay.telemetry.Route;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import com.nikipo.widgetoverlay.telemetry.TimeSeries;
import com.nikipo.widgetoverlay.telemetry.Waypoint;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

import static com.nikipo.widgetoverlay.telemetry.TelemetryCapability.*;

/**
 * All widgets of the app. Add a line to {@link #BUILT_IN} for a new one.
 *
 * <p>The default positions follow cockpit displays: attitude in the middle,
 * speed on the left, height on the right, direction at the top. States go to
 * the upper corners, and the battery and position to the lower edge. Widgets with
 * the same position line up next to each other, see {@link WidgetPlacer}.
 */
public final class WidgetRegistry {

    /** A widget with the styles that come with the app. */
    private record BuiltIn(WidgetType type, Subject subject) {
    }

    /** Distance from the edges of the video, as a position. */
    private static final double LEFT = 0.02;
    private static final double RIGHT = 0.98;
    private static final double TOP = 0.03;
    private static final double BOTTOM = 0.97;
    private static final double MIDDLE = 0.5;
    private static final double UPPER = 0.2;
    private static final double CLIMB_Y = 0.26;
    private static final double LOWER = 0.8;

    /** In the order of the widget tray. */
    private static final List<BuiltIn> BUILT_IN = List.of(
            widget(ROLL_PITCH, MIDDLE, MIDDLE, WidgetRegistry::rollAndPitch,
                    new Subject(Kind.ATTITUDE, new AttitudeReading(), Icon.ATTITUDE, false)),
            state(FLIGHT_MODE, LEFT, TOP, Icon.MODE, new StatusReading("MODE", StatusReading::flightMode),
                    single(t -> t.flightMode)),
            speed(GROUND_SPEED, "GROUND SPEED", MIDDLE, t -> t.groundSpeed),
            speed(AIR_SPEED, "AIRSPEED", LOWER, t -> t.airSpeed),
            height(RELATIVE_ALTITUDE, "HEIGHT", MIDDLE, t -> t.relativeAltitude),
            height(ALTITUDE, "ALTITUDE", LOWER, t -> t.altitude),
            height(HEIGHT_ABOVE_GROUND, "ABOVE GROUND EST.", LOWER, t -> t.heightAboveGround),
            direction(HEADING, MIDDLE, TOP, Kind.HEADING, Icon.COMPASS, "HEADING", t -> t.heading),
            climb(CLIMB_RATE, "CLIMB RATE", t -> t.climbRate),
            climb(VERTICAL_SPEED, "VERTICAL SPEED", t -> t.verticalSpeed),
            scaled(THROTTLE, LEFT, LOWER, Kind.RANGE, Icon.THROTTLE, new NumberReading("THROTTLE", "%", 0),
                    0, 100, 20, t -> t.throttle),
            battery(BATTERY_REMAINING, new NumberReading("BATTERY", "%", 0), 0, 100, 20, t -> t.batteryRemaining),
            battery(BATTERY_VOLTAGE, new NumberReading("VOLTAGE", "V", 1), 9.9, 12.6, 0.5, t -> t.batteryVoltage),
            scaled(BATTERY_CURRENT, LEFT, BOTTOM, Kind.RANGE, Icon.CURRENT, new NumberReading("CURRENT", "A", 1),
                    0, 60, 10, t -> t.batteryCurrent),
            scaled(BATTERY_POWER, LEFT, BOTTOM, Kind.RANGE, Icon.CURRENT, new NumberReading("POWER", "W", 0),
                    0, 600, 100, t -> t.batteryPower),
            scaled(BATTERY_USED, LEFT, BOTTOM, Kind.RANGE, Icon.BATTERY, new NumberReading("BATTERY USED", "mAh", 0),
                    0, 3000, 500, t -> t.batteryUsed),
            state(ARMED, LEFT, TOP, Icon.POWER, new StatusReading("STATUS",
                    state -> state.equals("ARMED") ? Level.GOOD : Level.NEUTRAL), WidgetRegistry::armedState),
            number(HOME, RIGHT, BOTTOM, Icon.HOME, new NumberReading("HOME", "m", 0),
                    WidgetRegistry::distanceToHome),
            picture(WAYPOINT, MIDDLE, UPPER, Kind.WAYPOINT, Icon.WAYPOINT, new NumberReading("WAYPOINT", "m", 0),
                    WidgetRegistry::target),
            widget(MAP, RIGHT, BOTTOM, WidgetRegistry::mapPosition,
                    new Subject(Kind.MAP, new PictureReading("FLIGHT PATH", MapPosition.class), Icon.LOCATION, true)),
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
            scaled(GPS_ACCURACY, RIGHT, TOP, Kind.RANGE, Icon.LOCATION, new NumberReading("GPS ACCURACY", "m", 1),
                    0, 5, 1, t -> t.gpsAccuracy),
            scaled(RSSI, RIGHT, TOP, Kind.SIGNAL, Icon.SIGNAL, new NumberReading("SIGNAL", "%", 0),
                    0, 100, 20, t -> t.rssi),
            scaled(WIND_SPEED, LEFT, UPPER, Kind.RANGE, Icon.WIND, new NumberReading("WIND", "m/s", 1),
                    0, 20, 5, t -> t.windSpeed),
            direction(WIND_DIRECTION, LEFT, UPPER, Kind.WIND_DIRECTION, Icon.WIND, "WIND FROM", t -> t.windDirection),
            scaled(G_FORCE, RIGHT, LOWER, Kind.RANGE, Icon.G_FORCE, new NumberReading("G-FORCE", "g", 1),
                    -2, 6, 2, t -> t.gForce),
            airflow(ANGLE_OF_ATTACK, "AOA", t -> t.angleOfAttack),
            airflow(SIDESLIP, "SIDESLIP", t -> t.sideslip),
            picture(RC_STICKS, LEFT, LOWER, Kind.STICKS, Icon.STICKS, new PictureReading("STICKS", Sticks.class),
                    WidgetRegistry::sticks),
            picture(RC_CHANNELS, LEFT, LOWER, Kind.CHANNELS, Icon.CHANNELS,
                    new PictureReading("RC CHANNELS", Channels.class),
                    (t, timeUs) -> channels(t.rcChannels, "CH ", timeUs)),
            picture(SERVO_OUTPUTS, RIGHT, LOWER, Kind.CHANNELS, Icon.CHANNELS,
                    new PictureReading("OUTPUTS", Channels.class),
                    (t, timeUs) -> channels(t.servoOutputs, "OUT ", timeUs)),
            picture(CONTROL_SURFACES, RIGHT, BOTTOM, Kind.SURFACES, Icon.SURFACES,
                    new PictureReading("CONTROL SURFACES", Surfaces.class), WidgetRegistry::surfaces),
            widget(MESSAGE, MIDDLE, LOWER, single(t -> t.message),
                    new Subject(Kind.MESSAGE, new StatusReading("MESSAGE", text -> Level.NEUTRAL), Icon.MESSAGE,
                            false)),
            scaled(VIBRATION, RIGHT, BOTTOM, Kind.RANGE, Icon.VIBRATION, new NumberReading("VIBRATION", "m/s²", 0),
                    0, 60, 15, t -> t.vibration),
            scaled(AUTOPILOT_LOAD, RIGHT, BOTTOM, Kind.RANGE, Icon.CHIP, new NumberReading("AUTOPILOT LOAD", "%", 0),
                    0, 100, 20, t -> t.autopilotLoad),
            scaled(AUTOPILOT_TEMPERATURE, RIGHT, BOTTOM, Kind.RANGE, Icon.TEMPERATURE,
                    new NumberReading("AUTOPILOT TEMP", "°C", 0), 0, 80, 20, t -> t.autopilotTemperature));

    private final Map<TelemetryCapability, WidgetType> types = new LinkedHashMap<>();

    private final WidgetLibrary library;

    public WidgetRegistry() {
        this(WidgetLibrary.getInstance());
    }

    WidgetRegistry(WidgetLibrary library) {
        this.library = library;
        refresh();
    }

    /** Takes over the widgets that were downloaded since. Until then nothing changes, not even during an export. */
    public void refresh() {
        types.clear();
        for (BuiltIn widget : BUILT_IN) {
            WidgetType type = widget.type();
            if (types.put(type.capability(), new WidgetType(type.capability(), type.x(), type.y(), type.sampler(),
                    withDownloaded(type.styles(), widget.subject()))) != null) {
                throw new IllegalStateException("Duplicate widget for " + type.capability());
            }
        }
    }

    /** A newer version takes the place of the style, and a new style comes after the others of its category. */
    private List<WidgetStyle> withDownloaded(List<WidgetStyle> builtIn, Subject subject) {
        List<WidgetStyle> styles = new ArrayList<>(builtIn);
        for (StyleFile file : library.widgets().values()) {
            if (file.suits(subject)) {
                WidgetStyle style = file.style(subject);
                int same = -1;
                int end = styles.size();
                for (int i = 0; i < styles.size(); i++) {
                    if (styles.get(i).id().equals(style.id())) {
                        same = i;
                    }
                    if (styles.get(i).category() == style.category()) {
                        end = i + 1;
                    }
                }
                if (same >= 0) {
                    styles.set(same, style);
                } else {
                    styles.add(end, style);
                }
            }
        }
        return List.copyOf(styles);
    }

    /** Draws a widget file for everything it suits. */
    static void tryOut(StyleFile file) {
        for (BuiltIn widget : BUILT_IN) {
            if (file.suits(widget.subject())) {
                file.tryOut(widget.subject(), usualValue(widget.subject()));
            }
        }
    }

    private static Object usualValue(Subject subject) {
        return switch (subject.kind()) {
            case STATE -> "AUTO";
            case MESSAGE -> "EKF3 IMU0 is using GPS";
            case ATTITUDE -> new Attitude(12, -4, 20, 3);
            case STICKS -> new Sticks(0.4, -0.3, 0.6, 0.1);
            case CHANNELS -> new Channels(List.of(new Channel(1, "Roll", 1700), new Channel(3, "Throttle", 1200)));
            case SURFACES -> new Surfaces(0.4, -0.3, 0.1, 0.5);
            case WAYPOINT -> new Target(250, 35);
            case POSITION -> new Position(47.4, 8.5);
            case MAP -> {
                Telemetry flight = new Telemetry();
                for (int i = 0; i < 4; i++) {
                    flight.add(LATITUDE, flight.latitude, i, 47.4 + i * 0.01);
                    flight.add(LONGITUDE, flight.longitude, i, 8.5 + i * i * 0.01);
                }
                flight.setWaypoints(List.of(new Waypoint(1, 47.41, 8.52)));
                yield mapPosition(flight, 2);
            }
            default -> subject.kind().hasScale() ? subject.min() + 0.7 * (subject.max() - subject.min()) : 47.4;
        };
    }

    /** The ids of the styles in a project that are not installed. Its widgets are shown in the standard style. */
    public List<String> missingStyles(OverlayDocument overlay) {
        return overlay.getWidgets().stream()
                .filter(widget -> widget.getStyle() != null && get(widget.getCapability()).styles().stream()
                        .noneMatch(style -> style.id().equals(widget.getStyle())))
                .map(WidgetInstance::getStyle).distinct().toList();
    }

    public WidgetType get(TelemetryCapability capability) {
        WidgetType type = types.get(capability);
        if (type == null) {
            throw new IllegalArgumentException("No widget for " + capability);
        }
        return type;
    }

    /** The widgets whose data exists in the log. */
    public List<WidgetType> available(Telemetry telemetry) {
        return types.values().stream()
                .filter(type -> telemetry.hasCapability(type.capability()))
                .toList();
    }

    /** The widgets that would stay empty, because the log does not have their data. */
    public List<WidgetType> unavailable(Telemetry telemetry) {
        return types.values().stream()
                .filter(type -> !telemetry.hasCapability(type.capability()))
                .toList();
    }

    private static BuiltIn widget(TelemetryCapability capability, double x, double y,
                                  BiFunction<Telemetry, Long, Object> sampler, Subject subject) {
        return new BuiltIn(new WidgetType(capability, x, y, sampler, JsonStyles.of(capability, subject)),
                subject);
    }

    private static BuiltIn speed(TelemetryCapability capability, String label, double y,
                                 Function<Telemetry, TimeSeries<?, ?>> channel) {
        return scaled(capability, LEFT, y, Kind.RANGE, Icon.SPEED, new NumberReading(label, "m/s", 1),
                0, 40, 10, channel);
    }

    private static BuiltIn height(TelemetryCapability capability, String label, double y,
                                  Function<Telemetry, TimeSeries<?, ?>> channel) {
        return scaled(capability, RIGHT, y, Kind.RANGE, Icon.ALTITUDE, new NumberReading(label, "m", 1),
                0, 200, 20, channel);
    }

    private static BuiltIn climb(TelemetryCapability capability, String label,
                                 Function<Telemetry, TimeSeries<?, ?>> channel) {
        return scaled(capability, RIGHT, CLIMB_Y, Kind.CLIMB, Icon.CLIMB, new NumberReading(label, "m/s", 1),
                -10, 10, 5, channel);
    }

    private static BuiltIn airflow(TelemetryCapability capability, String label,
                                   Function<Telemetry, TimeSeries<?, ?>> channel) {
        return scaled(capability, RIGHT, UPPER, Kind.CLIMB, Icon.ATTITUDE, new NumberReading(label, "°", 1),
                -20, 20, 10, channel);
    }

    private static BuiltIn battery(TelemetryCapability capability, NumberReading reading, double empty,
                                   double full, double step, Function<Telemetry, TimeSeries<?, ?>> channel) {
        return scaled(capability, LEFT, BOTTOM, Kind.BATTERY, Icon.BATTERY, reading, empty, full, step, channel);
    }

    private static BuiltIn direction(TelemetryCapability capability, double x, double y, Kind kind, Icon icon,
                                     String label, Function<Telemetry, TimeSeries<?, ?>> channel) {
        return widget(capability, x, y, single(channel),
                new Subject(kind, new NumberReading(label, "°", 0, true), icon, false));
    }

    /** A number with usual limits. */
    private static BuiltIn scaled(TelemetryCapability capability, double x, double y, Kind kind, Icon icon,
                                  NumberReading reading, double min, double max, double step,
                                  Function<Telemetry, TimeSeries<?, ?>> channel) {
        return widget(capability, x, y, single(channel),
                new Subject(kind, reading, icon, onRight(x), min, max, step));
    }

    private static BuiltIn number(TelemetryCapability capability, double x, double y, Icon icon,
                                  NumberReading reading, BiFunction<Telemetry, Long, Object> sampler) {
        return widget(capability, x, y, sampler, new Subject(Kind.NUMBER, reading, icon, onRight(x)));
    }

    /** Something with a kind of its own. */
    private static BuiltIn picture(TelemetryCapability capability, double x, double y, Kind kind, Icon icon,
                                   Reading reading, BiFunction<Telemetry, Long, Object> sampler) {
        return widget(capability, x, y, sampler, new Subject(kind, reading, icon, onRight(x)));
    }

    private static BuiltIn state(TelemetryCapability capability, double x, double y, Icon icon,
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
        return new Attitude(telemetry.roll.sample(timeUs), telemetry.pitch.sample(timeUs),
                sample(telemetry.wantedRoll, timeUs), sample(telemetry.wantedPitch, timeUs));
    }

    private static Object sticks(Telemetry t, long timeUs) {
        return t.hasCapability(RC_STICKS) ? new Sticks(sample(t.stickRoll, timeUs), sample(t.stickPitch, timeUs),
                sample(t.stickThrottle, timeUs), sample(t.stickYaw, timeUs)) : null;
    }

    private static Object surfaces(Telemetry t, long timeUs) {
        return t.hasCapability(CONTROL_SURFACES) ? new Surfaces(sample(t.aileron, timeUs), sample(t.elevator, timeUs),
                sample(t.rudder, timeUs), sample(t.flap, timeUs)) : null;
    }

    private static Object channels(ChannelLog log, String usualName, long timeUs) {
        List<Channel> channels = new ArrayList<>();
        log.used().forEach((number, pulses) -> {
            double microseconds = pulses.sample(timeUs);
            channels.add(new Channel(number, log.name(number).isEmpty() ? usualName + number : log.name(number),
                    microseconds > 0 ? microseconds : Double.NaN));
        });
        return channels.isEmpty() ? null : new Channels(channels);
    }

    /** The bearing counts from north, but the pilot looks along the nose. */
    private static Object target(Telemetry t, long timeUs) {
        if (!t.hasCapability(WAYPOINT)) {
            return null;
        }
        double distance = t.targetDistance.sample(timeUs);
        double direction = Math.IEEEremainder(t.targetBearing.sample(timeUs) - t.heading.sample(timeUs), 360);
        return Double.isFinite(distance) && Double.isFinite(direction) ? new Target(distance, direction) : null;
    }

    private static double sample(ContinuousTimeSeries<?> series, long timeUs) {
        return series.isEmpty() ? Double.NaN : series.sample(timeUs);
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

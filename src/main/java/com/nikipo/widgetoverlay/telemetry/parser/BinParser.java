package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.ContinuousTimeSeries;
import com.nikipo.widgetoverlay.telemetry.Home;
import com.nikipo.widgetoverlay.telemetry.Interpolation;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;
import com.nikipo.widgetoverlay.telemetry.TimedValue;
import com.nikipo.widgetoverlay.telemetry.Waypoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static com.nikipo.widgetoverlay.telemetry.TelemetryCapability.*;

/**
 * Parses ArduPilot dataflash (.bin) logs into a {@link Telemetry} object.
 *
 * Ported from the web ArduPilotOverlay tool's JS DataflashParser, but
 * restructured as a single sequential pass: as each record is decoded it is
 * fed straight into the matching Telemetry time series, rather than being
 * indexed for later random-access retrieval.
 *
 * FIELD LOOKUP: fields are read out of each record BY NAME, using the
 * FMT/Columns definition actually present in the log, not by assumed fixed
 * column position. This makes the parser resilient to ArduPilot reordering
 * or adding columns to a message across firmware versions. It is NOT
 * resilient to a field being renamed outright - if a channel comes back
 * empty, compare the field names referenced below (e.g. "Roll", "RemPct")
 * against the FMT record for that message type in your actual log.
 *
 * A few mappings below are the ones most likely to need adjusting for a
 * given firmware version; each is flagged where it's used:
 *   - which message carries RSSI (RAD vs RSSI vs none at all)
 *   - the EV (event) ids used to detect armed/disarmed
 */
public class BinParser implements TelemetryParser {

    private static final Logger logger = LoggerFactory.getLogger(BinParser.class);
    private static final int LONGEST_RECORD = 255;
    private static final int HEAD1 = 0xA3;
    private static final int HEAD2 = 0x95;
    private static final int FMT_MSG_TYPE = 128;

    // ArduPilot LogEvent ids (see Log.h -> enum LogEvent) used to derive the
    // armed state from EV records. Stable across recent firmware, but worth
    // double-checking against the version that produced your logs.

    private static final int EVENT_ARMED = 10;
    private static final int EVENT_DISARMED = 11;

    /** ORGN.Type of the home position. Type 0 is the origin of the position estimate. */
    private static final int HOME_ORIGIN = 1;

    private static final double GRAVITY = 9.80665;
    /** AETR has commands in hundredths of a degree of a surface that can turn by 45 degrees. */
    private static final float FULL_SURFACE = 4500;
    private static final int CHANNELS = 16;
    /** CTUN.AsT if the airspeed was measured. */
    private static final int AIRSPEED_SENSOR = 1;
    /** CTUN.AsT while there is no airspeed, not even an estimated one. */
    private static final int AIRSPEED_UNKNOWN = 0;
    /** Commands of a mission with a place to fly to: waypoint, loiter, land, takeoff and spline waypoint. */
    private static final Set<Integer> WAYPOINT_COMMANDS = Set.of(16, 17, 18, 19, 21, 22, 82);

    private final Map<Integer, FormatDef> formats = new HashMap<>();
    private Vehicle vehicle;
    /** Signal of the telemetry radio, only used when the log has none of the receiver. */
    private final ContinuousTimeSeries<Integer> radioRssi = new ContinuousTimeSeries<>(Interpolation.NONE);
    // The same for values that other messages have only in some logs.
    private final ContinuousTimeSeries<Float> barometerClimb = linear();
    private final ContinuousTimeSeries<Float> airspeedInUse = linear();
    private boolean airspeedMeasured = true;
    private final ContinuousTimeSeries<Float> windSpeed = linear();
    private final ContinuousTimeSeries<Float> windDirection = new ContinuousTimeSeries<>(Interpolation.ANGLE);

    private final ContinuousTimeSeries<Float> gpsAccuracy = linear();
    private final ContinuousTimeSeries<Float> targetDistance = linear();
    private final ContinuousTimeSeries<Float> targetBearing = new ContinuousTimeSeries<>(Interpolation.ANGLE);
    private final FlowAngles flowAngles = new FlowAngles();
    private final ControlSetup controlSetup = new ControlSetup();
    private final MessageLog messages = new MessageLog();
    private final Map<Integer, Waypoint> mission = new TreeMap<>();
    /** Adds the values that do not count for the start of the log, which must be known before. */
    private final List<Runnable> extras = new ArrayList<>();

    private static ContinuousTimeSeries<Float> linear() {
        return new ContinuousTimeSeries<>(Interpolation.LINEAR);
    }

    @Override
    public Telemetry parse(Path file) throws IOException, ParserException {

        byte[] bytes = Files.readAllBytes(file);
        BinaryReader r = new BinaryReader(bytes);

        Telemetry telemetry = new Telemetry();

        // The FMT message (type 128) describes itself; seed it so the first
        // FMT record in the file can be decoded.
        formats.put(FMT_MSG_TYPE, new FormatDef(FMT_MSG_TYPE, "FMT", "BBnNZ",
                new String[]{"Type", "Length", "Name", "Format", "Columns"}));

        int skipped = 0;

        while (r.remaining() >= 3) {

            int h1 = r.uint8();
            if (h1 != HEAD1) {
                skipped++;
                continue;
            }

            if (r.remaining() < 2)
                break;
            int afterH1 = r.position();
            int h2 = r.uint8();
            if (h2 != HEAD2) {
                // False match on the first header byte - rewind to just
                // after it and keep scanning byte by byte.
                r.position(afterH1);
                skipped++;
                continue;
            }

            if (r.remaining() < 1)
                break;
            int type = r.uint8();

            FormatDef def = formats.get(type);
            int recordStart = r.position();
            if (def == null || !r.isRecordEnd(recordStart + def.size())) {
                // An unknown message type, or a damaged or cut-off record.
                // Its values cannot be trusted, so look for the next record.
                r.position(afterH1);
                skipped++;
                continue;
            }

            Map<String, Object> fields;
            try {
                fields = readRecord(r, def);
            } catch (RuntimeException e) {
                break; // corrupt/truncated record
            }

            if (type == FMT_MSG_TYPE) {
                try {
                    FormatDef parsed = FormatDef.fromFmtRecord(fields);
                    formats.put(parsed.type(), parsed);
                } catch (RuntimeException e) {
                    // Unrecognized format character or malformed FMT record:
                    // skip registering this message type, keep going.
                }
            } else {
                handleRecord(def.name(), fields, telemetry);
            }

            // Always land exactly at the end of the record, regardless of
            // how many bytes were actually consumed while decoding it.
            r.position(recordStart + def.size());
        }

        // Most logs end in the middle of a record, because the power was cut. More than that is damage.
        int unread = skipped + r.remaining();
        if (unread > LONGEST_RECORD) {
            logger.warn("{} is damaged. {} of {} bytes could not be read", file, unread, bytes.length);
        }
        if (telemetry.rssi.isEmpty()) {
            for (TimedValue<Integer> sample : radioRssi.getBuffer()) {
                telemetry.add(RSSI, telemetry.rssi, sample.timeUs(), sample.value());
            }
        }
        extras.forEach(Runnable::run);
        addFallbacks(telemetry);
        flowAngles.addTo(telemetry);
        telemetry.addExtra(GPS_ACCURACY, telemetry.gpsAccuracy, gpsAccuracy);
        telemetry.addExtra(WAYPOINT, telemetry.targetDistance, targetDistance);
        telemetry.addExtra(WAYPOINT, telemetry.targetBearing, targetBearing);
        controlSetup.addTo(telemetry);
        messages.addTo(telemetry);
        telemetry.setWaypoints(List.copyOf(mission.values()));
        if (telemetry.getCapabilities().isEmpty()) {
            throw new ParserException("No flight data found in " + file.getFileName());
        }

        return telemetry;
    }

    private void addFallbacks(Telemetry t) {
        if (t.climbRate.isEmpty()) {
            t.addExtra(CLIMB_RATE, t.climbRate, barometerClimb);
        }
        if (t.airSpeed.isEmpty() && !airspeedInUse.isEmpty()) {
            t.addExtra(AIR_SPEED, t.airSpeed, airspeedInUse);
            if (!airspeedMeasured) {
                t.markEstimated(AIR_SPEED);
            }
        }
        if (t.windSpeed.isEmpty() && t.windDirection.isEmpty()) {
            t.addExtra(WIND_SPEED, t.windSpeed, windSpeed);
            t.addExtra(WIND_DIRECTION, t.windDirection, windDirection);
            t.markEstimated(WIND_SPEED);
            t.markEstimated(WIND_DIRECTION);
        }
    }

    // -------------------------------------------------------------------
    // Record -> Telemetry dispatch
    // -------------------------------------------------------------------

    private void handleRecord(String name, Map<String, Object> fields, Telemetry t) {

        Long timeUs = asLong(fields.get("TimeUS"));

        switch (name) {

            case "MSG" -> {
                String text = String.valueOf(fields.get("Message"));
                detectVehicle(text);
                if (timeUs != null) {
                    Integer part = asInt(fields.get("Seq"));
                    messages.add(timeUs, part == null ? 0 : part, text);
                }
            }

            case "PARM" -> {
                Float value = asFloat(fields.get("Value"));
                if (value != null) {
                    controlSetup.parameter(String.valueOf(fields.get("Name")), value);
                }
            }

            case "ATT" -> {
                if (timeUs == null)
                    break;
                Float roll = asFloat(fields.get("Roll"));
                Float pitch = asFloat(fields.get("Pitch"));
                Float yaw = asFloat(fields.get("Yaw"));
                t.add(ROLL_PITCH, t.roll, timeUs, roll);
                t.add(ROLL_PITCH, t.pitch, timeUs, pitch);
                t.add(HEADING, t.heading, timeUs, yaw);
                Float wantedRoll = asFloat(fields.get("DesRoll"));
                Float wantedPitch = asFloat(fields.get("DesPitch"));
                if (wantedRoll != null && wantedPitch != null) {
                    t.wantedRoll.add(timeUs, wantedRoll);
                    t.wantedPitch.add(timeUs, wantedPitch);
                }
            }

            case "GPS" -> {
                if (timeUs == null || !isFirstInstance(fields))
                    break;
                // ASSUMPTION: Lat/Lng stored as raw int32 degrees*1e7 ('L').
                Object latRaw = fields.get("Lat");
                Object lngRaw = firstField(fields, "Lng", "Lon");
                t.addPosition(timeUs,
                        latRaw == null ? null : ((Number) latRaw).longValue() / 1.0e7,
                        lngRaw == null ? null : ((Number) lngRaw).longValue() / 1.0e7);
                Float alt = asFloat(fields.get("Alt"));
                t.add(ALTITUDE, t.altitude, timeUs, alt);
                Float spd = asFloat(fields.get("Spd"));
                t.add(GROUND_SPEED, t.groundSpeed, timeUs, spd);
                Integer status = asInt(fields.get("Status"));
                t.add(GPS, t.gpsFix, timeUs, status);
                Integer nsats = asInt(firstField(fields, "NSats"));
                t.add(SATELLITES, t.satellites, timeUs, nsats);
            }

            case "POS" -> {
                if (timeUs == null)
                    break;
                Float relAlt = asFloat(firstField(fields, "RelHomeAlt", "RelOriginAlt"));
                t.add(RELATIVE_ALTITUDE, t.relativeAltitude, timeUs, relAlt);
            }

            case "CTUN" -> {
                if (timeUs == null)
                    break;
                Object climbRaw = firstField(fields, "ClimbRate", "CRt");
                // Older firmware logs whole centimetres per second, newer firmware metres per second.
                Float climb = climbRaw instanceof Integer centimetres ? Float.valueOf(centimetres / 100f)
                        : asFloat(climbRaw);
                t.add(CLIMB_RATE, t.climbRate, timeUs, climb);
                Float vspd = asFloat(fields.get("VSpd"));
                t.add(VERTICAL_SPEED, t.verticalSpeed, timeUs, vspd);
                Float throttle = asFloat(fields.get("ThO"));
                if (throttle != null) {
                    // Copters log a fraction, together with the input "ThI". Planes log percent.
                    addExtra(t, THROTTLE, t.throttle, timeUs, fields.containsKey("ThI") ? throttle * 100 : throttle);
                }
                Float airspeed = asFloat(fields.get("As"));
                if (airspeed != null) {
                    Integer source = asInt(fields.get("AsT"));
                    boolean known = source == null || source != AIRSPEED_UNKNOWN;
                    airspeedInUse.add(timeUs, known ? airspeed : Float.NaN);
                    if (known) {
                        airspeedMeasured &= source != null && source == AIRSPEED_SENSOR;
                    }
                }
            }

            case "ARSP" -> {
                if (timeUs == null || !isFirstInstance(fields))
                    break;
                Float airspeed = asFloat(fields.get("Airspeed"));
                t.add(AIR_SPEED, t.airSpeed, timeUs, airspeed);
            }

            case "BAT" -> {
                if (timeUs == null)
                    break;
                if (isFirstInstance(fields)) {
                    addBatteryFields(t, timeUs, fields);
                }
            }

            case "CURR" -> {
                // Pre-"Instance"-field firmware; single implicit battery.
                if (timeUs != null)
                    addBatteryFields(t, timeUs, fields);
            }

            case "WIND" -> {
                if (timeUs == null)
                    break;
                Float speed = asFloat(fields.get("Speed"));
                Float dir = asFloat(fields.get("Direction"));
                t.add(WIND_SPEED, t.windSpeed, timeUs, speed);
                t.add(WIND_DIRECTION, t.windDirection, timeUs, dir);
            }

            case "XKF2" -> {
                Float north = asFloat(fields.get("VWN"));
                Float east = asFloat(fields.get("VWE"));
                if (timeUs == null || north == null || east == null || !isFirstInstance(fields))
                    break;
                // The filter has no wind yet if both are exactly 0. Otherwise they say where the wind blows to.
                boolean known = north != 0 || east != 0;
                windSpeed.add(timeUs, known ? (float) Math.hypot(north, east) : Float.NaN);
                windDirection.add(timeUs,
                        known ? (float) (Math.toDegrees(Math.atan2(-east, -north)) + 360) % 360 : Float.NaN);
            }

            case "XKF5" -> {
                // Only the filter in use writes this, so its number can change during the flight.
                if (timeUs == null)
                    break;
                addExtra(t, HEIGHT_ABOVE_GROUND, t.heightAboveGround, timeUs, asFloat(fields.get("HAGL")));
            }

            case "BARO" -> {
                Float climb = asFloat(fields.get("CRt"));
                if (timeUs != null && climb != null && isFirstInstance(fields)) {
                    barometerClimb.add(timeUs, climb);
                }
            }

            case "IMU" -> {
                if (timeUs == null || !isFirstInstance(fields))
                    break;
                Float down = asFloat(fields.get("AccZ"));
                addExtra(t, G_FORCE, t.gForce, timeUs, down == null ? null : (float) (-down / GRAVITY));
                addExtra(t, AUTOPILOT_TEMPERATURE, t.autopilotTemperature, timeUs, asFloat(fields.get("T")));
            }

            case "VIBE" -> {
                Float x = asFloat(fields.get("VibeX"));
                Float y = asFloat(fields.get("VibeY"));
                Float z = asFloat(fields.get("VibeZ"));
                if (timeUs == null || x == null || y == null || z == null || !isFirstInstance(fields))
                    break;
                addExtra(t, VIBRATION, t.vibration, timeUs, Math.max(x, Math.max(y, z)));
            }

            case "AOA" -> {
                if (timeUs != null) {
                    flowAngles.add(timeUs, asFloat(fields.get("AOA")), asFloat(fields.get("SSA")));
                }
            }

            case "GPA" -> {
                Float accuracy = asFloat(fields.get("HAcc"));
                if (timeUs != null && accuracy != null && isFirstInstance(fields)) {
                    // 0 comes from receivers that do not tell it.
                    gpsAccuracy.add(timeUs, accuracy > 0 ? accuracy : Float.NaN);
                }
            }

            case "PM" -> {
                Float load = asFloat(fields.get("Load"));
                if (timeUs != null) {
                    // Tenths of a percent.
                    addExtra(t, AUTOPILOT_LOAD, t.autopilotLoad, timeUs, load == null ? null : load / 10);
                }
            }

            case "RCIN", "RCI2" -> addChannels(t, RC_CHANNELS, timeUs, fields);
            case "RCOU" -> addChannels(t, SERVO_OUTPUTS, timeUs, fields);

            case "AETR" -> {
                if (timeUs == null)
                    break;
                addSurface(t, t.aileron, timeUs, asFloat(fields.get("Ail")), FULL_SURFACE);
                addSurface(t, t.elevator, timeUs, asFloat(fields.get("Elev")), FULL_SURFACE);
                addSurface(t, t.rudder, timeUs, asFloat(fields.get("Rudd")), FULL_SURFACE);
                addSurface(t, t.flap, timeUs, asFloat(fields.get("Flap")), 100);
            }

            case "NTUN" -> {
                Float distance = asFloat(fields.get("Dist"));
                Float bearing = asFloat(fields.get("TBrg"));
                if (timeUs == null || distance == null || bearing == null)
                    break;
                boolean known = !t.flightMode.isEmpty() && Vehicle.hasTarget(t.flightMode.latest());
                targetDistance.add(timeUs, known ? distance : Float.NaN);
                targetBearing.add(timeUs, known ? bearing : Float.NaN);
            }

            case "CMD" -> addCommand(fields);

            // A log can hold the signal of the telemetry radio ("RAD") and of
            // the receiver ("RSSI"). Both are converted to percent.
            case "RAD" -> {
                if (timeUs == null)
                    break;
                Integer rssi = asInt(fields.get("RSSI"));
                if (rssi != null) {
                    radioRssi.add(timeUs, Math.round(rssi * 100 / 254f));
                }
            }
            case "RSSI" -> {
                if (timeUs == null)
                    break;
                // ASSUMPTION: the receiver's signal strength is a fraction from 0 to 1.
                Float rssi = asFloat(firstField(fields, "RXRSSI", "RSSI"));
                t.add(RSSI, t.rssi, timeUs, rssi == null ? null : Math.round(rssi * 100));
            }

            case "MODE" -> {
                if (timeUs == null)
                    break;
                Integer mode = asInt(fields.get("Mode"));
                if (mode != null) {
                    String modeName = (vehicle == null ? Vehicle.COPTER : vehicle).modeName(mode);
                    t.add(FLIGHT_MODE, t.flightMode, timeUs, modeName);
                }
            }

            // ASSUMPTION: armed state derived from EV ids 10/11 - verify
            // against your firmware's LogEvent enum if this looks wrong.
            case "EV" -> {
                if (timeUs == null)
                    break;
                Integer id = asInt(fields.get("Id"));
                if (id != null && (id == EVENT_ARMED || id == EVENT_DISARMED)) {
                    if (t.armed.isEmpty() && t.getStartTimeUs() > 0) {
                        // Only changes are logged, so the state before the first
                        // change is its opposite. Without earlier samples there
                        // is no such time.
                        t.add(ARMED, t.armed, t.getStartTimeUs(), id != EVENT_ARMED);
                    }
                    t.add(ARMED, t.armed, timeUs, id == EVENT_ARMED);
                }
            }

            // Home moves with the aircraft until it is armed, and again after
            // it is disarmed. The origin is close to it and stands in for it.
            case "ORGN" -> {
                Integer origin = asInt(fields.get("Type"));
                boolean landed = !t.armed.isEmpty() && !t.armed.latest();
                if (t.getHome() == null || (origin != null && origin == HOME_ORIGIN && !landed)) {
                    Object latRaw = fields.get("Lat");
                    Object lngRaw = fields.get("Lng");
                    if (latRaw != null && lngRaw != null) {
                        double lat = ((Number) latRaw).longValue() / 1.0e7;
                        double lng = ((Number) lngRaw).longValue() / 1.0e7;
                        Object altRaw = fields.get("Alt");
                        double alt = altRaw != null ? ((Number) altRaw).doubleValue() : 0.0;
                        t.setHome(new Home(lat, lng, alt));
                    }
                }
            }

            default -> {
                // Message type not mapped to a Telemetry channel - ignored.
            }
        }
    }

    private void addBatteryFields(Telemetry t, long timeUs, Map<String, Object> fields) {
        Float volt = asFloat(fields.get("Volt"));
        Float curr = asFloat(fields.get("Curr"));
        Integer remPct = asInt(fields.get("RemPct"));
        addExtra(t, BATTERY_USED, t.batteryUsed, timeUs, asFloat(fields.get("CurrTot")));
        addExtra(t, BATTERY_POWER, t.batteryPower, timeUs, volt == null || curr == null ? null : volt * curr);
        t.add(BATTERY_VOLTAGE, t.batteryVoltage, timeUs, volt);
        t.add(BATTERY_CURRENT, t.batteryCurrent, timeUs, curr);
        // 255 means that the percentage is not known.
        t.add(BATTERY_REMAINING, t.batteryRemaining, timeUs, remPct == null || remPct > 100 ? null : remPct);
    }

    private void addExtra(Telemetry t, TelemetryCapability capability, ContinuousTimeSeries<Float> series,
                          long timeUs, Float value) {
        extras.add(() -> t.addExtra(capability, series, timeUs, value));
    }

    private void addSurface(Telemetry t, ContinuousTimeSeries<Float> series, long timeUs, Float value, float full) {
        addExtra(t, CONTROL_SURFACES, series, timeUs, value == null ? null : Math.clamp(value / full, -1, 1));
    }

    /** The columns are C1, C2 and so on. */
    private void addChannels(Telemetry t, TelemetryCapability capability, Long timeUs, Map<String, Object> fields) {
        for (int number = 1; number <= CHANNELS && timeUs != null; number++) {
            Integer pulse = asInt(fields.get("C" + number));
            if (pulse != null) {
                int channel = number;
                extras.add(() -> t.addChannel(capability, channel, timeUs, pulse));
            }
        }
    }

    /** The mission is written at the start of the log, and again when it changes. */
    private void addCommand(Map<String, Object> fields) {
        Integer total = asInt(fields.get("CTot"));
        Integer number = asInt(fields.get("CNum"));
        Integer command = asInt(fields.get("CId"));
        Long latitude = asLong(fields.get("Lat"));
        Long longitude = asLong(fields.get("Lng"));
        if (total == null || number == null || command == null || latitude == null || longitude == null) {
            return;
        }
        mission.keySet().removeIf(old -> old >= total || old.equals(number));
        // Number 0 is home.
        if (number > 0 && number < total && WAYPOINT_COMMANDS.contains(command) && (latitude != 0 || longitude != 0)) {
            mission.put(number, new Waypoint(number, latitude / 1e7, longitude / 1e7));
        }
    }

    private void detectVehicle(String message) {
        String text = message.toLowerCase(Locale.ROOT);
        for (Vehicle candidate : Vehicle.values()) {
            // The first match wins: later messages may mention other names.
            if (vehicle == null && text.contains(candidate.firmwareName())) {
                vehicle = candidate;
            }
        }
    }

    /** Logs repeat a message for each sensor; the overlay shows the first one. */
    private static boolean isFirstInstance(Map<String, Object> fields) {
        Integer instance = asInt(firstField(fields, "I", "Inst", "Instance", "C", "IMU"));
        return instance == null || instance == 0;
    }

    // -------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------

    private static Object firstField(Map<String, Object> fields, String... names) {
        for (String n : names) {
            Object v = fields.get(n);
            if (v != null)
                return v;
        }
        return null;
    }

    private static Float asFloat(Object o) {
        return o == null ? null : ((Number) o).floatValue();
    }

    private static Integer asInt(Object o) {
        return o == null ? null : ((Number) o).intValue();
    }

    private static Long asLong(Object o) {
        return o == null ? null : ((Number) o).longValue();
    }

    private Map<String, Object> readRecord(BinaryReader r, FormatDef def) {
        Map<String, Object> fields = new HashMap<>();
        String format = def.format();
        String[] columns = def.columns();
        for (int i = 0; i < format.length(); i++) {
            Object value = r.readByFormat(format.charAt(i));
            String colName = i < columns.length ? columns[i] : ("field" + i);
            fields.put(colName, value);
        }
        return fields;
    }

    // -------------------------------------------------------------------
    // Format table entry (from FMT records)
    // -------------------------------------------------------------------

    private static final class FormatDef {
        private final int type;
        private final String name;
        private final String format;
        private final String[] columns;
        private final int size;

        FormatDef(int type, String name, String format, String[] columns) {
            this.type = type;
            this.name = name;
            this.format = format;
            this.columns = columns;
            this.size = computeSize(format);
        }

        static FormatDef fromFmtRecord(Map<String, Object> fields) {
            int type = ((Number) fields.get("Type")).intValue();
            String name = String.valueOf(fields.get("Name"));
            String format = String.valueOf(fields.get("Format"));
            String columnsStr = String.valueOf(fields.get("Columns"));
            String[] columns = columnsStr.isEmpty() ? new String[0] : columnsStr.split(",");
            return new FormatDef(type, name, format, columns);
        }

        int type() { return type; }
        String name() { return name; }
        String format() { return format; }
        String[] columns() { return columns; }
        int size() { return size; }

        private static int computeSize(String format) {
            int total = 0;
            for (int i = 0; i < format.length(); i++) {
                total += fieldSize(format.charAt(i));
            }
            return total;
        }

        private static int fieldSize(char type) {
            return switch (type) {
                case 'b', 'B', 'M' -> 1;
                case 'h', 'H', 'c', 'C' -> 2;
                case 'i', 'I', 'f', 'n', 'E', 'e', 'L' -> 4;
                case 'd', 'Q', 'q' -> 8;
                case 'N' -> 16;
                case 'a', 'Z' -> 64;
                default -> throw new IllegalArgumentException("Unknown format char: " + type);
            };
        }
    }

    // -------------------------------------------------------------------
    // Little-endian byte[] reader (mirrors JS DataView usage in the
    // original DataflashParser, plus exact 64-bit ints - no float hack
    // needed since Java longs are natively 64-bit).
    // -------------------------------------------------------------------

    private static final class BinaryReader {
        private final byte[] data;
        private int pos = 0;

        BinaryReader(byte[] data) { this.data = data; }

        int position() { return pos; }
        void position(int p) { pos = p; }
        int remaining() { return data.length - pos; }

        /** Whether a record can end here: the next one follows, or the file ends. */
        boolean isRecordEnd(int p) {
            return p == data.length
                    || p + 1 < data.length && (data[p] & 0xFF) == HEAD1 && (data[p + 1] & 0xFF) == HEAD2;
        }

        int uint8() { return data[pos++] & 0xFF; }
        int int8() { return data[pos++]; }

        int uint16() {
            int v = (data[pos] & 0xFF) | ((data[pos + 1] & 0xFF) << 8);
            pos += 2;
            return v;
        }

        short int16() { return (short) uint16(); }

        long uint32() {
            long v = (data[pos] & 0xFFL)
                    | ((data[pos + 1] & 0xFFL) << 8)
                    | ((data[pos + 2] & 0xFFL) << 16)
                    | ((data[pos + 3] & 0xFFL) << 24);
            pos += 4;
            return v;
        }

        int int32() { return (int) uint32(); }

        long int64() {
            long v = 0;
            for (int i = 0; i < 8; i++) {
                v |= (data[pos + i] & 0xFFL) << (8 * i);
            }
            pos += 8;
            return v;
        }

        float float32() { return Float.intBitsToFloat(int32()); }
        double float64() { return Double.longBitsToDouble(int64()); }

        String fixedString(int len) {
            int end = pos;
            int limit = pos + len;
            while (end < limit && data[end] != 0)
                end++;
            String s = new String(data, pos, end - pos, StandardCharsets.US_ASCII);
            pos = limit;
            return s;
        }

        Object readByFormat(char type) {
            return switch (type) {
                case 'a' -> {
                    pos += 64;
                    yield null;
                } // int16_t[32], unused
                case 'b' -> (int) int8();
                case 'B' -> uint8();
                case 'h' -> (int) int16();
                case 'H' -> uint16();
                case 'i' -> int32();
                case 'I' -> uint32();
                case 'f' -> float32();
                case 'd' -> float64();
                case 'Q' -> int64(); // treated as signed long; ArduPilot values fit comfortably
                case 'q' -> int64();
                case 'n' -> fixedString(4);
                case 'N' -> fixedString(16);
                case 'Z' -> fixedString(64);
                case 'c' -> int16() / 100.0;
                case 'C' -> uint16() / 100.0;
                case 'E' -> uint32() / 100.0;
                case 'e' -> int32() / 100.0;
                case 'L' -> (long) int32();
                case 'M' -> uint8();
                default -> throw new IllegalArgumentException("Unknown format char: " + type);
            };
        }
    }
}

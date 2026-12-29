package com.nikipo.widgetoverlay.telemetry.parser;

import com.nikipo.widgetoverlay.telemetry.ContinuousTimeSeries;
import com.nikipo.widgetoverlay.telemetry.Home;
import com.nikipo.widgetoverlay.telemetry.Interpolation;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import com.nikipo.widgetoverlay.telemetry.TelemetryCapability;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static com.nikipo.widgetoverlay.telemetry.TelemetryCapability.*;

/**
 * Parses ground station logs (.tlog): MAVLink 1 or 2 packets, each preceded by
 * a big-endian timestamp in microseconds. Field positions follow the MAVLink
 * definition of each message.
 */
public final class TLogParser implements TelemetryParser {

    private static final int TIMESTAMP_BYTES = 8;
    private static final int CHECKSUM_BYTES = 2;
    private static final int MAVLINK_1 = 0xFE;
    private static final int MAVLINK_2 = 0xFD;
    private static final int AUTOPILOT_COMPONENT = 1;
    private static final int ARDUPILOT = 3; // MAV_AUTOPILOT_ARDUPILOTMEGA
    private static final int ARMED_FLAG = 0x80;

    /** Messages the overlay uses, with the checksum seed MAVLink assigns to each. */
    private enum Message {
        HEARTBEAT(0, 50), SYS_STATUS(1, 124), GPS_RAW_INT(24, 24), ATTITUDE(30, 39),
        GLOBAL_POSITION_INT(33, 104), RC_CHANNELS(65, 118), VFR_HUD(74, 20), WIND(168, 1),
        HOME_POSITION(242, 104), PARAM_VALUE(22, 220), RAW_IMU(27, 144), SERVO_OUTPUT_RAW(36, 222),
        NAV_CONTROLLER_OUTPUT(62, 183), BATTERY_STATUS(147, 154), VIBRATION(241, 90), STATUSTEXT(253, 83),
        AOA_SSA(11020, 205);

        private final int id;
        private final int checksumSeed;

        Message(int id, int checksumSeed) {
            this.id = id;
            this.checksumSeed = checksumSeed;
        }

        static Message find(int id) {
            return Arrays.stream(values()).filter(message -> message.id == id).findFirst().orElse(null);
        }
    }

    private Vehicle vehicle;
    private int systemId;
    /** The latest home position, until a heartbeat tells whether the vehicle has landed. */
    private Home newHome;

    private final ContinuousTimeSeries<Float> targetDistance = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    private final ContinuousTimeSeries<Float> targetBearing = new ContinuousTimeSeries<>(Interpolation.ANGLE);
    private final ContinuousTimeSeries<Float> wantedRoll = new ContinuousTimeSeries<>(Interpolation.SIGNED_ANGLE);
    private final ContinuousTimeSeries<Float> wantedPitch = new ContinuousTimeSeries<>(Interpolation.LINEAR);
    private boolean hasWanted;
    private final FlowAngles flowAngles = new FlowAngles();
    private final ControlSetup controlSetup = new ControlSetup();
    private final MessageLog messages = new MessageLog();

    @Override
    public Telemetry parse(Path file) throws IOException, ParserException {
        byte[] data = Files.readAllBytes(file);
        Telemetry telemetry = new Telemetry();
        int position = 0;
        while (position + TIMESTAMP_BYTES < data.length) {
            int length = readPacket(data, position, telemetry);
            // After damaged data, search byte by byte for the next packet.
            position += length > 0 ? length : 1;
        }
        updateHome(telemetry);
        flowAngles.addTo(telemetry);
        telemetry.addExtra(WAYPOINT, telemetry.targetDistance, targetDistance);
        telemetry.addExtra(WAYPOINT, telemetry.targetBearing, targetBearing);
        if (hasWanted) {
            wantedRoll.getBuffer().forEach(roll -> telemetry.wantedRoll.add(roll.timeUs(), roll.value()));
            wantedPitch.getBuffer().forEach(pitch -> telemetry.wantedPitch.add(pitch.timeUs(), pitch.value()));
        }
        controlSetup.addTo(telemetry);
        messages.addTo(telemetry);
        if (telemetry.getCapabilities().isEmpty()) {
            throw new ParserException("No ArduPilot telemetry found in " + file.getFileName());
        }
        return telemetry;
    }

    /** Returns the number of bytes used, or 0 if there is no valid packet here. */
    private int readPacket(byte[] data, int position, Telemetry telemetry) {
        int start = position + TIMESTAMP_BYTES;
        int magic = data[start] & 0xFF;
        if (magic != MAVLINK_1 && magic != MAVLINK_2) {
            return 0;
        }
        int headerBytes = magic == MAVLINK_1 ? 6 : 10;
        if (start + headerBytes > data.length) {
            return 0;
        }
        int payloadBytes = data[start + 1] & 0xFF;
        int payloadStart = start + headerBytes;
        int checksumStart = payloadStart + payloadBytes;
        boolean signed = magic == MAVLINK_2 && (data[start + 2] & 1) != 0;
        int end = checksumStart + CHECKSUM_BYTES + (signed ? 13 : 0);
        if (end > data.length) {
            return 0;
        }

        ByteBuffer bytes = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        int id = magic == MAVLINK_1 ? data[start + 5] & 0xFF
                : (data[start + 7] & 0xFF) | (data[start + 8] & 0xFF) << 8 | (data[start + 9] & 0xFF) << 16;
        Message message = Message.find(id);
        if (message == null) {
            return end - position;
        }
        if (checksum(data, start + 1, checksumStart,
                message.checksumSeed) != (bytes.getShort(checksumStart) & 0xFFFF)) {
            return 0;
        }

        long timeUs = ByteBuffer.wrap(data).getLong(position);
        int system = data[headerBytes == 6 ? start + 3 : start + 5] & 0xFF;
        int component = data[headerBytes == 6 ? start + 4 : start + 6] & 0xFF;
        // MAVLink 2 leaves out trailing zero bytes; copying into a larger
        // buffer puts them back.
        ByteBuffer payload = ByteBuffer.wrap(
                Arrays.copyOf(Arrays.copyOfRange(data, payloadStart, checksumStart), 255))
                .order(ByteOrder.LITTLE_ENDIAN);
        if (component == AUTOPILOT_COMPONENT && (system == systemId || message == Message.HEARTBEAT)) {
            handle(message, payload, system, timeUs, telemetry);
        }
        return end - position;
    }

    private void handle(Message message, ByteBuffer p, int system, long timeUs, Telemetry t) {
        switch (message) {
            case HEARTBEAT -> {
                Vehicle sender = vehicleFor(p.get(4) & 0xFF);
                if (sender == null || (vehicle != null && system != systemId)) {
                    return; // a ground station, or a second vehicle
                }
                vehicle = sender;
                systemId = system;
                if (p.get(5) == ARDUPILOT) { // others number their modes differently
                    t.add(FLIGHT_MODE, t.flightMode, timeUs, vehicle.modeName(p.getInt(0)));
                }
                if (!hasTarget(t)) {
                    // The vehicle can stop sending its target, so the last one must not stay.
                    setTarget(timeUs, Float.NaN, Float.NaN);
                }
                boolean armed = (p.get(6) & ARMED_FLAG) != 0;
                if (t.armed.isEmpty() || t.armed.latest() != armed) {
                    t.add(ARMED, t.armed, timeUs, armed);
                }
                updateHome(t);
            }
            case SYS_STATUS -> {
                t.addExtra(AUTOPILOT_LOAD, t.autopilotLoad, timeUs, unsigned(p, 12) / 10f);
                int millivolts = unsigned(p, 14);
                if (millivolts != 0xFFFF && p.getShort(16) != -1) {
                    t.addExtra(BATTERY_POWER, t.batteryPower, timeUs, millivolts / 1000f * p.getShort(16) / 100f);
                }
                if (millivolts != 0xFFFF) {
                    t.add(BATTERY_VOLTAGE, t.batteryVoltage, timeUs, millivolts / 1000f);
                }
                if (p.getShort(16) != -1) {
                    t.add(BATTERY_CURRENT, t.batteryCurrent, timeUs, p.getShort(16) / 100f);
                }
                if (p.get(30) != -1) {
                    t.add(BATTERY_REMAINING, t.batteryRemaining, timeUs, (int) p.get(30));
                }
            }
            case GPS_RAW_INT -> {
                t.add(GPS, t.gpsFix, timeUs, p.get(28) & 0xFF);
                if ((p.get(29) & 0xFF) != 0xFF) {
                    t.add(SATELLITES, t.satellites, timeUs, p.get(29) & 0xFF);
                }
                if (p.getInt(34) > 0) { // only in MAVLink 2
                    t.addExtra(GPS_ACCURACY, t.gpsAccuracy, timeUs, p.getInt(34) / 1000f);
                }
            }
            case ATTITUDE -> {
                float roll = (float) Math.toDegrees(p.getFloat(4));
                float pitch = (float) Math.toDegrees(p.getFloat(8));
                t.add(ROLL_PITCH, t.roll, timeUs, roll);
                t.add(ROLL_PITCH, t.pitch, timeUs, pitch);
                if (!t.flightMode.isEmpty() && t.flightMode.latest().equals("MANUAL")) {
                    // Nothing else is wanted then, and planes do not send it.
                    wantedRoll.add(timeUs, roll);
                    wantedPitch.add(timeUs, pitch);
                }
                t.add(HEADING, t.heading, timeUs, compass(Math.toDegrees(p.getFloat(12))));
            }
            case GLOBAL_POSITION_INT -> {
                t.addPosition(timeUs, p.getInt(4) / 1e7, p.getInt(8) / 1e7);
                t.add(ALTITUDE, t.altitude, timeUs, p.getInt(12) / 1000f);
                t.add(RELATIVE_ALTITUDE, t.relativeAltitude, timeUs, p.getInt(16) / 1000f);
            }
            case RC_CHANNELS -> {
                addChannels(t, TelemetryCapability.RC_CHANNELS, timeUs, p, 4, 1, 16);
                if ((p.get(41) & 0xFF) != 0xFF) {
                    t.add(RSSI, t.rssi, timeUs, Math.round((p.get(41) & 0xFF) * 100 / 254f));
                }
            }
            case VFR_HUD -> {
                t.add(AIR_SPEED, t.airSpeed, timeUs, p.getFloat(0));
                t.add(GROUND_SPEED, t.groundSpeed, timeUs, p.getFloat(4));
                t.add(CLIMB_RATE, t.climbRate, timeUs, p.getFloat(12));
                t.addExtra(THROTTLE, t.throttle, timeUs, (float) p.getShort(18));
            }
            case WIND -> {
                t.add(WIND_DIRECTION, t.windDirection, timeUs, compass(p.getFloat(0)));
                t.add(WIND_SPEED, t.windSpeed, timeUs, p.getFloat(4));
            }
            case HOME_POSITION ->
                newHome = new Home(p.getInt(0) / 1e7, p.getInt(4) / 1e7, p.getInt(8) / 1000.0);
            case PARAM_VALUE -> controlSetup.parameter(text(p, 8, 16), p.getFloat(0));
            case RAW_IMU -> {
                // Thousandths, and the axis points down.
                t.addExtra(G_FORCE, t.gForce, timeUs, -p.getShort(12) / 1000f);
                if (p.getShort(27) != 0) { // only in MAVLink 2
                    t.addExtra(AUTOPILOT_TEMPERATURE, t.autopilotTemperature, timeUs, p.getShort(27) / 100f);
                }
            }
            case SERVO_OUTPUT_RAW -> {
                if (p.get(20) == 0) { // the next port has the outputs after 16
                    addChannels(t, SERVO_OUTPUTS, timeUs, p, 4, 1, 8);
                    addChannels(t, SERVO_OUTPUTS, timeUs, p, 21, 9, 8);
                }
            }
            case NAV_CONTROLLER_OUTPUT -> {
                hasWanted = true;
                wantedRoll.add(timeUs, p.getFloat(0));
                wantedPitch.add(timeUs, p.getFloat(4));
                if (hasTarget(t)) {
                    setTarget(timeUs, unsigned(p, 24), compass(p.getShort(22)));
                }
            }
            case BATTERY_STATUS -> {
                if (p.get(32) == 0 && p.getInt(0) != -1) {
                    t.addExtra(BATTERY_USED, t.batteryUsed, timeUs, (float) p.getInt(0));
                }
            }
            case VIBRATION -> t.addExtra(TelemetryCapability.VIBRATION, t.vibration, timeUs,
                    Math.max(p.getFloat(8), Math.max(p.getFloat(12), p.getFloat(16))));
            // Texts of more than 50 letters are sent in parts, which have a number that is not 0 in common.
            case STATUSTEXT -> messages.add(timeUs, p.getShort(51) == 0 ? 0 : p.get(53) & 0xFF, text(p, 1, 50));
            case AOA_SSA -> flowAngles.add(timeUs, p.getFloat(8), p.getFloat(12));
        }
    }

    private static boolean hasTarget(Telemetry t) {
        return !t.flightMode.isEmpty() && Vehicle.hasTarget(t.flightMode.latest());
    }

    private void setTarget(long timeUs, float distance, float bearing) {
        targetDistance.add(timeUs, distance);
        targetBearing.add(timeUs, bearing);
    }

    private static void addChannels(Telemetry t, TelemetryCapability capability, long timeUs, ByteBuffer payload,
                                    int offset, int firstChannel, int count) {
        for (int i = 0; i < count; i++) {
            int pulse = unsigned(payload, offset + 2 * i);
            t.addChannel(capability, firstChannel + i, timeUs, pulse == 0xFFFF ? 0 : pulse);
        }
    }

    private static String text(ByteBuffer payload, int offset, int length) {
        byte[] bytes = new byte[length];
        payload.get(offset, bytes);
        String text = new String(bytes, StandardCharsets.UTF_8);
        int end = text.indexOf(0);
        return end < 0 ? text : text.substring(0, end);
    }

    /** ArduPilot moves home to the vehicle when it is disarmed, so a home after landing is not that of the flight. */
    private void updateHome(Telemetry t) {
        boolean landed = t.armed.size() > 1 && !t.armed.latest(); // only changes are stored
        if (newHome != null && (t.getHome() == null || !landed)) {
            t.setHome(newHome);
        }
        newHome = null;
    }

    /** Maps MAVLink's MAV_TYPE; returns null for anything that is not a vehicle. */
    private static Vehicle vehicleFor(int type) {
        return switch (type) {
            case 1, 19, 20, 21, 22, 23, 24, 25 -> Vehicle.PLANE;
            case 2, 3, 4, 13, 14, 15, 29, 35 -> Vehicle.COPTER;
            case 5 -> Vehicle.TRACKER;
            case 10, 11 -> Vehicle.ROVER;
            case 12 -> Vehicle.SUB;
            default -> null;
        };
    }

    private static int unsigned(ByteBuffer payload, int offset) {
        return payload.getShort(offset) & 0xFFFF;
    }

    private static float compass(double degrees) {
        return (float) ((degrees % 360 + 360) % 360);
    }

    /** CRC-16/MCRF4XX over the packet and the message's seed. */
    private static int checksum(byte[] data, int from, int to, int seed) {
        int crc = 0xFFFF;
        for (int i = from; i <= to; i++) {
            int value = ((i < to ? data[i] : seed) ^ crc) & 0xFF;
            value = (value ^ value << 4) & 0xFF;
            crc = (crc >> 8 ^ value << 8 ^ value << 3 ^ value >> 4) & 0xFFFF;
        }
        return crc;
    }
}

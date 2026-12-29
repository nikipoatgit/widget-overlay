package com.nikipo.widgetoverlay.telemetry.parser;

import java.util.Map;
import java.util.Set;

/** ArduPilot vehicle types. Each one numbers its flight modes differently. */
enum Vehicle {
    PLANE("arduplane", Map.ofEntries(
            Map.entry(0, "MANUAL"), Map.entry(1, "CIRCLE"), Map.entry(2, "STABILIZE"),
            Map.entry(3, "TRAINING"), Map.entry(4, "ACRO"), Map.entry(5, "FBWA"),
            Map.entry(6, "FBWB"), Map.entry(7, "CRUISE"), Map.entry(8, "AUTOTUNE"),
            Map.entry(10, "AUTO"), Map.entry(11, "RTL"), Map.entry(12, "LOITER"),
            Map.entry(13, "TAKEOFF"), Map.entry(14, "AVOID_ADSB"), Map.entry(15, "GUIDED"),
            Map.entry(16, "INITIALISING"), Map.entry(17, "QSTABILIZE"), Map.entry(18, "QHOVER"),
            Map.entry(19, "QLOITER"), Map.entry(20, "QLAND"), Map.entry(21, "QRTL"),
            Map.entry(22, "QAUTOTUNE"), Map.entry(23, "QACRO"), Map.entry(24, "THERMAL"),
            Map.entry(25, "LOITER_ALT_QLAND"), Map.entry(26, "AUTOLAND"), Map.entry(27, "GLIDE"))),
    COPTER("arducopter", Map.ofEntries(
            Map.entry(0, "STABILIZE"), Map.entry(1, "ACRO"), Map.entry(2, "ALT_HOLD"),
            Map.entry(3, "AUTO"), Map.entry(4, "GUIDED"), Map.entry(5, "LOITER"),
            Map.entry(6, "RTL"), Map.entry(7, "CIRCLE"), Map.entry(9, "LAND"),
            Map.entry(11, "DRIFT"), Map.entry(13, "SPORT"), Map.entry(14, "FLIP"),
            Map.entry(15, "AUTOTUNE"), Map.entry(16, "POSHOLD"), Map.entry(17, "BRAKE"),
            Map.entry(18, "THROW"), Map.entry(19, "AVOID_ADSB"), Map.entry(20, "GUIDED_NOGPS"),
            Map.entry(21, "SMART_RTL"), Map.entry(22, "FLOWHOLD"), Map.entry(23, "FOLLOW"),
            Map.entry(24, "ZIGZAG"), Map.entry(25, "SYSTEMID"), Map.entry(26, "AUTOROTATE"),
            Map.entry(27, "AUTO_RTL"), Map.entry(28, "TURTLE"))),
    SUB("ardusub", Map.ofEntries(
            Map.entry(0, "STABILIZE"), Map.entry(1, "ACRO"), Map.entry(2, "ALT_HOLD"),
            Map.entry(3, "AUTO"), Map.entry(4, "GUIDED"), Map.entry(7, "CIRCLE"),
            Map.entry(9, "SURFACE"), Map.entry(16, "POSHOLD"), Map.entry(19, "MANUAL"),
            Map.entry(20, "MOTOR_DETECT"), Map.entry(21, "SURFTRAK"))),
    ROVER("rover", Map.ofEntries(
            Map.entry(0, "MANUAL"), Map.entry(1, "ACRO"), Map.entry(3, "STEERING"),
            Map.entry(4, "HOLD"), Map.entry(5, "LOITER"), Map.entry(6, "FOLLOW"),
            Map.entry(7, "SIMPLE"), Map.entry(8, "DOCK"), Map.entry(9, "CIRCLE"),
            Map.entry(10, "AUTO"), Map.entry(11, "RTL"), Map.entry(12, "SMART_RTL"),
            Map.entry(15, "GUIDED"), Map.entry(16, "INITIALISING"))),
    TRACKER("tracker", Map.ofEntries(
            Map.entry(0, "MANUAL"), Map.entry(1, "STOP"), Map.entry(2, "SCAN"),
            Map.entry(3, "SERVO_TEST"), Map.entry(4, "GUIDED"), Map.entry(10, "AUTO"),
            Map.entry(16, "INITIALISING")));

    /** The modes in which the autopilot flies to a point. In others the log keeps an old one. */
    private static final Set<String> MODES_WITH_TARGET = Set.of("AUTO", "RTL", "LOITER", "GUIDED", "TAKEOFF",
            "AUTOLAND", "AVOID_ADSB", "QRTL");

    private final String firmwareName;
    private final Map<Integer, String> modes;

    Vehicle(String firmwareName, Map<Integer, String> modes) {
        this.firmwareName = firmwareName;
        this.modes = modes;
    }

    String firmwareName() {
        return firmwareName;
    }

    /** Modes that are newer than this list are shown with their number. */
    String modeName(int mode) {
        return modes.getOrDefault(mode, "MODE " + mode);
    }

    static boolean hasTarget(String mode) {
        return MODES_WITH_TARGET.contains(mode);
    }
}

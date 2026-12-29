package com.nikipo.widgetoverlay.telemetry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Finds the moments of a flight that are easy to recognise in a video. */
public final class FlightEvents {

    /** Percent. Landed aircraft stay below the first value, and flying needs more than the second one. */
    private static final double THROTTLE_LOW = 10;
    private static final double THROTTLE_HIGH = 25;
    /** Metres per second. Receivers report up to about 1 m/s while the aircraft stands still. */
    private static final double SPEED_LOW = 1;
    private static final double SPEED_HIGH = 3;
    /** Metres within a short time. The height of a parked aircraft drifts as much, but slowly. */
    private static final double CLIMB = 3;
    private static final long CLIMB_TIME_US = 10_000_000;
    /** Metres above the ground. A climb that begins higher is a part of the flight. */
    private static final double NEAR_GROUND = 10;

    private final Telemetry telemetry;
    private final List<TimedValue<String>> events = new ArrayList<>();

    private FlightEvents(Telemetry telemetry) {
        this.telemetry = telemetry;
    }

    /** The events in time order. The first one is always the start of the log. */
    public static List<TimedValue<String>> find(Telemetry telemetry) {
        return new FlightEvents(telemetry).find();
    }

    private List<TimedValue<String>> find() {
        long start = telemetry.getStartTimeUs();
        events.add(new TimedValue<>(start, "Log start"));
        List<Long> flights = addArming(start);
        addModes();
        for (int i = 0; i < flights.size(); i++) {
            addFlight(flights.get(i), i + 1 < flights.size() ? flights.get(i + 1) : Long.MAX_VALUE);
        }
        events.sort(Comparator.comparingLong(TimedValue::timeUs));
        return events;
    }

    /** Returns when each flight begins: with the arming, or with the log if no arming is recorded. */
    private List<Long> addArming(long start) {
        List<Long> flights = new ArrayList<>();
        Boolean previous = null;
        for (TimedValue<Boolean> sample : telemetry.armed.getBuffer()) {
            if (!sample.value().equals(previous)) {
                if (sample.timeUs() > start) {
                    events.add(new TimedValue<>(sample.timeUs(), sample.value() ? "Armed" : "Disarmed"));
                }
                if (sample.value()) {
                    flights.add(sample.timeUs());
                }
            }
            previous = sample.value();
        }
        return flights.isEmpty() ? List.of(start) : flights;
    }

    private void addModes() {
        String previous = null;
        for (TimedValue<String> sample : telemetry.flightMode.getBuffer()) {
            if (!sample.value().equals(previous)) {
                events.add(new TimedValue<>(sample.timeUs(), "Mode " + sample.value()));
                previous = sample.value();
            }
        }
    }

    private void addFlight(long from, long until) {
        boolean aboveHome = !telemetry.relativeAltitude.isEmpty();
        var heights = during(aboveHome ? telemetry.relativeAltitude : telemetry.altitude, from, until);
        double ground = aboveHome || heights.isEmpty() ? 0 : heights.getFirst().value().doubleValue();
        Long takeoff = climb(heights, ground);
        add("Takeoff", takeoff);
        // The landing is the same seen backwards.
        add("Landing", climb(heights.reversed(), ground));

        List<Long> moving = rises(during(telemetry.groundSpeed, from, until), SPEED_LOW, SPEED_HIGH);
        add("Starts moving", moving.isEmpty() ? null : moving.getFirst());
        List<Long> throttle = rises(during(telemetry.throttle, from, until), THROTTLE_LOW, THROTTLE_HIGH);
        if (takeoff != null) {
            // Pilots test the motor before, so the last time before the takeoff counts.
            throttle = throttle.stream().filter(timeUs -> timeUs <= takeoff).toList().reversed();
        }
        add("Throttle up", throttle.isEmpty() ? null : throttle.getFirst());
    }

    private void add(String name, Long timeUs) {
        if (timeUs != null) {
            events.add(new TimedValue<>(timeUs, name));
        }
    }

    /** The last moments at the low value before the high one is reached. */
    private static List<Long> rises(List<? extends TimedValue<? extends Number>> samples, double low, double high) {
        List<Long> rises = new ArrayList<>();
        Long lowTimeUs = null;
        for (TimedValue<? extends Number> sample : samples) {
            double value = sample.value().doubleValue();
            if (value <= low) {
                lowTimeUs = sample.timeUs();
            } else if (value >= high && lowTimeUs != null) {
                rises.add(lowTimeUs);
                lowTimeUs = null;
            }
        }
        return rises;
    }

    /** The moment at which the first quick climb leaves the ground, or null. */
    private static Long climb(List<? extends TimedValue<? extends Number>> heights, double ground) {
        int first = 0;
        for (int i = 0; i < heights.size(); i++) {
            long timeUs = heights.get(i).timeUs();
            // The time runs backwards for a landing.
            while (Math.abs(timeUs - heights.get(first).timeUs()) > CLIMB_TIME_US) {
                first++;
            }
            var recent = heights.subList(first, i + 1);
            double lowest = recent.stream().mapToDouble(height -> height.value().doubleValue()).min().orElseThrow();
            if (lowest <= ground + NEAR_GROUND && heights.get(i).value().doubleValue() >= lowest + CLIMB) {
                return recent.reversed().stream().filter(height -> height.value().doubleValue() <= lowest + 1)
                        .findFirst().orElseThrow().timeUs();
            }
        }
        return null;
    }

    private static <T extends Number> List<TimedValue<T>> during(TimeSeries<T, ?> series, long from, long until) {
        return series.getBuffer().stream().filter(sample -> sample.timeUs() >= from && sample.timeUs() < until)
                .toList();
    }
}

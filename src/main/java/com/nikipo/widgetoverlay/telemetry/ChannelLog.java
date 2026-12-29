package com.nikipo.widgetoverlay.telemetry;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * The channels of a receiver or of the servo outputs, by number. The values are pulses in microseconds, and not a
 * number while there is no signal.
 */
public final class ChannelLog {

    private final Map<Integer, ContinuousTimeSeries<Float>> all = new HashMap<>();
    private final SortedMap<Integer, ContinuousTimeSeries<Float>> used = new TreeMap<>();
    private final Map<Integer, String> names = new HashMap<>();

    /** @param microseconds 0 if the channel has no signal */
    public void add(int number, long timeUs, int microseconds) {
        ContinuousTimeSeries<Float> series = all.computeIfAbsent(number,
                key -> new ContinuousTimeSeries<>(Interpolation.LINEAR));
        series.add(timeUs, microseconds > 0 ? (float) microseconds : Float.NaN);
        if (microseconds > 0) {
            used.putIfAbsent(number, series);
        }
    }

    public void name(int number, String name) {
        names.put(number, name);
    }

    /** Empty if the log does not tell what the channel is for. */
    public String name(int number) {
        return names.getOrDefault(number, "");
    }

    /** Only channels that ever had a signal. */
    public SortedMap<Integer, ContinuousTimeSeries<Float>> used() {
        return Collections.unmodifiableSortedMap(used);
    }
}

package com.nikipo.ardupilotoverlay.telemetry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Time-ordered samples of one telemetry channel.
 *
 * @param <T> type of the recorded values
 * @param <S> type returned when sampling at an arbitrary time
 */
public abstract class TimeSeries<T, S> {

    private final List<TimedValue<T>> samples = new ArrayList<>();
    // Playback normally advances monotonically, so remembering the last match
    // avoids a binary search for every rendered frame.
    private int cursor = 0;

    /** Samples must be added in time order. */
    public void add(long timeUs, T value) {
        samples.add(new TimedValue<>(timeUs, value));
    }

    public int size() {
        return samples.size();
    }

    public boolean isEmpty() {
        return samples.isEmpty();
    }

    public T latest() {
        return samples.getLast().value();
    }

    public List<TimedValue<T>> getBuffer() {
        return Collections.unmodifiableList(samples);
    }

    /** Value at the given time. The series must not be empty. */
    public abstract S sample(long timeUs);

    protected TimedValue<T> get(int index) {
        return samples.get(index);
    }

    /** Index of the last sample at or before the time, or 0 if there is none. */
    protected int indexAt(long timeUs) {
        if (samples.isEmpty()) {
            throw new IllegalStateException("The series has no samples");
        }
        if (timeUs < samples.get(cursor).timeUs()) {
            cursor = binarySearch(timeUs);
        }
        while (cursor + 1 < samples.size() && samples.get(cursor + 1).timeUs() <= timeUs) {
            cursor++;
        }
        return cursor;
    }

    private int binarySearch(long timeUs) {
        int lo = 0;
        int hi = samples.size() - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            long time = samples.get(mid).timeUs();
            if (time < timeUs) {
                lo = mid + 1;
            } else if (time > timeUs) {
                hi = mid - 1;
            } else {
                return mid;
            }
        }
        return Math.max(0, hi);
    }
}

package com.nikipo.ardupilotoverlay.telemetry;

/** Channel whose last value holds until the next sample, such as flight mode. */
public class DiscreteTimeSeries<T> extends TimeSeries<T, T> {

    @Override
    public T sample(long timeUs) {
        return get(indexAt(timeUs)).value();
    }
}

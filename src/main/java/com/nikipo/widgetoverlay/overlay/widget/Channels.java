package com.nikipo.widgetoverlay.overlay.widget;

import java.util.List;

/** The channels of a receiver or of the servo outputs that are used. The list is the same for the whole log. */
public record Channels(List<Channel> all) {

    /** @param microseconds length of the pulse, or not a number while there is no signal */
    public record Channel(int number, String name, double microseconds) {
    }

    public Channels {
        all = List.copyOf(all);
    }
}

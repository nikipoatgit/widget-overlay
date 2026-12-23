package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;

import java.util.List;

/** All styles of one category. */
public interface StyleFamily {

    /** In the order of the gallery. The first one is used for new widgets. There is at least one for every kind. */
    List<WidgetStyle> styles(Subject subject);
}

package com.nikipo.ardupilotoverlay.overlay.style;

import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;

import java.util.List;

/** All styles of one category. */
public interface StyleFamily {

    /** In the order of the gallery. The first one is used for new widgets. There is at least one for every kind. */
    List<WidgetStyle> styles(Subject subject);

    /** One family for each category, in the order of the gallery. */
    static List<StyleFamily> all() {
        return List.of(new GlassFamily(), new MinimalFamily(), new ArcFamily(), new CardsFamily(), new LaunchFamily(),
                new BroadcastFamily(), new RacingFamily(), new CockpitFamily(), new ClassicFamily(), new HudFamily());
    }
}

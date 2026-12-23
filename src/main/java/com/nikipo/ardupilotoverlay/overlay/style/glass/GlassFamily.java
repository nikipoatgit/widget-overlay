package com.nikipo.ardupilotoverlay.overlay.style.glass;

import com.nikipo.ardupilotoverlay.overlay.style.StyleFamily;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;

import java.util.List;

/** Capsules and panes of smoked glass with a bright rim. */
public final class GlassFamily implements StyleFamily {

    @Override
    public List<WidgetStyle> styles(Subject subject) {
        return switch (subject.kind()) {
            case NUMBER -> List.of(text(subject), new GlassCapsuleStyle(subject));
            case RANGE -> List.of(new GlassLevelStyle(subject), text(subject), new GlassRingStyle(subject),
                    new GlassCapsuleStyle(subject));
            case CLIMB -> List.of(new GlassClimbStyle(subject), text(subject), new GlassCapsuleStyle(subject));
            case BATTERY -> List.of(new GlassBatteryStyle(subject), text(subject), new GlassRingStyle(subject),
                    new GlassCapsuleStyle(subject));
            case SIGNAL -> List.of(new GlassSignalStyle(subject), text(subject), new GlassRingStyle(subject),
                    new GlassCapsuleStyle(subject));
            case HEADING -> List.of(new GlassStripStyle(subject), text(subject), new GlassCompassStyle(subject),
                    new GlassCapsuleStyle(subject));
            case WIND_DIRECTION -> List.of(new GlassCompassStyle(subject), text(subject),
                    new GlassCapsuleStyle(subject));
            case STATE -> List.of(new GlassPillStyle(subject), text(subject), new GlassCapsuleStyle(subject));
            case ATTITUDE -> List.of(new GlassHorizonStyle(), new GlassTiltStyle(), text(subject));
            case POSITION -> List.of(new GlassTextStyle(subject, 36), new GlassCoordinatesStyle(subject));
            case MAP -> List.of(GlassMapStyle.wholeFlight(), GlassMapStyle.following());
        };
    }

    private static WidgetStyle text(Subject subject) {
        return new GlassTextStyle(subject, 50);
    }
}

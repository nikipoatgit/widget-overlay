package com.nikipo.ardupilotoverlay.overlay.style.racing;

import com.nikipo.ardupilotoverlay.overlay.style.MapLook;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StyleFamily;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;

import java.util.List;

/** Slanted plates, segments that light up and large numbers, like the display of a racing car. */
public final class RacingFamily implements StyleFamily {

    private static final StyleCategory CATEGORY = StyleCategory.RACING;

    @Override
    public List<WidgetStyle> styles(Subject subject) {
        return switch (subject.kind()) {
            case RANGE -> List.of(new RacingTachStyle(CATEGORY, subject), new RacingBarStyle(CATEGORY, subject),
                    blade(subject, 96), text(subject));
            case CLIMB -> List.of(new RacingChevronStyle(CATEGORY, subject), new RacingBarStyle(CATEGORY, subject),
                    text(subject));
            case BATTERY -> List.of(RacingCellsStyle.battery(CATEGORY, subject), new RacingFuelStyle(CATEGORY, subject),
                    text(subject));
            case SIGNAL -> List.of(RacingCellsStyle.signal(CATEGORY, subject), blade(subject, 72), text(subject));
            case HEADING -> List.of(new RacingHeadingStyle(CATEGORY, subject),
                    new RacingCompassStyle(CATEGORY, subject), text(subject));
            case WIND_DIRECTION -> List.of(new RacingWindStyle(CATEGORY, subject), text(subject));
            case STATE -> List.of(new RacingTagStyle(CATEGORY, subject), blade(subject, 72));
            case ATTITUDE -> List.of(new RacingLeanStyle(CATEGORY), new RacingBallStyle(CATEGORY), text(subject));
            case NUMBER -> List.of(text(subject), blade(subject, 72));
            case POSITION -> List.of(
                    new RacingTextStyle(CATEGORY, subject, RacingTextStyle.LOOK.withSizes(42, 19)), blade(subject, 46));
            case MAP -> List.of(
                    new RacingMapStyle(CATEGORY, "racingCircuit", "Circuit",
                            MapLook.wholeFlight(RacingStyle.plate().hidden()).withSize(380, 300)),
                    new RacingMapStyle(CATEGORY, "racingRadar", "Follow map",
                            MapLook.following(PanelLook.disc(RacingStyle.PLATE, 0)).withSize(280, 280)),
                    new RacingMapStyle(CATEGORY, "racingSpeedMap", "Speed map",
                            MapLook.wholeFlight(PanelLook.box(RacingStyle.PLATE, 6, 0)).withSize(420, 300)
                                    .coloredBySpeed()));
        };
    }

    private static WidgetStyle text(Subject subject) {
        return new RacingTextStyle(CATEGORY, subject, RacingTextStyle.LOOK);
    }

    private static WidgetStyle blade(Subject subject, double size) {
        return new RacingBladeStyle(CATEGORY, subject, size);
    }
}

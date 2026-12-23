package com.nikipo.ardupilotoverlay.overlay.style.launch;

import com.nikipo.ardupilotoverlay.overlay.style.MapLook;
import com.nikipo.ardupilotoverlay.overlay.style.MapStyle;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StyleFamily;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;

import java.util.List;

/** Calm black and white, like the data shown during a rocket launch: near-black discs, thin rings, small capitals. */
public final class LaunchFamily implements StyleFamily {

    private static final StyleCategory CATEGORY = StyleCategory.LAUNCH;

    @Override
    public List<WidgetStyle> styles(Subject subject) {
        return switch (subject.kind()) {
            case RANGE, BATTERY, SIGNAL -> List.of(new LaunchDialStyle(CATEGORY, subject),
                    new LaunchBandStyle(CATEGORY, subject), new LaunchTimelineStyle(CATEGORY, subject),
                    new LaunchRowStyle(CATEGORY, subject));
            case CLIMB -> List.of(new LaunchDialStyle(CATEGORY, subject), new LaunchTimelineStyle(CATEGORY, subject),
                    new LaunchBandStyle(CATEGORY, subject), new LaunchRowStyle(CATEGORY, subject));
            case HEADING -> List.of(new LaunchHeadingStyle(CATEGORY, subject),
                    new LaunchCourseStyle(CATEGORY, subject), new LaunchRowStyle(CATEGORY, subject));
            case WIND_DIRECTION -> List.of(new LaunchHeadingStyle(CATEGORY, subject),
                    new LaunchRowStyle(CATEGORY, subject));
            case STATE -> List.of(new LaunchStatusStyle(CATEGORY, subject),
                    new LaunchStateDiscStyle(CATEGORY, subject), new LaunchRowStyle(CATEGORY, subject));
            case ATTITUDE -> List.of(new LaunchAttitudeStyle(CATEGORY), new LaunchTiltStyle(CATEGORY, subject),
                    new LaunchRowStyle(CATEGORY, subject));
            case NUMBER, POSITION -> List.of(new LaunchRowStyle(CATEGORY, subject),
                    new LaunchBandStyle(CATEGORY, subject));
            case MAP -> maps();
        };
    }

    private static List<WidgetStyle> maps() {
        PanelLook disc = PanelLook.disc(LaunchText.PLATE, 0);
        return List.of(
                new MapStyle(CATEGORY, "launchMap", "Launch map",
                        monochrome(MapLook.wholeFlight(disc.withBorder(3, "#ffffff66")).withSize(340, 340))),
                new MapStyle(CATEGORY, "launchRange", "Launch range map",
                        monochrome(MapLook.following(disc).withSize(340, 340))),
                new MapStyle(CATEGORY, "launchTrack", "Launch track", monochrome(MapLook.wholeFlight(
                        PanelLook.box(LaunchText.PLATE, 6, 0)).withSize(460, 260).withArrow().withDetails())));
    }

    private static MapLook monochrome(MapLook look) {
        return look.withColors(LaunchText.WHITE, LaunchText.WHITE).withFont("Titillium");
    }
}

package com.nikipo.ardupilotoverlay.overlay.style.cockpit;

import com.nikipo.ardupilotoverlay.overlay.style.MapLook;
import com.nikipo.ardupilotoverlay.overlay.style.MapStyle;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StyleFamily;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.style.TextLook;
import com.nikipo.ardupilotoverlay.overlay.style.TextStyle;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;

import java.util.ArrayList;
import java.util.List;

/** Modern flight displays: dark glass, white scales, boxed values and one pale cyan accent. */
public final class CockpitFamily implements StyleFamily {

    private static final StyleCategory CATEGORY = StyleCategory.COCKPIT;
    private static final TextLook READOUT = TextLook.PLAIN.withFont("B612").withSizes(42, 20)
            .withColors("#ffffffff", "#ffffffd0", "#6fd6ecff").withPanel(PanelLook.box(CockpitStyle.GLASS, 8, 14));

    @Override
    public List<WidgetStyle> styles(Subject subject) {
        List<WidgetStyle> all = new ArrayList<>(instruments(subject));
        if (subject.kind() != Subject.Kind.MAP) {
            all.add(new TextStyle(CATEGORY, "readout", "Readout", subject, READOUT));
        }
        return all;
    }

    private static List<WidgetStyle> instruments(Subject subject) {
        return switch (subject.kind()) {
            case RANGE -> List.of(new TapeStyle(CATEGORY, subject), new CockpitDrumStyle(CATEGORY, subject),
                    new CockpitColumnStyle(CATEGORY, subject), new CockpitStripStyle(CATEGORY, subject),
                    new CockpitDataStyle(CATEGORY, subject));
            case CLIMB -> List.of(new CockpitVsiStyle(CATEGORY, subject), new ClimbStyle(CATEGORY, subject),
                    new CockpitDataStyle(CATEGORY, subject));
            case BATTERY, SIGNAL -> List.of(new CockpitStripStyle(CATEGORY, subject),
                    new CockpitColumnStyle(CATEGORY, subject), new CockpitDataStyle(CATEGORY, subject));
            case HEADING -> List.of(new CompassTapeStyle(CATEGORY, subject), new CockpitArcStyle(CATEGORY, subject),
                    new CompassStyle(CATEGORY, subject), new CockpitDataStyle(CATEGORY, subject));
            case WIND_DIRECTION -> List.of(new CockpitWindStyle(CATEGORY, subject),
                    new CompassStyle(CATEGORY, subject), new CockpitDataStyle(CATEGORY, subject));
            case STATE -> List.of(new CockpitAnnunciatorStyle(CATEGORY, subject),
                    new CockpitDataStyle(CATEGORY, subject));
            case ATTITUDE -> List.of(new CockpitDisplayStyle(CATEGORY), new HorizonStyle(CATEGORY));
            case POSITION -> List.of(new CockpitPositionStyle(CATEGORY, subject));
            case NUMBER -> List.of(new CockpitDataStyle(CATEGORY, subject));
            case MAP -> List.of(new CockpitNavStyle(CATEGORY),
                    new MapStyle(CATEGORY, "radar", "Radar", MapLook.following(PanelLook.disc(CockpitStyle.GLASS, 0))
                            .withFont("B612").withColors("#6fd6ecff", "#ffffffff")),
                    new MapStyle(CATEGORY, "cockpitChart", "Chart", MapLook.wholeFlight(
                                    PanelLook.box(CockpitStyle.GLASS, 8, 0)).withSize(360, 300).withArrow()
                            .withDetails().withFont("B612").withColors("#6fd6ecff", "#ffffffff")));
        };
    }
}

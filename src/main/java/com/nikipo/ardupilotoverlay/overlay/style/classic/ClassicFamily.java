package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.MapLook;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StyleFamily;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.style.TextLook;
import com.nikipo.ardupilotoverlay.overlay.style.TextStyle;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;

import java.util.List;

/** Flat, matte instruments with printed scales and orange needles. */
public final class ClassicFamily implements StyleFamily {

    private static final StyleCategory CATEGORY = StyleCategory.CLASSIC;

    private static final TextLook WINDOW = TextLook.PLAIN.withFont("Condensed").withSizes(52, 20)
            .withColors(ClassicInk.WHITE, "#f5f2ebcc", ClassicInk.ORANGE)
            .withPanel(PanelLook.box(ClassicInk.FACE, 12, 14));

    @Override
    public List<WidgetStyle> styles(Subject subject) {
        WidgetStyle window = new TextStyle(CATEGORY, "classicText", "Window", subject, WINDOW);
        return switch (subject.kind()) {
            case RANGE -> List.of(new ClassicDialStyle(CATEGORY, subject), new ClassicLightStyle(CATEGORY, subject),
                    new ClassicHalfStyle(CATEGORY, subject), new ClassicCornerStyle(CATEGORY, subject), window);
            case CLIMB -> List.of(new ClassicClimbStyle(CATEGORY, subject), new ClassicVarioStyle(CATEGORY, subject),
                    window);
            case BATTERY -> List.of(new ClassicChargeStyle(CATEGORY, subject), new ClassicHalfStyle(CATEGORY, subject),
                    new ClassicDialStyle(CATEGORY, subject), window);
            case SIGNAL -> List.of(new ClassicSignalStyle(CATEGORY, subject), new ClassicHalfStyle(CATEGORY, subject),
                    window);
            case HEADING -> List.of(new ClassicCardStyle(CATEGORY, subject),
                    new ClassicSegmentStyle(CATEGORY, subject), window);
            case WIND_DIRECTION -> List.of(new ClassicWindStyle(CATEGORY, subject), window);
            case STATE -> List.of(new ClassicFlagStyle(CATEGORY, subject), new ClassicBannerStyle(CATEGORY, subject),
                    window);
            case ATTITUDE -> List.of(new ClassicBallStyle(CATEGORY), new ClassicHorizonStyle(CATEGORY), window);
            case NUMBER, POSITION -> List.of(new ClassicCounterStyle(CATEGORY, subject), window);
            case MAP -> List.of(
                    new ClassicMapStyle(CATEGORY, "classicMap", "Round map",
                            MapLook.wholeFlight(ClassicMapStyle.face())),
                    new ClassicMapStyle(CATEGORY, "classicFollow", "Round map, following",
                            MapLook.following(ClassicMapStyle.face())));
        };
    }
}

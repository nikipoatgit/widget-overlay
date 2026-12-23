package com.nikipo.ardupilotoverlay.overlay.style.hud;

import com.nikipo.ardupilotoverlay.overlay.style.Icon;
import com.nikipo.ardupilotoverlay.overlay.style.MapLook;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StyleFamily;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.style.TextLook;
import com.nikipo.ardupilotoverlay.overlay.style.TextStyle;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;

import java.util.List;

/** Line drawings in one colour, like a head-up display, and white symbols as in video goggles. */
public final class HudFamily implements StyleFamily {

    private static final StyleCategory CATEGORY = StyleCategory.HUD;

    @Override
    public List<WidgetStyle> styles(Subject subject) {
        return switch (subject.kind()) {
            case ATTITUDE -> List.of(new HudStyle(CATEGORY), new HudHorizonStyle(CATEGORY), text(subject));
            case MAP -> List.of(
                    new HudMapStyle(CATEGORY, "hudMap", "Wire map", map(MapLook.wholeFlight(PanelLook.none()))),
                    new HudMapStyle(CATEGORY, "hudRadar", "Radar",
                            map(MapLook.following(PanelLook.disc(PanelLook.none().color(), 16).hidden()))));
            case RANGE -> range(subject);
            case CLIMB -> List.of(new HudClimbStyle(CATEGORY, subject), goggles(subject), bracket(subject));
            case BATTERY -> List.of(new HudBatteryStyle(CATEGORY, subject), goggles(subject), bracket(subject));
            case SIGNAL -> List.of(new HudSignalStyle(CATEGORY, subject), goggles(subject), bracket(subject));
            case HEADING -> List.of(new HudHeadingStyle(CATEGORY, subject), goggles(subject),
                    new HudRoseStyle(CATEGORY, subject), bracket(subject));
            case WIND_DIRECTION -> List.of(new HudRoseStyle(CATEGORY, subject), goggles(subject), bracket(subject));
            case STATE -> List.of(new HudStateStyle(CATEGORY, subject), goggles(subject), text(subject));
            case NUMBER, POSITION -> List.of(bracket(subject), goggles(subject), text(subject));
        };
    }

    /** A tall scale suits speed and height; it would be too much for the current or the wind. */
    private static List<WidgetStyle> range(Subject subject) {
        WidgetStyle tape = new HudTapeStyle(CATEGORY, subject);
        WidgetStyle dial = new HudDialStyle(CATEGORY, subject);
        return subject.icon() == Icon.SPEED || subject.icon() == Icon.ALTITUDE
                ? List.of(tape, goggles(subject), bracket(subject), dial, text(subject))
                : List.of(bracket(subject), goggles(subject), dial, tape, text(subject));
    }

    private static WidgetStyle bracket(Subject subject) {
        return new HudBracketStyle(CATEGORY, subject);
    }

    private static WidgetStyle goggles(Subject subject) {
        return new HudGogglesStyle(CATEGORY, subject);
    }

    private static WidgetStyle text(Subject subject) {
        return new TextStyle(CATEGORY, "hudText", "HUD text", subject, TextLook.PLAIN.withFont(HudLook.FONT)
                .withMark("Line").withSizes(44, 20)
                .withColors(HudLook.GREEN, HudLook.LABEL.defaultValue(), HudLook.GREEN));
    }

    private static MapLook map(MapLook look) {
        return look.withSize(340, 340).withFont(HudLook.FONT).withColors(HudLook.GREEN, HudLook.WHITE);
    }
}

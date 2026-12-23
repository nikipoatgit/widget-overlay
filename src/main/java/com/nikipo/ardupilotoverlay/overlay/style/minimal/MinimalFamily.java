package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.MapLook;
import com.nikipo.ardupilotoverlay.overlay.style.MapStyle;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StyleFamily;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.style.TextLook;
import com.nikipo.ardupilotoverlay.overlay.style.TextStyle;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;

import java.util.List;

/** Large type and thin lines without backgrounds, with one warm accent. */
public final class MinimalFamily implements StyleFamily {

    private static final StyleCategory CATEGORY = StyleCategory.MINIMAL;
    private static final String ACCENT = MinimalDrawing.ACCENT.defaultValue();
    private static final TextLook TEXT = TextLook.PLAIN.withFont(MinimalDrawing.FONT).withSizes(50, 20)
            .withColors("#ffffffff", MinimalDrawing.LABEL.defaultValue(), ACCENT);

    @Override
    public List<WidgetStyle> styles(Subject subject) {
        WidgetStyle text = new TextStyle(CATEGORY, "minimal", "Text with line", subject, TEXT.withMark("Line"));
        WidgetStyle icon = new TextStyle(CATEGORY, "icon", "Text with icon", subject, TEXT.withMark("Icon"));
        return switch (subject.kind()) {
            case NUMBER -> List.of(figure(subject), text, icon);
            case RANGE -> List.of(figure(subject), bar(subject), column(subject),
                    new MinimalRulerStyle(CATEGORY, subject), text, icon);
            case CLIMB -> List.of(bar(subject), column(subject), figure(subject), text, icon);
            case BATTERY -> List.of(new MinimalBatteryStyle(CATEGORY, subject), bar(subject), dots(subject),
                    text, icon);
            case SIGNAL -> List.of(dots(subject), new MinimalStepsStyle(CATEGORY, subject), bar(subject), text, icon);
            case HEADING -> List.of(new MinimalCompassStyle(CATEGORY, subject), new MinimalVaneStyle(CATEGORY, subject),
                    figure(subject), text, icon);
            case WIND_DIRECTION -> List.of(new MinimalVaneStyle(CATEGORY, subject), figure(subject), text, icon);
            case STATE -> List.of(new MinimalStateStyle(CATEGORY, subject), text, icon);
            case ATTITUDE -> List.of(new MinimalHorizonStyle(CATEGORY), new MinimalCircleStyle(CATEGORY), text, icon);
            case POSITION -> List.of(new PositionStyle(CATEGORY, subject), text, icon);
            case MAP -> List.of(
                    new MapStyle(CATEGORY, "route", "Route", map(MapLook.wholeFlight(PanelLook.none()))),
                    new MapStyle(CATEGORY, "minimalAround", "Around the aircraft",
                            map(MapLook.following(PanelLook.disc("#0f172a99", 0).hidden())).withSize(300, 300)));
        };
    }

    private static MapLook map(MapLook look) {
        return look.withColors(ACCENT, "#ffffffff").withFont(MinimalDrawing.FONT);
    }

    private static WidgetStyle figure(Subject subject) {
        return new MinimalFigureStyle(CATEGORY, subject);
    }

    private static WidgetStyle bar(Subject subject) {
        return new BarStyle(CATEGORY, subject);
    }

    private static WidgetStyle column(Subject subject) {
        return new MinimalColumnStyle(CATEGORY, subject);
    }

    private static WidgetStyle dots(Subject subject) {
        return new MinimalDotsStyle(CATEGORY, subject);
    }
}

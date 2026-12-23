package com.nikipo.widgetoverlay.overlay.style.arc;

import com.nikipo.widgetoverlay.overlay.style.MapLook;
import com.nikipo.widgetoverlay.overlay.style.MapStyle;
import com.nikipo.widgetoverlay.overlay.style.PanelLook;
import com.nikipo.widgetoverlay.overlay.style.StyleFamily;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.style.TextLook;
import com.nikipo.widgetoverlay.overlay.style.TextStyle;
import com.nikipo.widgetoverlay.overlay.widget.StyleCategory;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;

import java.util.List;

/** Open arcs without a dial behind them: a dim track, a bright fill and large round numbers. */
public final class ArcFamily implements StyleFamily {

    private static final StyleCategory CATEGORY = StyleCategory.ARC;
    private static final TextLook TEXT = TextLook.PLAIN.withFont(ArcDrawing.FONT)
            .withColors("#ffffffff", "#fffffff0", "#22d3eeff");

    @Override
    public List<WidgetStyle> styles(Subject subject) {
        WidgetStyle text = new TextStyle(CATEGORY, "arcText", "Arc text", subject, TEXT);
        return switch (subject.kind()) {
            case RANGE -> List.of(new GaugeStyle(CATEGORY, subject), new ArcSideStyle(CATEGORY, subject),
                    new ArcDomeStyle(CATEGORY, subject), text);
            case CLIMB -> List.of(new ArcClimbStyle(CATEGORY, subject), new ArcSideStyle(CATEGORY, subject),
                    new GaugeStyle(CATEGORY, subject), text);
            case BATTERY -> List.of(new ArcSegmentsStyle(CATEGORY, subject), new ArcSideStyle(CATEGORY, subject),
                    new GaugeStyle(CATEGORY, subject), text);
            case SIGNAL -> List.of(new ArcWavesStyle(CATEGORY, subject), new ArcSegmentsStyle(CATEGORY, subject),
                    new GaugeStyle(CATEGORY, subject), text);
            case HEADING -> List.of(new ArcCompassStyle(CATEGORY, subject), new ArcRoseStyle(CATEGORY, subject), text);
            case WIND_DIRECTION -> List.of(new ArcRoseStyle(CATEGORY, subject), text);
            case ATTITUDE -> List.of(new ArcHorizonStyle(CATEGORY), new ArcLeanStyle(CATEGORY), text);
            case MAP -> List.of(new ArcMapStyle(CATEGORY), new MapStyle(CATEGORY, "speedMap", "Speed map",
                    MapLook.wholeFlight(PanelLook.box("#0f172a80", 18, 0)).coloredBySpeed()
                            .withFont(ArcDrawing.FONT)));
            case NUMBER, STATE, POSITION ->
                List.of(new ArcBadgeStyle(CATEGORY, subject), new ArcBracketStyle(CATEGORY, subject), text);
        };
    }
}

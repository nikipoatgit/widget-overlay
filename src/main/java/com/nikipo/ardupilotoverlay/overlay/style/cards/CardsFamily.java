package com.nikipo.ardupilotoverlay.overlay.style.cards;

import com.nikipo.ardupilotoverlay.overlay.style.MapLook;
import com.nikipo.ardupilotoverlay.overlay.style.MapStyle;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.StyleFamily;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;

import java.util.List;

/** Solid tiles with a small label and a bold value, in dark slate or a pale tint. The second style is always pale. */
public final class CardsFamily implements StyleFamily {

    private static final CardsTheme DARK = CardsTheme.DARK;
    private static final CardsTheme LIGHT = CardsTheme.LIGHT;

    @Override
    public List<WidgetStyle> styles(Subject subject) {
        return switch (subject.kind()) {
            case NUMBER -> List.of(new CardsValueStyle(subject, DARK), new CardsBadgeStyle(subject, LIGHT));
            case RANGE -> List.of(new CardsRangeStyle(subject, DARK), new CardsBadgeStyle(subject, LIGHT),
                    new CardsScaleStyle(subject, DARK), new CardsFillStyle(subject, DARK),
                    new CardsValueStyle(subject, DARK));
            case CLIMB -> List.of(new CardsClimbStyle(subject, DARK), new CardsBadgeStyle(subject, LIGHT),
                    new CardsScaleStyle(subject, DARK), new CardsValueStyle(subject, DARK));
            case BATTERY, SIGNAL -> List.of(new CardsSideStyle(subject, DARK), new CardsBadgeStyle(subject, LIGHT),
                    new CardsRangeStyle(subject, DARK), new CardsFillStyle(subject, DARK),
                    new LevelStyle(StyleCategory.CARDS, subject));
            case HEADING -> List.of(new CardsCompassStyle(subject, DARK), new CardsHeadingStyle(subject, LIGHT),
                    new CardsValueStyle(subject, DARK));
            case WIND_DIRECTION -> List.of(new CardsCompassStyle(subject, DARK), new CardsBadgeStyle(subject, LIGHT));
            case STATE -> List.of(new CardsStateStyle(subject, DARK), new CardsTagStyle(subject, LIGHT));
            case ATTITUDE -> List.of(new CardsHorizonStyle(DARK), new CardsAircraftStyle(LIGHT));
            case POSITION -> List.of(new CardsPositionStyle("cardPosition", "Position card", subject, DARK, false),
                    new CardsPositionStyle("cardPositionWide", "Wide position card", subject, LIGHT, true));
            case MAP -> List.of(
                    map("cardMap", "Map card", MapLook.wholeFlight(mapPanel(DARK)).withDetails(), DARK),
                    map("cardMapFollow", "Following map card", MapLook.following(mapPanel(LIGHT)), LIGHT));
        };
    }

    private static PanelLook mapPanel(CardsTheme theme) {
        return PanelLook.box(theme.panel(), CardsTheme.CORNERS, 0);
    }

    /** A square map that fills its card. */
    private static WidgetStyle map(String id, String name, MapLook look, CardsTheme theme) {
        return new MapStyle(StyleCategory.CARDS, id, name, look.withSize(320, 320).withFont(CardsTheme.FONT)
                .withColors(theme.accent(), theme.text()).withTrack(theme.track()));
    }
}

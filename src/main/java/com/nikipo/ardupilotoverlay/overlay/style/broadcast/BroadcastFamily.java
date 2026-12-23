package com.nikipo.ardupilotoverlay.overlay.style.broadcast;

import com.nikipo.ardupilotoverlay.overlay.style.MapLook;
import com.nikipo.ardupilotoverlay.overlay.style.StyleFamily;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;

import java.util.List;

/** Flat sports graphics: square corners, solid blocks and condensed capitals. */
public final class BroadcastFamily implements StyleFamily {

    private static final MapLook WHOLE_FLIGHT = MapLook.wholeFlight(Broadcast.PANEL)
            .withSize(360, 300).withColors(Broadcast.LIGHT_BLUE, "#ffffffff").withFont("Saira");
    private static final MapLook FOLLOWING = MapLook.following(Broadcast.PANEL)
            .withSize(320, 320).withColors(Broadcast.LIGHT_BLUE, "#ffffffff").withFont("Saira");

    @Override
    public List<WidgetStyle> styles(Subject subject) {
        return switch (subject.kind()) {
            case NUMBER -> List.of(new BroadcastStripStyle(subject), new BroadcastTileStyle(subject));
            case RANGE -> List.of(new BroadcastLowerThirdStyle(subject), new BroadcastTowerStyle(subject),
                    new BroadcastScaleStyle(subject), new BroadcastTileStyle(subject),
                    new BroadcastStripStyle(subject));
            case CLIMB -> List.of(new BroadcastClimbStyle(subject), new BroadcastScaleStyle(subject),
                    new BroadcastTileStyle(subject), new BroadcastStripStyle(subject));
            case BATTERY, SIGNAL -> List.of(new BroadcastBlocksStyle(subject), new BroadcastTileStyle(subject),
                    new BroadcastLowerThirdStyle(subject), new BroadcastStripStyle(subject));
            case HEADING -> List.of(new BroadcastTickerStyle(subject), new BroadcastDirectionStyle(subject),
                    new BroadcastTileStyle(subject), new BroadcastStripStyle(subject));
            case WIND_DIRECTION -> List.of(new BroadcastDirectionStyle(subject), new BroadcastStripStyle(subject));
            case STATE -> List.of(new BadgeStyle(subject, true), new BadgeStyle(subject, false));
            case ATTITUDE -> List.of(new BroadcastHorizonStyle(), new BroadcastBankStyle());
            case POSITION -> List.of(new BroadcastCoordinatesStyle(subject), new BroadcastStripStyle(subject));
            case MAP -> List.of(new BroadcastMapStyle("broadcastRoute", "Route panel", subject, WHOLE_FLIGHT),
                    new BroadcastMapStyle("broadcastFollow", "Follow panel", subject, FOLLOWING));
        };
    }
}

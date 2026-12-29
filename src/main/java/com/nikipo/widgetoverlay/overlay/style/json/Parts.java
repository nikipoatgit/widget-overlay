package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.widget.StyleInput;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** All parts by the name that they have in widget files. Add one line for a new one. */
final class Parts {

    private static final Map<String, Function<Fields, Part>> ALL = Map.ofEntries(
            part("group", GroupPart::new),
            part("row", BoxPart::row),
            part("column", BoxPart::column),
            part("layers", BoxPart::layers),
            part("space", ShapePart::space),
            part("text", TextPart::new),
            part("scaleNumbers", ScaleNumbersPart::new), // The numbers of a level scale, for example below a bar
            part("characterCells", CharacterCellsPart::new), // each character in its own cell, like a counter
            // The value on rolling drums, like in a mechanical counter.
            part("rollingDigits", RollingDigitsPart::new),
            part("dialNumbers", DialNumbersPart::new),
            part("wrappedLabel", WrappedLabelPart::new),
            part("icon", ShapePart::icon),
            part("rectangle", ShapePart::rectangle),
            // Brackets or corners around a value without a background.
            part("openFrame", OpenFramePart::new),
            part("blade", ShapePart::blade),
            part("ellipse", ShapePart::ellipse),
            part("rings", ShapePart::rings), // Evenly spaced circles, such as a target
            part("line", ShapePart::line),
            part("arc", ShapePart::arc),
            part("polygon", ShapePart::polygon),
            part("waves", WavesPart::new), // Arcs like radio waves that light up to the value
            part("polyline", ShapePart::polyline), // An open line with corners
            part("path", PathPart::new), // A symbol of any form, such as an aircraft
            part("pointer", ShapePart::pointer),
            part("bar", BarPart::new),
            part("segments", SegmentsPart::new),
            part("panelFill", PanelFillPart::new), // The background of the widget, filled up to the value
            part("arcSegments", ArcSegmentsPart::new), // Curved cells along an arc that light up to the value
            part("atValue", AtValuePart::new),
            part("onArc", OnArcPart::new), // Puts another part at the value on an arc
            part("straightMarks", StraightMarksPart::new),
            part("dottedLine", DottedLinePart::new), // Dots between a label and its value
            part("dottedScale", DottedScalePart::new), // A thin line with dots, filled up to the value
            // Bands of the level colours along a straight bar.
            part("levelBands", LevelBandsPart::new),
            // Fixed marks and numbers along a straight bar.
            part("ruler", RulerPart::new),
            // Points at an upright scale from a far point beside it.
            part("swingNeedle", SwingNeedlePart::new),
            part("ringSegments", RingSegmentsPart::new),
            part("chevrons", ChevronsPart::new),
            // A plate that points at the value on a bar below it
            part("callout", CalloutPart::new),
            part("needle", NeedlePart::new),
            part("dialScale", DialScalePart::new),
            part("dialRanges", DialRanges::part), // coloured arcs on the rim: normal, caution, limit
            part("tickRing", TickRingPart::new), // even ticks around a point that may grow and light up
            part("slidingScale", SlidingScalePart::new),
            // Rows of numbers that scroll past a box in the middle
            part("numberRows", NumberRowsPart::new),
            part("compass", CompassParts::rose),
            // The room of a section at the top of a large ring.
            part("arcBand", ArcBand::part),
            part("compassStrip", CompassParts::strip),
            part("turned", TurnedPart::new),
            part("slanted", SlantedPart::new),
            part("angleMarks", MarksPart::onCircle), // Fixed ticks or dots around a point
            part("degreeMarks", MarksPart::straight), // A straight scale for bank or pitch
            part("moved", MovedPart::new), // Moves another part with roll and pitch
            part("horizon", HorizonPart::new),
            part("horizonLine", HorizonLinePart::new), // An open horizon without sky and ground
            part("pitchLines", AttitudeParts::pitchLines),
            part("pitchLadder", PitchLadderPart::new), // Pitch lines like those of a pilot's head-up display
            part("rollScale", AttitudeParts::rollScale),
            part("aircraft", AttitudeParts::aircraft),
            part("map", MapPart::new),
            // Distances around the aircraft on a map that follows it.
            part("rangeRings", RangeRingsPart::new),
            part("stick", StickPart::new),
            part("channelBars", ChannelBarsPart::new),
            part("wantedAttitude", WantedAttitudePart::new),
            part("grid", GridPart::new), // Repeats another part in rows and columns
            part("tape", TapePart::new));

    private static final List<String> SIDES = List.of("Left", "Center", "Right");
    private static final List<String> LEVELS = List.of("Top", "Middle", "Bottom");

    private Parts() {
    }

    private static Map.Entry<String, Function<Fields, Part>> part(String name, Function<Fields, Part> reader) {
        return Map.entry(name, reader);
    }

    static Part read(Fields fields) {
        String name = fields.text("part");
        Function<Fields, Part> part = ALL.get(name);
        if (part == null) {
            throw fields.error("part", "there is no part \"" + name + "\"");
        }
        return part.apply(fields);
    }

    /** The field "align" as 0 for left, 0.5 for the middle and 1 for right. */
    static Function<StyleInput, Double> align(Fields fields) {
        return place(fields, "align", SIDES);
    }

    /** The field "vertical" as 0 for the top, 0.5 for the middle and 1 for the bottom. */
    static Function<StyleInput, Double> vertical(Fields fields) {
        return place(fields, "vertical", LEVELS);
    }

    private static Function<StyleInput, Double> place(Fields fields, String name, List<String> places) {
        if (!fields.has(name)) {
            return input -> 0.0;
        }
        if (fields.isObject(name)) {
            // Away from a setting, such as the text beside a scale whose side the user chooses.
            Function<StyleInput, String> other = fields.object(name, one -> one.choice("opposite", places));
            return input -> 1 - places.indexOf(other.apply(input)) / 2.0;
        }
        Function<StyleInput, String> chosen = fields.choice(name, places);
        return input -> places.indexOf(chosen.apply(input)) / 2.0;
    }
}

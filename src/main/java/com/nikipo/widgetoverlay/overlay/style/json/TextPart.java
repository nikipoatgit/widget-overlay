package com.nikipo.widgetoverlay.overlay.style.json;

import com.nikipo.widgetoverlay.overlay.style.Drawing;
import com.nikipo.widgetoverlay.overlay.style.Lettering;
import com.nikipo.widgetoverlay.overlay.style.Limits;
import com.nikipo.widgetoverlay.overlay.style.NumberReading;
import com.nikipo.widgetoverlay.overlay.style.Reading;
import com.nikipo.widgetoverlay.overlay.style.Subject;
import com.nikipo.widgetoverlay.overlay.widget.MapPosition;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle.Size;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/** One line of text, such as the label or the value with its unit. It is as high as its capital letters. */
final class TextPart implements Part {

    /** How small a number gets at most beside a unit that keeps its size. */
    private static final double LEAST_BESIDE_UNIT = 0.05;

    private enum Content {
        LABEL, VALUE, UNIT, MINIMUM, MAXIMUM,
        /** The way flown so far on a map, in the unit of the user. */
        DISTANCE_FLOWN,
        /** What the field "text" says. */
        FIXED,
        /** What the user typed into the setting that the field "setting" names. */
        SETTING,
        /** The field "number", which may be a setting, with the field "suffix" behind it, such as "°". */
        NUMBER,
        /** The {@link AngleText} in the field "angle", such as the roll or the latitude. */
        ANGLE
    }

    /** What the room is kept free for, so that the layout stays the same while the digits change. */
    private enum Reserve {
        NOTHING(false),
        /** Three digits and the decimals. */
        DIGITS(false),
        /** Both ends of the scale. */
        SCALE(true),
        /** Zeros for the usual digits of the subject. */
        USUAL(true),
        /** The largest value that is usual for the subject. */
        LARGEST(true),
        /** The longer one of latitude and longitude. */
        COORDINATES(false),
        /** A full circle of 360 degrees. */
        CIRCLE(false);

        /** Whether the room for the unit is kept even while there is no value, unless the file says so. */
        private final boolean unit;

        Reserve(boolean unit) {
            this.unit = unit;
        }
    }

    /** Where a degree sign goes. */
    private enum Degrees {
        /** Shown like every other unit. */
        AS_UNIT,
        /** It is a part of the number, even if no unit is shown. */
        JOINED,
        /** The same, but it does not count for the width, so that the digits themselves are centred. */
        HANGING
    }

    /**
     * The unit behind the value.
     *
     * @param size        compared to the value
     * @param gapShare    adds this part of the text size to the gap
     * @param least       the smallest size
     * @param steadyGap   whether the gap keeps its size when the text has to shrink
     * @param typedRoom   whether the reserved room is that of the unit in the settings, before it is converted
     * @param reserved    whether its room is kept free while there is no value
     * @param own         a size that does not depend on the value and stays when that shrinks; null if there is none
     * @param room        the most that a unit with its own size may take
     * @param share       the same, as part of the room that the box around the text offers
     * @param labelRoom   room of the label beside it; the unit gets as much smaller as the label must to fit there
     * @param when        whether there is a unit
     * @param color       null for the colour of the value, which a joined degree sign always has
     * @param fits        whether the room must be enough for the unit too
     * @param percent     how much larger a percent sign is, because fonts draw it small
     * @param keepsSize   whether it stays as large when the number has to shrink
     * @param signHangs   whether a unit of one character, such as a degree sign, is left out when the number is
     *                    aligned, though not when it is fitted
     * @param hangs       whether it is left out when the number is fitted and aligned
     * @param joinDegrees whether a degree sign is as large as the number and touches it
     * @param balanced    whether a joined degree sign gets the same room on the other side, so that a centred
     *                    number is in the middle
     * @param below       from the lower edge of the number to the middle of the unit, which is then centred there
     *                    without any room of its own; NaN for a unit behind the number
     */
    private record Unit(double size, boolean signHangs, double least, Typeface typeface,
                        ToDoubleFunction<StyleInput> gap,
                        double gapShare, boolean steadyGap, boolean typedRoom,
                        boolean joinDegrees, Predicate<StyleInput> raised, boolean reserved,
                        boolean fits, double percent, boolean keepsSize, boolean hangs, boolean balanced,
                        double below, ToDoubleFunction<StyleInput> own, ToDoubleFunction<StyleInput> room,
                        double share, ToDoubleFunction<StyleInput> labelRoom, Predicate<StyleInput> when,
                        Function<StyleInput, Color> color) {

        static Unit read(Fields fields, Typeface typeface, Reserve reserve) {
            boolean own = fields.has("ownSize");
            return new Unit(own ? 1 : fields.constant("size"), fields.has("signHangs") && fields.flag("signHangs"),
                    fields.has("least") ? fields.constant("least") : 0,
                    fields.has("font") ? Typeface.read(fields)
                            : fields.has("spacing") ? typeface.withSpacing(fields.constant("spacing")) : typeface,
                    fields.numberOr("gap", 0), fields.has("gapShare") ? fields.constant("gapShare") : 0,
                    fields.has("steadyGap") && fields.flag("steadyGap"),
                    fields.has("typedRoom") && fields.flag("typedRoom"),
                    fields.has("joinDegrees") && fields.flag("joinDegrees"),
                    fields.has("raised") ? fields.condition("raised") : input -> false,
                    fields.has("reserved") ? fields.flag("reserved") : reserve.unit,
                    !fields.has("below") && (!fields.has("fits") || fields.flag("fits")),
                    percentScale(fields), fields.has("keepsSize") && fields.flag("keepsSize"),
                    fields.has("hangs") && fields.flag("hangs"),
                    fields.has("balanced") && fields.flag("balanced"),
                    fields.has("below") ? fields.constant("below") : Double.NaN,
                    own ? fields.numberFrom(1, "ownSize") : null,
                    fields.numberOr("room", Double.POSITIVE_INFINITY),
                    fields.has("share") ? fields.opacity("share") : Double.POSITIVE_INFINITY,
                    fields.numberOr("labelRoom", Double.POSITIVE_INFINITY), fields.condition("when"),
                    fields.has("color") ? fields.color("color") : null);
        }

        /** The lettering of a unit with its own size. */
        Lettering ownLettering(StyleInput input, String text, String label, double offered) {
            return typeface.of(input, own.applyAsDouble(input)).fitting(label, labelRoom.applyAsDouble(input))
                    .fitting(text, Math.min(room.applyAsDouble(input), share * offered));
        }
    }

    /** A plate behind the text. */
    private record Box(Function<StyleInput, Color> color, double corners, ToDoubleFunction<StyleInput> paddingX,
                       ToDoubleFunction<StyleInput> paddingY) {

        static Box read(Fields fields) {
            return new Box(fields.color("color"), fields.constant("corners"), fields.number("paddingX"),
                    fields.number("paddingY"));
        }
    }

    private final Content content;
    private final Function<StyleInput, String> typed;
    private final Reading reading;
    private final Subject subject;
    private final String fixed;
    private final ToDoubleFunction<StyleInput> number;
    private final String suffix;
    private final Function<StyleInput, String> angle;
    private final String reservedText;
    private final boolean sizeOnly;
    private final Typeface typeface;
    private final ToDoubleFunction<StyleInput> size;
    private final Function<StyleInput, Color> color;
    private final ToDoubleFunction<StyleInput> room;
    private final boolean fit;
    private final double leastScale;
    private final double leastHeight;
    private final boolean keepHeight;
    private final boolean onlyDigits;
    private final ToDoubleFunction<StyleInput> sideSpace;
    private final double digitShift;
    private final boolean closer;
    private final double spare;
    private final Reserve reserve;
    private final List<Function<StyleInput, String>> coordinates;
    private final Limits limits;
    private final double percent;
    private final Unit unit;
    private final Box box;
    private final Degrees degrees;
    private final Function<StyleInput, Double> align;

    TextPart(Fields fields) {
        content = fields.word("show", Content.class);
        typed = content == Content.SETTING ? fields.typedText("setting") : null;
        fixed = content == Content.FIXED ? fields.text("text") : "";
        number = content == Content.NUMBER ? fields.number("number") : null;
        suffix = fields.has("suffix") ? fields.text("suffix") : "";
        angle = content == Content.ANGLE ? fields.word("angle", AngleText.class).of(fields) : null;
        // The longest text to expect, whose room is kept free.
        reservedText = fields.has("reservedText") ? fields.text("reservedText") : "";
        // "reserve" then only keeps the size steady, and the text takes no more room than it or "reservedText" needs.
        sizeOnly = fields.has("sizeOnly") && fields.flag("sizeOnly");
        typeface = Typeface.read(fields);
        size = fields.number("size");
        color = fields.color("color");
        room = fields.numberOr("room", Double.POSITIVE_INFINITY);
        // Shrinks to the room that the box around it offers.
        fit = fields.has("fit") && fields.flag("fit");
        // The smallest it may become, compared to "size". Then it sticks out on the right.
        leastScale = fields.has("leastScale") ? fields.opacity("leastScale") : 0;
        // Shrinks to the height of that room as well, but not below this.
        leastHeight = fields.has("leastHeight") ? fields.constant("leastHeight") : Double.NaN;
        // Takes the full height of the line, even if the text is empty or had to shrink.
        keepHeight = fields.has("keepHeight") && fields.flag("keepHeight");
        // Only the digits count for the width, so they stay in the middle while a sign or unit comes and goes.
        onlyDigits = fields.has("onlyDigits") && fields.flag("onlyDigits");
        // Empty space at both sides of the text, which is cut off.
        sideSpace = fields.numberOr("sideSpace", 0);
        // Moves a leading digit to the left by this part of its size, unless it is aligned to the right.
        digitShift = fields.has("digitShift") ? fields.constant("digitShift") : 0;
        // Less space between the two numbers of a position.
        closer = fields.has("closer") && fields.flag("closer");
        // How much smaller than the room a text gets that must shrink, as part of it.
        spare = fields.has("spare") ? fields.opacity("spare") : 0;
        reserve = fields.has("reserve") ? fields.word("reserve", Reserve.class) : Reserve.NOTHING;
        reading = reserve == Reserve.NOTHING || reserve == Reserve.COORDINATES ? fields.reading()
                : fields.numberReading();
        limits = reserve == Reserve.SCALE || content == Content.MINIMUM || content == Content.MAXIMUM
                ? fields.limits() : null;
        coordinates = reserve != Reserve.COORDINATES ? List.of()
                : List.of(AngleText.LATITUDE.of(fields), AngleText.LONGITUDE.of(fields));
        subject = fields.subject();
        percent = percentScale(fields);
        unit = fields.has("unit") ? fields.object("unit", one -> Unit.read(one, typeface, reserve)) : null;
        box = fields.has("box") ? fields.object("box", Box::read) : null;
        degrees = fields.has("degrees") ? fields.word("degrees", Degrees.class) : Degrees.AS_UNIT;
        align = Parts.align(fields);
    }

    /** Compared to other units. It is only a percent sign that the font draws small. */
    private static double percentScale(Fields fields) {
        return fields.has("percent") ? fields.constant("percent") : 1;
    }

    private String text(StyleInput input) {
        return switch (content) {
            case LABEL -> input.get(reading.label());
            // Three wide spaces make pairs of numbers drift apart.
            case VALUE -> (closer ? reading.text(input).replace("   ", "  ") : reading.text(input))
                    + (degrees != Degrees.AS_UNIT && Fields.isDegrees(reading.unit(input)) ? reading.unit(input) : "");
            case UNIT -> reading.unit(input);
            case MINIMUM -> limits.numberAt(input, 0);
            case MAXIMUM -> limits.numberAt(input, 1);
            case DISTANCE_FLOWN -> distanceFlown(input);
            case FIXED -> fixed;
            case SETTING -> typed.apply(input);
            case NUMBER -> NumberReading.format(number.applyAsDouble(input), 0) + suffix;
            case ANGLE -> angle.apply(input);
        };
    }

    private static String distanceFlown(StyleInput input) {
        return input.value() instanceof MapPosition position
                ? NumberReading.format(input.units().convert(RouteProgress.flown(position), "m"), 0) + " "
                        + input.units().unitFor("m").strip()
                : "";
    }

    /** Null when there is nothing to show. */
    private Line measure(StyleInput input, Size offered) {
        String text = text(input);
        return text.isEmpty() ? null : new Line(input, text, offered);
    }

    @Override
    public Size size(StyleInput input) {
        return size(input, UNLIMITED);
    }

    @Override
    public Size size(StyleInput input, Size offered) {
        Line line = measure(input, offered);
        return line == null
                ? new Size(0, keepHeight ? typeface.of(input, size.applyAsDouble(input)).capitalHeight() : 0)
                : new Size(line.width + 2 * line.paddingX, line.height + 2 * line.paddingY);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input) {
        paint(g, input, UNLIMITED);
    }

    @Override
    public void paint(Graphics2D g, StyleInput input, Size offered) {
        Line line = measure(input, offered);
        if (line != null) {
            line.paint(g);
        }
    }

    /** The text at one moment, measured. */
    private final class Line {
        final double width;
        final double height;
        final double paddingX;
        final double paddingY;
        private final StyleInput input;
        private final String text;
        private final String unitText;
        private final Lettering valueFont;
        private final Lettering unitFont;
        private final double unitX;
        private final double textWidth;
        /** Width of a degree sign that does not count. */
        private final double overhang;
        /** Of the part of the text that is aligned. */
        private final double alignedWidth;
        private final double side;
        private final double digitX;
        private final Color unitInk;

        Line(StyleInput input, String text, Size offered) {
            this.input = input;
            // What follows the space in an angle, such as the side of a roll, is drawn like a unit.
            int end = unit != null && content == Content.ANGLE ? text.indexOf(' ') : -1;
            this.text = end < 0 ? text : text.substring(0, end);
            unitText = unit == null || !unit.when.test(input) || isJoined(reading.unit(input))
                    || content == Content.ANGLE && end < 0 ? ""
                            : end < 0 ? reading.unit(input) : text.substring(end);
            paddingX = box == null ? 0 : box.paddingX.applyAsDouble(input);
            paddingY = box == null ? 0 : box.paddingY.applyAsDouble(input);
            String unitSpace = unit != null && unit.reserved && unit.when.test(input) && content != Content.ANGLE
                    && reading instanceof NumberReading number
                            ? (unit.typedRoom ? input.get(number.unit())
                                    : input.units().unitFor(input.get(number.unit()))).strip()
                            : unitText;
            if (isJoined(unitSpace)) {
                unitSpace = "";
            }
            boolean joined = unit != null && unit.joinDegrees && Fields.isDegrees(unitSpace);
            double unitSize = unit == null || joined ? 1 : unit.size * (unitText.equals("%") ? unit.percent : 1);
            double wanted = size.applyAsDouble(input) * (content == Content.UNIT && text.equals("%") ? percent : 1);
            double gap = unit == null || joined ? 0 : unit.gap.applyAsDouble(input) + unit.gapShare * wanted;

            Lettering full = typeface.of(input, wanted);
            boolean fixedUnit = unit != null && unit.keepsSize;
            Lettering own = fixedUnit ? unitLettering(wanted, unitSize, joined)
                    : unit == null || unit.own == null || joined ? null
                            : unit.ownLettering(input, unitSpace, input.get(reading.label()), offered.width());
            double unitWidth = unitSpace.isEmpty() ? 0
                    : gap + (own != null ? own : unitLettering(wanted, unitSize, joined)).width(unitSpace);
            double unitRoom = unit == null || unit.fits && !unit.hangs ? unitWidth : 0;
            double needed = widest(full) + (own == null ? unitRoom : 0);
            double most = Math.min(room.applyAsDouble(input), fit ? offered.width() : Double.POSITIVE_INFINITY)
                    - (own == null ? 0 : unitRoom);
            double shrink = Math.min(1, Math.max(Math.max(fixedUnit ? LEAST_BESIDE_UNIT : 0.01, leastScale),
                    (most - 2 * paddingX) / (needed + overhang(full))));
            shrink *= shrink < 1 ? 1 - spare : 1;
            if (!Double.isNaN(leastHeight)) {
                shrink = Math.min(shrink, Math.max(leastHeight, offered.height()) / full.capitalHeight());
            }
            valueFont = shrink < 1 ? typeface.of(input, wanted * shrink) : full;
            unitFont = own != null ? own
                    : unit != null && unit.steadyGap ? unitLettering(wanted, unitSize, joined).resized(shrink)
                            : unitLettering(wanted * shrink, unitSize, joined);
            unitInk = (unit == null || unit.color == null || joined && !below() ? color : unit.color).apply(input);
            digitX = align.apply(input) < 1 && Character.isDigit(this.text.charAt(0)) ? wanted * shrink * digitShift
                    : 0;
            height = keepHeight ? full.capitalHeight() : valueFont.capitalHeight();
            side = sideSpace.applyAsDouble(input);
            overhang = overhang(valueFont);
            double shownGap = own != null || unit != null && unit.steadyGap ? gap
                    // Fonts have rounded sizes, and the gap goes with them.
                    : (gap - unitGapOf(wanted)) * shrink + unitGapOf((float) (wanted * shrink));
            unitX = valueFont.width(this.text) + shownGap;
            boolean hanging = unit != null && unit.signHangs && unitText.length() == 1;
            textWidth = unitText.isEmpty() || unit.hangs || hanging ? valueFont.width(this.text) - 2 * side - overhang
                    : unitX + unitFont.width(unitText) - side;
            boolean balanced = joined && unit.balanced;
            alignedWidth = balanced || below() ? valueFont.width(this.text) : textWidth;
            double besides = own != null ? unitWidth : needed > widest(full) ? shownGap - gap * shrink : 0;
            // A text that may shrink takes exactly the room it shrank to, and not what the letters are rounded to.
            double whole = sizeOnly ? textWidth
                    + Math.max(0, valueFont.width(reservedText) - valueFont.width(this.text))
                    : reserve == Reserve.NOTHING && reservedText.isEmpty() && leastScale == 0 ? textWidth
                            : needed * shrink + besides - (unitSpace.isEmpty() ? 2 : 1) * side;
            if (unit != null && unit.steadyGap) {
                whole = widest(full) * shrink + (unitSpace.isEmpty() ? 0 : gap + unitFont.width(unitSpace));
            }
            whole += balanced && unit.fits ? unitFont.width(unitSpace) : 0;
            width = onlyDigits ? full.width(digits()) * shrink
                    : leastScale > 0 ? Math.min(whole, Math.max(0, most - 2 * paddingX)) : whole;
        }

        private boolean below() {
            return unit != null && !Double.isNaN(unit.below);
        }

        /** The part of the gap that depends on the size of the text. */
        private double unitGapOf(double textSize) {
            return unit == null || unitText.isEmpty() || Fields.isDegrees(unitText) && unit.joinDegrees ? 0
                    : unit.gapShare * textSize;
        }

        private String digits() {
            return text.replaceAll("[-°]", "");
        }

        private Lettering unitLettering(double valueSize, double unitSize, boolean joined) {
            return unit == null || joined ? typeface.of(input, valueSize)
                    : unit.typeface.of(input, Math.max(unit.least, valueSize * unitSize));
        }

        /** Whether the unit is already part of the text. */
        private boolean isJoined(String ownUnit) {
            return degrees != Degrees.AS_UNIT && Fields.isDegrees(ownUnit);
        }

        private double overhang(Lettering lettering) {
            return degrees == Degrees.HANGING && text.endsWith("°") ? lettering.width("°") : 0;
        }

        private double widest(Lettering full) {
            double widest = Math.max(full.width(text) - overhang(full), sizeOnly ? 0 : full.width(reservedText));
            for (String other : reserved()) {
                widest = Math.max(widest, full.width(other));
            }
            return widest;
        }

        private List<String> reserved() {
            if (reserve == Reserve.NOTHING) {
                return List.of();
            }
            if (reserve == Reserve.COORDINATES) {
                return coordinates.stream().map(one -> one.apply(input)).toList();
            }
            int decimals = input.get(((NumberReading) reading).decimals()).intValue();
            return switch (reserve) {
                case NOTHING, COORDINATES -> List.of();
                case DIGITS -> List.of(NumberReading.format(888, decimals));
                case CIRCLE -> List.of(NumberReading.format(360, decimals));
                case SCALE -> List.of(NumberReading.format(limits.valueAt(input, 0), decimals),
                        NumberReading.format(limits.valueAt(input, 1), decimals));
                case USUAL -> List.of(NumberReading.format(0, decimals).replaceFirst("0", "0".repeat(usualDigits())));
                case LARGEST -> List.of(NumberReading.format(largest(), decimals));
            };
        }

        /** Digits before the decimal point, and one more for a minus sign. */
        private int usualDigits() {
            if (!subject.kind().hasScale()) {
                return 3;
            }
            int largest = (int) Math.max(Math.abs(subject.min()), Math.abs(subject.max()));
            return String.valueOf(largest).length() + (subject.min() < 0 ? 1 : 0);
        }

        private double largest() {
            double largest = subject.kind().hasScale() ? Math.max(Math.abs(subject.min()), Math.abs(subject.max()))
                    : subject.kind() == Subject.Kind.NUMBER ? 9999 : 360;
            double shown = input.units().convert(largest, input.get(((NumberReading) reading).unit()));
            return subject.min() < 0 ? -shown : shown;
        }

        void paint(Graphics2D g) {
            if (box != null) {
                g.setColor(box.color.apply(input));
                g.fill(new RoundRectangle2D.Double(0, 0, width + 2 * paddingX, height + 2 * paddingY,
                        2 * box.corners, 2 * box.corners));
            }
            double free = leastScale > 0 ? 0 : width - alignedWidth;
            double x = paddingX - digitX
                    + (!onlyDigits ? free * align.apply(input) - (align.apply(input) == 1 ? overhang : 0)
                            : text.startsWith("-") ? -valueFont.width("-") : 0);
            double baseline = paddingY + height;
            Color ink = color.apply(input);
            PanelEdge.paintInContent(g, (own, left, top) -> paintLine(own, left + x, top + baseline, ink));
        }

        private void paintLine(Graphics2D g, double x, double baseline, Color ink) {
            if (below()) {
                valueFont.draw(g, text, x - side, baseline, ink);
                unitFont.drawCentered(g, unitText, x + alignedWidth / 2, baseline + unit.below, unitInk);
                return;
            }
            // The value and its unit stay in this order when the widget is flipped.
            Graphics2D part = Drawing.unflipped(g, x, textWidth + overhang);
            if (unitContinuesText()) {
                // At once, because edges that share a pixel would otherwise add up.
                valueFont.draw(part, text + unitText, x - side, baseline, ink);
                part.dispose();
                return;
            }
            valueFont.draw(part, text, x - side, baseline, ink);
            unitFont.draw(part, unitText, x - side + unitX,
                    unit != null && unit.raised.test(input) && !Fields.isDegrees(unitText)
                            ? baseline - height + unitFont.capitalHeight() : baseline,
                    unitInk);
            part.dispose();
        }

        /** Whether the unit looks like more letters of the value. A joined degree sign is only one beside units of another size. */
        private boolean unitContinuesText() {
            if (unit == null || below() || unitX != valueFont.width(text)) {
                return false;
            }
            return unit.own != null ? unit.joinDegrees && Fields.isDegrees(unitText)
                    : !unit.joinDegrees && unit.size == 1 && unit.color == null && unit.typeface.equals(typeface)
                            && !unit.raised.test(input);
        }
    }
}

package com.nikipo.ardupilotoverlay.overlay.style.minimal;

import com.nikipo.ardupilotoverlay.overlay.style.BaseStyle;
import com.nikipo.ardupilotoverlay.overlay.style.NumberReading;
import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.ChoiceProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty.NumberProperty;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/** A thin drawing that shows the value, beside the number. Subclasses draw the symbol. */
abstract class MinimalSymbolStyle extends BaseStyle {

    private static final double GAP = 20;

    final NumberReading reading;
    private final MinimalText text;
    private final NumberProperty symbolSize;
    private final ChoiceProperty symbolSide;
    private final ChoiceProperty align;

    MinimalSymbolStyle(StyleCategory category, String id, String name, Subject subject, double symbolSize) {
        super(category, id, name, PanelLook.none());
        this.reading = subject.number();
        this.text = new MinimalText(id, subject, 60, false);
        this.symbolSize = new NumberProperty(key(id, "symbolSize"), "Symbol size", symbolSize, 20, 400, 2,
                Section.LAYOUT);
        this.symbolSide = new ChoiceProperty(key(id, "symbolSide"), "Symbol position", "Left",
                List.of("Left", "Right"), Section.LAYOUT);
        this.align = MinimalDrawing.align(id, subject);
    }

    abstract List<StyleProperty<?>> symbolProperties();

    /** Width of the symbol divided by its height. */
    abstract double proportion();

    /** Draws the symbol from 0,0 to its size. */
    abstract void paintSymbol(Graphics2D g, StyleInput input, double width, double height);

    @Override
    protected final List<StyleProperty<?>> contentProperties() {
        List<StyleProperty<?>> all = new ArrayList<>(text.properties());
        all.addAll(List.of(symbolSize, symbolSide, align));
        all.addAll(symbolProperties());
        return all;
    }

    @Override
    protected boolean contentApplies(StyleProperty<?> property, StyleInput input) {
        if (property == align) {
            // Both rows are equally long without a label.
            return text.measure(input).captionHeight > 0;
        }
        return text.applies(property, input);
    }

    @Override
    protected final Size contentSize(StyleInput input) {
        MinimalText.Block block = text.measure(input);
        double height = input.get(symbolSize);
        return new Size(height * proportion() + GAP + block.width, Math.max(height, block.height));
    }

    @Override
    protected final void paintContent(Graphics2D g, StyleInput input) {
        MinimalText.Block block = text.measure(input);
        Size size = contentSize(input);
        double height = input.get(symbolSize);
        double width = height * proportion();
        boolean left = input.get(symbolSide).equals("Left");
        block.draw(g, left ? width + GAP : 0, (size.height() - block.height) / 2, block.width,
                input.get(align).equals("Right") ? 1 : 0);

        Graphics2D symbol = (Graphics2D) g.create();
        symbol.translate(left ? 0 : size.width() - width, (size.height() - height) / 2);
        paintSymbol(symbol, input, width, height);
        symbol.dispose();
    }
}

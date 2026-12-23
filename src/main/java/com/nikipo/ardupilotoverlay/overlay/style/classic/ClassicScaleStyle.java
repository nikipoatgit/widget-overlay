package com.nikipo.ardupilotoverlay.overlay.style.classic;

import com.nikipo.ardupilotoverlay.overlay.style.PanelLook;
import com.nikipo.ardupilotoverlay.overlay.style.Subject;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;

import java.util.List;

/** An instrument with a printed scale of numbers. */
abstract class ClassicScaleStyle extends ClassicGaugeStyle {

    final ClassicScale scale;

    /** @param ranges null for no coloured ranges */
    ClassicScaleStyle(StyleCategory category, String id, String name, Subject subject, ClassicInk ink,
                      ClassicRanges ranges, double valueSize, PanelLook look) {
        super(category, id, name, subject, ink, valueSize, look);
        this.scale = new ClassicScale(subject, limits, ranges, ink.scale());
    }

    /** Dark ranges that suit the meaning of the value. */
    static ClassicRanges rangesFor(Subject subject) {
        return subject.kind() == Subject.Kind.RANGE ? ClassicRanges.highOnDark() : ClassicRanges.low();
    }

    @Override
    List<StyleProperty<?>> dialProperties() {
        return scale.properties();
    }

    @Override
    boolean dialApplies(StyleProperty<?> property, StyleInput input) {
        return scale.applies(property, input);
    }
}

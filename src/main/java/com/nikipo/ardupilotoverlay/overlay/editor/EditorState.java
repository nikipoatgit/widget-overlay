package com.nikipo.ardupilotoverlay.overlay.editor;

import com.nikipo.ardupilotoverlay.overlay.model.WidgetInstance;
import com.nikipo.ardupilotoverlay.settings.Settings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;

/** Editor choices that are not part of the saved overlay. The alignment aids are remembered in the settings. */
public final class EditorState {
    private final ObjectProperty<WidgetInstance> selected = new SimpleObjectProperty<>();
    private final BooleanProperty canFlip = new SimpleBooleanProperty();
    private final BooleanProperty showGrid;
    private final BooleanProperty snapToGrid;
    private final BooleanProperty snapToEdges;
    private final BooleanProperty snapToWidgets;
    private final BooleanProperty snapToRightAngles;

    public EditorState(Settings settings) {
        showGrid = linked(settings.showGridProperty());
        snapToGrid = linked(settings.snapToGridProperty());
        snapToEdges = linked(settings.snapToEdgesProperty());
        snapToWidgets = linked(settings.snapToWidgetsProperty());
        snapToRightAngles = linked(settings.snapToRightAnglesProperty());
    }

    /** The settings outlive the editor. This link is weak, so listeners of a closed editor are not kept. */
    private static BooleanProperty linked(BooleanProperty setting) {
        BooleanProperty property = new SimpleBooleanProperty();
        property.bindBidirectional(setting);
        return property;
    }

    public ObjectProperty<WidgetInstance> selectedProperty() { return selected; }
    public WidgetInstance getSelected() { return selected.get(); }
    /** Whether the style of the selected widget can be flipped. Kept up to date by the properties panel. */
    public BooleanProperty canFlipProperty() {
        return canFlip;
    }
    public BooleanProperty showGridProperty() { return showGrid; }
    public BooleanProperty snapToGridProperty() { return snapToGrid; }
    public BooleanProperty snapToEdgesProperty() { return snapToEdges; }
    public BooleanProperty snapToWidgetsProperty() { return snapToWidgets; }
    public BooleanProperty snapToRightAnglesProperty() { return snapToRightAngles; }
}

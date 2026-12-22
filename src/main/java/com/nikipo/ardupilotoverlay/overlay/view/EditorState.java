package com.nikipo.ardupilotoverlay.overlay.view;

import com.nikipo.ardupilotoverlay.overlay.model.WidgetInstance;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;

/** Editor choices that are not part of the saved overlay. */
public final class EditorState {
    private final ObjectProperty<WidgetInstance> selected = new SimpleObjectProperty<>();
    private final BooleanProperty showGrid = new SimpleBooleanProperty();
    private final BooleanProperty snapToGrid = new SimpleBooleanProperty();

    public ObjectProperty<WidgetInstance> selectedProperty() { return selected; }
    public WidgetInstance getSelected() { return selected.get(); }
    public BooleanProperty showGridProperty() { return showGrid; }
    public BooleanProperty snapToGridProperty() { return snapToGrid; }
}

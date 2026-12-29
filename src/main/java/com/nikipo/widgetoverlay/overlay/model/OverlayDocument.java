package com.nikipo.widgetoverlay.overlay.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;

/** The overlay as saved in the project. */
public final class OverlayDocument {
    /** Index zero is the front layer. */
    private final ObservableList<WidgetInstance> widgets = FXCollections.observableArrayList();
    private final ObjectProperty<LogSync> sync = new SimpleObjectProperty<>(LogSync.NONE);
    private final ObjectProperty<UnitSystem> unitSystem = new SimpleObjectProperty<>(UnitSystem.METRIC);

    public ObservableList<WidgetInstance> getWidgets() { return widgets; }
    public void setWidgets(List<WidgetInstance> widgets) { this.widgets.setAll(widgets); }

    public void addTop(WidgetInstance widget) { widgets.addFirst(widget); }

    public ObjectProperty<LogSync> syncProperty() { return sync; }
    public LogSync getSync() { return sync.get(); }
    public void setSync(LogSync value) { sync.set(value); }

    /** Projects of version 1.0 could only move the log. */
    @JsonProperty("syncOffsetMs")
    private void setOldSyncOffset(long offsetMs) {
        setSync(LogSync.NONE.matching(offsetMs / 1000.0, 0));
    }

    public ObjectProperty<UnitSystem> unitSystemProperty() { return unitSystem; }
    public UnitSystem getUnitSystem() { return unitSystem.get(); }
    public void setUnitSystem(UnitSystem value) { unitSystem.set(value); }
}

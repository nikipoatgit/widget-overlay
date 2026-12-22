package com.nikipo.ardupilotoverlay.overlay.model;

import javafx.beans.property.LongProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;

/** The overlay as saved in the project. */
public final class OverlayDocument {
    /** Index zero is the front layer. */
    private final ObservableList<WidgetInstance> widgets = FXCollections.observableArrayList();
    /** How far the telemetry is ahead when the video starts, counted from the start of the log. */
    private final LongProperty syncOffsetMs = new SimpleLongProperty();
    private final ObjectProperty<UnitSystem> unitSystem = new SimpleObjectProperty<>(UnitSystem.METRIC);

    public ObservableList<WidgetInstance> getWidgets() { return widgets; }
    public void setWidgets(List<WidgetInstance> widgets) { this.widgets.setAll(widgets); }

    public void addTop(WidgetInstance widget) { widgets.addFirst(widget); }

    public LongProperty syncOffsetMsProperty() { return syncOffsetMs; }
    public long getSyncOffsetMs() { return syncOffsetMs.get(); }
    public void setSyncOffsetMs(long value) { syncOffsetMs.set(value); }

    public ObjectProperty<UnitSystem> unitSystemProperty() { return unitSystem; }
    public UnitSystem getUnitSystem() { return unitSystem.get(); }
    public void setUnitSystem(UnitSystem value) { unitSystem.set(value); }
}

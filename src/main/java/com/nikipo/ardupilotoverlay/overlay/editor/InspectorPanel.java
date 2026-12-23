package com.nikipo.ardupilotoverlay.overlay.editor;

import com.nikipo.ardupilotoverlay.overlay.WidgetRegistry;
import com.nikipo.ardupilotoverlay.overlay.editor.command.ChangePropertyCommand;
import com.nikipo.ardupilotoverlay.overlay.editor.command.CommandStack;
import com.nikipo.ardupilotoverlay.overlay.model.OverlayDocument;
import com.nikipo.ardupilotoverlay.overlay.model.WidgetInstance;
import com.nikipo.ardupilotoverlay.overlay.widget.Section;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleProperty;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetType;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Edits the selected widget: its style, and the settings of that style, sorted by the part they change. */
final class InspectorPanel extends VBox {
    private final EditorState state;
    private final OverlayDocument document;
    private final WidgetRegistry registry;
    private final CommandStack commands;
    private final Function<WidgetInstance, StyleInput> inputs;
    private final Runnable deleteSelected;
    private final Set<Section> open =
            Arrays.stream(Section.values()).filter(Section::basic)
                    .collect(Collectors.toCollection(() -> EnumSet.noneOf(Section.class)));

    /** @param inputs what a widget shows now, for the previews of styles */
    InspectorPanel(EditorState state, OverlayDocument document, WidgetRegistry registry, CommandStack commands,
                   Function<WidgetInstance, StyleInput> inputs, Runnable deleteSelected) {
        super(8);
        this.state = state;
        this.document = document;
        this.registry = registry;
        this.commands = commands;
        this.inputs = inputs;
        this.deleteSelected = deleteSelected;
        state.selectedProperty().addListener((observable, oldValue, value) -> refresh());
        refresh();
    }

    void refresh() {
        WidgetInstance widget = state.getSelected();
        if (widget == null) {
            state.canFlipProperty().set(false);
            getChildren().setAll(new Label("Select a widget"));
            return;
        }
        WidgetType type = registry.get(widget.getCapability());
        WidgetStyle style = type.style(widget.getStyle());
        state.canFlipProperty().set(style.properties().contains(WidgetStyle.FLIPPED));

        Label name = new Label(type.name());
        name.getStyleClass().add("widget-card-name");
        StyleGallery gallery = new StyleGallery(type, style, () -> inputs.apply(widget), chosen -> {
            commands.execute(new ChangePropertyCommand<>(widget::setStyle, widget.getStyle(), chosen.id()));
            refresh();
        });
        gallery.setMaxWidth(Double.MAX_VALUE);
        Button applyToAll = new Button("Use \u201c" + style.category() + "\u201d for all widgets");
        applyToAll.setMaxWidth(Double.MAX_VALUE);
        applyToAll.setTooltip(new Tooltip("Gives every widget the first style of this category"));
        applyToAll.setOnAction(event -> useForAll(style.category()));
        getChildren().setAll(name, gallery, applyToAll);

        List<StyleProperty<?>> shown = shownProperties(widget, style);
        for (Section section : Section.values()) {
            List<StyleProperty<?>> properties =
                    shown.stream().filter(property -> property.section() == section).toList();
            if (!properties.isEmpty()) {
                getChildren().add(createSection(section, properties, widget, () -> {
                    // Settings that depend on the changed one appear or disappear.
                    if (!shownProperties(widget, style).equals(shown)) {
                        Platform.runLater(this::refresh);
                    }
                }));
            }
        }

        Button reset = new Button("Reset style");
        reset.setOnAction(event -> {
            commands.execute(new ChangePropertyCommand<>(
                    widget::setProperties, Map.copyOf(widget.getProperties()), Map.of()));
            refresh();
        });
        Button delete = new Button("Delete widget");
        delete.setOnAction(event -> deleteSelected.run());
        getChildren().add(new HBox(8, reset, delete));
    }

    private List<StyleProperty<?>> shownProperties(WidgetInstance widget, WidgetStyle style) {
        StyleInput input = inputs.apply(widget);
        return style.properties().stream().filter(property -> style.applies(property, input)).toList();
    }

    private TitledPane createSection(Section section, List<StyleProperty<?>> properties, WidgetInstance widget,
                                     Runnable onChange) {
        VBox rows = new VBox(8);
        TitledPane pane = new TitledPane(section.toString(), rows);
        Runnable showTitle = () -> pane.setText(section + (rows.getChildren().stream()
                .anyMatch(row -> ((PropertyRow) row).isChanged()) ? "  (changed)" : ""));
        for (StyleProperty<?> property : properties) {
            rows.getChildren().add(new PropertyRow(widget, property, document.getUnitSystem(), commands,
                    number -> property == WidgetStyle.ROTATION && state.snapToRightAnglesProperty().get()
                            ? Snapper.snapAngle(number) : number,
                    () -> {
                        showTitle.run();
                        onChange.run();
                    }));
        }
        showTitle.run();
        pane.getStyleClass().add("inspector-section");
        pane.setAnimated(false);
        pane.setExpanded(open.contains(section));
        pane.expandedProperty().addListener((observable, wasOpen, isOpen) -> {
            if (isOpen) {
                open.add(section);
            } else {
                open.remove(section);
            }
        });
        return pane;
    }

    private void useForAll(StyleCategory category) {
        Map<WidgetInstance, String> before = new HashMap<>();
        Map<WidgetInstance, String> after = new HashMap<>();
        for (WidgetInstance widget : document.getWidgets()) {
            WidgetType type = registry.get(widget.getCapability());
            before.put(widget, widget.getStyle());
            // Widgets that already belong to the category keep their style.
            after.put(widget, type.style(widget.getStyle()).category() == category
                    ? widget.getStyle() : type.firstStyle(category).id());
        }
        commands.execute(new ChangePropertyCommand<>(
                styles -> styles.forEach(WidgetInstance::setStyle), before, after));
        refresh();
    }
}

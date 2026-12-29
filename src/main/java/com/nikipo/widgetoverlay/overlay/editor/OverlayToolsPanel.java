package com.nikipo.widgetoverlay.overlay.editor;

import com.nikipo.widgetoverlay.media.Player;
import com.nikipo.widgetoverlay.overlay.WidgetRegistry;
import com.nikipo.widgetoverlay.overlay.editor.command.CommandStack;
import com.nikipo.widgetoverlay.overlay.model.OverlayDocument;
import com.nikipo.widgetoverlay.overlay.model.WidgetInstance;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;
import com.nikipo.widgetoverlay.overlay.widget.WidgetType;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import javafx.event.ActionEvent;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class OverlayToolsPanel extends BorderPane {
    private final WidgetsPanel widgets;

    public OverlayToolsPanel(Telemetry telemetry, OverlayDocument document, EditorState state,
                             WidgetRegistry registry, CommandStack commands, Player player,
                             BiConsumer<WidgetType, WidgetStyle> onAddWidget,
                             Consumer<WidgetInstance> onDeleteWidget) {
        ToggleGroup tabs = new ToggleGroup();
        VBox navigation = new VBox(4);
        navigation.getStyleClass().add("overlay-sidebar");
        StackPane content = new StackPane();
        content.getStyleClass().add("overlay-sidebar-content");

        ToggleButton widgetTab = tab("Widget", tabs);
        ToggleButton layersTab = tab("Layers", tabs);
        ToggleButton syncTab = tab("Sync", tabs);
        navigation.getChildren().addAll(widgetTab, layersTab, syncTab);
        VBox.setVgrow(navigation, Priority.ALWAYS);

        widgets = new WidgetsPanel(telemetry, registry, onAddWidget);
        LayersPanel layers = new LayersPanel(document, state, commands, registry, onDeleteWidget);
        SyncPanel sync = new SyncPanel(telemetry, document, commands, player);
        content.getChildren().addAll(widgets, layers, sync);
        layers.setVisible(false);
        layers.setManaged(false);
        sync.setVisible(false);
        sync.setManaged(false);

        widgetTab.setOnAction(event -> show(widgets, layers, sync));
        layersTab.setOnAction(event -> show(layers, widgets, sync));
        syncTab.setOnAction(event -> show(sync, widgets, layers));
        widgetTab.setSelected(true);

        setLeft(navigation);
        setCenter(content);
    }

    /** Shows widgets that were downloaded in the meantime. */
    void refreshWidgets() {
        widgets.showCards();
    }

    private static ToggleButton tab(String title, ToggleGroup group) {
        ToggleButton button = new ToggleButton(title);
        button.setToggleGroup(group);
        button.setMaxWidth(Double.MAX_VALUE);
        // A click on the open tab would switch it off.
        button.addEventHandler(ActionEvent.ACTION, event -> button.setSelected(true));
        return button;
    }

    private static void show(javafx.scene.Node selected,
                             javafx.scene.Node firstHidden, javafx.scene.Node secondHidden) {
        selected.setVisible(true);
        selected.setManaged(true);
        firstHidden.setVisible(false);
        firstHidden.setManaged(false);
        secondHidden.setVisible(false);
        secondHidden.setManaged(false);
        StackPane.setAlignment(selected, javafx.geometry.Pos.TOP_LEFT);
    }
}

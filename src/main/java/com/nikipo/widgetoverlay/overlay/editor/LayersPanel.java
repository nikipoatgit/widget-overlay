package com.nikipo.widgetoverlay.overlay.editor;

import com.nikipo.widgetoverlay.overlay.WidgetRegistry;
import com.nikipo.widgetoverlay.overlay.editor.command.CommandStack;
import com.nikipo.widgetoverlay.overlay.editor.command.ReorderLayerCommand;
import com.nikipo.widgetoverlay.overlay.model.OverlayDocument;
import com.nikipo.widgetoverlay.overlay.model.WidgetInstance;
import com.nikipo.widgetoverlay.ui.control.Symbol;
import com.nikipo.widgetoverlay.ui.control.SymbolButton;
import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Consumer;

/** The placed widgets from front to back. Rows can be dragged to change the order. */
public final class LayersPanel extends ScrollPane {

    private final OverlayDocument document;
    private final EditorState state;
    private final CommandStack commands;
    private final WidgetRegistry registry;
    private final Consumer<WidgetInstance> onDelete;
    private final VBox rows = new VBox();
    /** The document outlives the editor and holds this only weakly, so that a closed panel is not kept. */
    private final InvalidationListener widgetsListener = observable -> refresh();

    public LayersPanel(OverlayDocument document, EditorState state, CommandStack commands, WidgetRegistry registry,
                       Consumer<WidgetInstance> onDelete) {
        this.document = document;
        this.state = state;
        this.commands = commands;
        this.registry = registry;
        this.onDelete = onDelete;
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        setContent(rows);
        document.getWidgets().addListener(new WeakInvalidationListener(widgetsListener));
        refresh();
    }

    private void refresh() {
        List<WidgetInstance> widgets = document.getWidgets();
        if (widgets.isEmpty()) {
            Label empty = new Label("No widgets yet");
            empty.getStyleClass().add("secondary-label");
            rows.getChildren().setAll(empty);
            return;
        }
        rows.getChildren().setAll(widgets.stream().map(this::createRow).toList());
    }

    private Node createRow(WidgetInstance widget) {
        int index = document.getWidgets().indexOf(widget);
        Label name = new Label(registry.get(widget.getCapability()).name());
        name.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(name, Priority.ALWAYS);
        Button up = new SymbolButton(Symbol.UP, "Bring forward");
        up.setDisable(index == 0);
        up.setOnAction(event -> move(widget, index - 1));
        Button down = new SymbolButton(Symbol.DOWN, "Send backward");
        down.setDisable(index == document.getWidgets().size() - 1);
        down.setOnAction(event -> move(widget, index + 1));
        Button remove = new SymbolButton(Symbol.REMOVE, "Remove");
        remove.setOnAction(event -> onDelete.accept(widget));

        HBox row = new HBox(2, name, up, down, remove);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("layer-row");
        row.setOnMouseClicked(event -> state.selectedProperty().set(widget));
        configureDrag(row, widget);
        return row;
    }

    private void configureDrag(Node row, WidgetInstance widget) {
        row.setOnDragDetected(event -> {
            Dragboard dragboard = row.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.putString(widget.getId());
            dragboard.setContent(content);
            event.consume();
        });
        row.setOnDragOver(event -> {
            if (event.getDragboard().hasString() && !widget.getId().equals(event.getDragboard().getString())) {
                event.acceptTransferModes(TransferMode.MOVE);
            }
            event.consume();
        });
        row.setOnDragDropped(event -> {
            String sourceId = event.getDragboard().getString();
            WidgetInstance source = document.getWidgets().stream()
                    .filter(candidate -> candidate.getId().equals(sourceId))
                    .findFirst()
                    .orElse(null);
            if (source != null) {
                move(source, document.getWidgets().indexOf(widget));
            }
            event.setDropCompleted(source != null);
            event.consume();
        });
    }

    private void move(WidgetInstance widget, int to) {
        commands.execute(new ReorderLayerCommand(document, widget, document.getWidgets().indexOf(widget), to));
    }
}

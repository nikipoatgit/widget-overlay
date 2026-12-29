package com.nikipo.widgetoverlay.overlay.editor;

import com.nikipo.widgetoverlay.overlay.WidgetRegistry;
import com.nikipo.widgetoverlay.overlay.widget.StyleCategory;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;
import com.nikipo.widgetoverlay.overlay.widget.WidgetType;
import com.nikipo.widgetoverlay.telemetry.Telemetry;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * All widgets. Those whose data is missing in the log come last and cannot be added. The style filter decides which
 * style a new widget gets.
 */
public final class WidgetsPanel extends ScrollPane {

    private static final String ALL = "All";

    private final Telemetry telemetry;
    private final WidgetRegistry registry;
    private final BiConsumer<WidgetType, WidgetStyle> onAdd;
    private final ChoiceBox<Object> widgetFilter = new ChoiceBox<>();
    private final ChoiceBox<Object> styleFilter = new ChoiceBox<>();
    private final TilePane grid = new TilePane(8, 8);

    public WidgetsPanel(Telemetry telemetry, WidgetRegistry registry, BiConsumer<WidgetType, WidgetStyle> onAdd) {
        this.telemetry = telemetry;
        this.registry = registry;
        this.onAdd = onAdd;
        widgetFilter.getItems().add(ALL);
        registry.available(telemetry).forEach(type -> widgetFilter.getItems().add(type.name()));
        styleFilter.getItems().add(ALL);
        styleFilter.getItems().addAll((Object[]) StyleCategory.values());
        for (ChoiceBox<Object> filter : List.of(widgetFilter, styleFilter)) {
            filter.setValue(ALL);
            filter.valueProperty().addListener(observable -> showCards());
        }

        HBox filters = new HBox(8, new Label("Widget"), widgetFilter, new Label("Style"), styleFilter);
        filters.setAlignment(Pos.CENTER_RIGHT);
        VBox content = new VBox(8, filters, grid);
        setFitToWidth(true);
        setContent(content);
        showCards();
    }

    void showCards() {
        StyleCategory category = styleFilter.getValue() instanceof StyleCategory chosen ? chosen : null;
        grid.getChildren().clear();
        addCards(registry.available(telemetry), category, true);
        addCards(registry.unavailable(telemetry), category, false);
    }

    private void addCards(List<WidgetType> types, StyleCategory category, boolean available) {
        for (WidgetType type : types) {
            if (ALL.equals(widgetFilter.getValue()) || type.name().equals(widgetFilter.getValue())) {
                Button card = createCard(type, type.firstStyle(category));
                card.setDisable(!available);
                grid.getChildren().add(card);
            }
        }
    }

    private Button createCard(WidgetType type, WidgetStyle style) {
        Label name = new Label(type.name());
        name.getStyleClass().add("widget-card-name");
        Label description = new Label(style.name());
        description.getStyleClass().add("widget-card-description");
        VBox details = new VBox(2, name, description);
        details.setAlignment(Pos.CENTER_LEFT);
        details.setPadding(new Insets(2, 0, 2, 0));

        Button card = new Button();
        card.setGraphic(details);
        card.getStyleClass().add("widget-card");
        card.setPrefWidth(190);
        card.setOnAction(event -> onAdd.accept(type, style));
        return card;
    }
}

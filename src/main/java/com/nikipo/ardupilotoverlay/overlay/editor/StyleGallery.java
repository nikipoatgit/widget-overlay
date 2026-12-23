package com.nikipo.ardupilotoverlay.overlay.editor;

import com.nikipo.ardupilotoverlay.overlay.widget.StyleCategory;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetType;
import com.nikipo.ardupilotoverlay.ui.control.Symbol;
import javafx.geometry.Bounds;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Shows the current style and opens a gallery with a preview of every style, sorted by category. */
final class StyleGallery extends Button {

    private static final double PREVIEW_WIDTH = 132;
    private static final double PREVIEW_HEIGHT = 80;
    private static final int COLUMNS = 3;
    private static final double WIDTH = COLUMNS * (PREVIEW_WIDTH + 18) + 40;
    private static final double LIST_HEIGHT = 380;

    private final WidgetType type;
    private final WidgetStyle current;
    private final Supplier<StyleInput> input;
    private final Consumer<WidgetStyle> onChoose;
    private final Popup popup = new Popup();
    private final VBox previews = new VBox(8);

    /** @param input gives the widget's value and settings, so that previews look like the result */
    StyleGallery(WidgetType type, WidgetStyle current, Supplier<StyleInput> input, Consumer<WidgetStyle> onChoose) {
        super(current.category() + " \u2013 " + current.name(), Symbol.DOWN.createIcon());
        setContentDisplay(ContentDisplay.RIGHT);
        setGraphicTextGap(8);
        this.type = type;
        this.current = current;
        this.input = input;
        this.onChoose = onChoose;
        popup.setAutoHide(true);
        setOnAction(event -> open());
    }

    private void open() {
        FlowPane filter = new FlowPane(4, 4);
        ToggleGroup group = new ToggleGroup();
        for (StyleCategory category : StyleCategory.values()) {
            filter.getChildren().add(categoryButton(category.toString(), List.of(category), group,
                    category == current.category()));
        }
        filter.getChildren().add(categoryButton("All (" + type.styles().size() + ")",
                List.of(StyleCategory.values()), group, false));

        ScrollPane list = new ScrollPane(previews);
        list.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        list.setFitToWidth(true);
        list.setPrefHeight(LIST_HEIGHT);
        VBox content = new VBox(10, filter, list);
        content.setPrefWidth(WIDTH);
        content.getStylesheets().setAll(getScene().getStylesheets());
        content.getStyleClass().addAll("root", "style-gallery");
        popup.getContent().setAll(content);

        Bounds button = localToScreen(getBoundsInLocal());
        popup.show(this, button.getMinX(), button.getMaxY() + 4);
        // Lines up with the right edge of the button, which is near the edge of the window.
        popup.setX(button.getMaxX() - popup.getWidth());
    }

    private ToggleButton categoryButton(String text, List<StyleCategory> categories, ToggleGroup group,
                                        boolean selected) {
        ToggleButton button = new ToggleButton(text);
        button.setToggleGroup(group);
        button.getStyleClass().add("style-category");
        button.setOnAction(event -> {
            // Clicking the selected button again would turn it off.
            button.setSelected(true);
            showStyles(categories);
        });
        if (selected) {
            button.setSelected(true);
            showStyles(categories);
        }
        return button;
    }

    private void showStyles(List<StyleCategory> categories) {
        previews.getChildren().clear();
        StyleInput shown = input.get();
        for (StyleCategory category : categories) {
            if (categories.size() > 1) {
                Label title = new Label(category.toString());
                title.getStyleClass().add("widget-card-name");
                previews.getChildren().add(title);
            }
            TilePane tiles = new TilePane(8, 8);
            tiles.setPrefColumns(COLUMNS);
            type.styles().stream().filter(style -> style.category() == category)
                    .forEach(style -> tiles.getChildren().add(preview(style, shown)));
            previews.getChildren().add(tiles);
        }
    }

    private Button preview(WidgetStyle style, StyleInput shown) {
        Button button = new Button(style.name(), new StylePreview(style, shown, PREVIEW_WIDTH, PREVIEW_HEIGHT));
        button.setContentDisplay(ContentDisplay.TOP);
        button.getStyleClass().add("style-preview");
        if (style == current) {
            button.getStyleClass().add("style-preview-current");
        }
        button.setOnAction(event -> {
            popup.hide();
            if (style != current) {
                onChoose.accept(style);
            }
        });
        return button;
    }
}

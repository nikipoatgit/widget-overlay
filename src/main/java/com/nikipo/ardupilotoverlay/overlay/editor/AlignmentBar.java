package com.nikipo.ardupilotoverlay.overlay.editor;

import com.nikipo.ardupilotoverlay.ui.control.Symbol;
import com.nikipo.ardupilotoverlay.ui.control.SymbolToggle;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

/** The row above the video that helps with placing widgets. */
final class AlignmentBar extends HBox {

    /**
     * @param flip    swaps left and right of the selected widget
     * @param rotate  turns the selected widget by a right angle
     */
    AlignmentBar(EditorState state, Runnable flip, Runnable rotate) {
        super(6);
        Label snapTo = new Label("Snap to");
        snapTo.getStyleClass().add("secondary-label");
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        Button mirror = new Button("Flip");
        mirror.setTooltip(new Tooltip("Swaps left and right of the selected widget, for the other side of the video. "
                + "Text stays readable.\nNot available for maps, compasses and horizons, which would show wrong directions"));
        mirror.disableProperty().bind(state.canFlipProperty().not());
        mirror.setOnAction(event -> flip.run());
        Button turn = new Button("Rotate 90°");
        turn.setTooltip(new Tooltip("Turns the selected widget. Any other angle: Properties, Size and rotation"));
        turn.disableProperty().bind(state.selectedProperty().isNull());
        turn.setOnAction(event -> rotate.run());

        getChildren().addAll(snapTo,
                new SymbolToggle(Symbol.SNAP_EDGES, "Snap to edges",
                        "Widgets stop at the edges and the middle of the video", state.snapToEdgesProperty()),
                new SymbolToggle(Symbol.SNAP_WIDGETS, "Snap to widgets",
                        "Widgets line up with each other", state.snapToWidgetsProperty()),
                new SymbolToggle(Symbol.SNAP_GRID, "Snap to grid",
                        "Widgets stop at the lines of the grid", state.snapToGridProperty()),
                new SymbolToggle(Symbol.SNAP_RIGHT_ANGLES, "Snap to right angles",
                        "The rotation slider stops at 0, 90 and 180 degrees", state.snapToRightAnglesProperty()),
                space,
                new SymbolToggle(Symbol.SHOW_GRID, "Show grid",
                        "Shows the grid over the video", state.showGridProperty()),
                mirror, turn);
        setAlignment(Pos.CENTER_LEFT);
        getStyleClass().add("alignment-bar");
    }
}

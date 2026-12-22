package com.nikipo.ardupilotoverlay.overlay.view;

import com.nikipo.ardupilotoverlay.overlay.command.AddWidgetCommand;
import com.nikipo.ardupilotoverlay.overlay.command.CommandStack;
import com.nikipo.ardupilotoverlay.overlay.command.MoveWidgetCommand;
import com.nikipo.ardupilotoverlay.overlay.model.OverlayDocument;
import com.nikipo.ardupilotoverlay.overlay.model.WidgetInstance;
import com.nikipo.ardupilotoverlay.overlay.widget.StyleInput;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetPlacer;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetRegistry;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetRenderer;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetStyle;
import com.nikipo.ardupilotoverlay.overlay.widget.WidgetType;
import javafx.collections.ListChangeListener;
import javafx.scene.Cursor;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Line;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Shows the widgets over the video and lets the user select and move them. */
public final class OverlayCanvas extends Pane {

    private static final int GRID_CELLS = 20;

    private final OverlayDocument document;
    private final EditorState state;
    private final WidgetRegistry registry;
    private final CommandStack commands;
    private final Map<String, WidgetView> views = new HashMap<>();
    private final Map<String, Object> values = new HashMap<>();
    private WidgetInstance dragged;
    private double pressX;
    private double pressY;
    private double oldX;
    private double oldY;

    public OverlayCanvas(OverlayDocument document, EditorState state, WidgetRegistry registry, CommandStack commands) {
        this.document = document;
        this.state = state;
        this.registry = registry;
        this.commands = commands;
        getStyleClass().add("overlay-canvas");
        setFocusTraversable(true);
        document.getWidgets().addListener((ListChangeListener<WidgetInstance>) change -> refresh());
        widthProperty().addListener(observable -> refresh());
        heightProperty().addListener(observable -> refresh());
        state.showGridProperty().addListener(observable -> refresh());
        setOnMousePressed(event -> {
            // Keyboard shortcuts work once the video area has been clicked.
            requestFocus();
            state.selectedProperty().set(null);
        });
        refresh();
    }

    public void refresh() {
        getChildren().clear();
        if (state.showGridProperty().get()) {
            addGrid();
        }
        for (WidgetInstance widget : document.getWidgets().reversed()) {
            WidgetView view = views.computeIfAbsent(widget.getId(), id -> createView(widget));
            view.setVisible(widget.isVisible());
            getChildren().add(view);
            render(widget, view);
        }
    }

    public void setValue(WidgetInstance widget, Object value) {
        values.put(widget.getId(), value);
        render(widget, views.get(widget.getId()));
    }

    private WidgetView createView(WidgetInstance widget) {
        WidgetView view = new WidgetView();
        view.setCursor(Cursor.MOVE);
        view.setOnMousePressed(event -> startDrag(widget, event));
        view.setOnMouseDragged(event -> drag(widget, event));
        view.setOnMouseReleased(event -> finishDrag(widget));
        return view;
    }

    /** Adds a widget at its usual place and selects it. */
    public void add(WidgetType type, WidgetStyle style, Object value) {
        WidgetInstance widget = new WidgetInstance(UUID.randomUUID().toString(), type.capability());
        widget.setStyle(style.id());
        values.put(widget.getId(), value);
        WidgetPlacer.place(widget, type, document.getWidgets(),
                other -> WidgetRenderer.size(style(other), input(other), getWidth(), getHeight()),
                getWidth(), getHeight());
        commands.execute(new AddWidgetCommand(document, widget));
        state.selectedProperty().set(widget);
    }

    private WidgetStyle style(WidgetInstance widget) {
        return registry.get(widget.getCapability()).style(widget.getStyle());
    }

    /** What a widget shows now. */
    StyleInput input(WidgetInstance widget) {
        return new StyleInput(values.get(widget.getId()), widget.getProperties(), document.getUnitSystem());
    }

    private void render(WidgetInstance widget, WidgetView view) {
        view.show(style(widget), input(widget), getWidth(), getHeight());
        // The size may have changed, which moves widgets placed near an edge.
        view.relocate(widget.getX() * Math.max(0, getWidth() - view.prefWidth(-1)),
                widget.getY() * Math.max(0, getHeight() - view.prefHeight(-1)));
    }

    private void startDrag(WidgetInstance widget, MouseEvent event) {
        event.consume();
        requestFocus();
        if (event.getButton() != MouseButton.PRIMARY || widget.isLocked()) {
            return;
        }
        state.selectedProperty().set(widget);
        dragged = widget;
        pressX = event.getSceneX();
        pressY = event.getSceneY();
        oldX = widget.getX();
        oldY = widget.getY();
    }

    private void drag(WidgetInstance widget, MouseEvent event) {
        event.consume();
        if (dragged != widget) {
            return;
        }
        // Positions are fractions of the free space around the widget.
        WidgetView view = views.get(widget.getId());
        widget.setX(snap(oldX + (event.getSceneX() - pressX) / Math.max(1, getWidth() - view.prefWidth(-1))));
        widget.setY(snap(oldY + (event.getSceneY() - pressY) / Math.max(1, getHeight() - view.prefHeight(-1))));
        render(widget, view);
    }

    private void finishDrag(WidgetInstance widget) {
        if (dragged == widget && (oldX != widget.getX() || oldY != widget.getY())) {
            commands.execute(new MoveWidgetCommand(widget, oldX, oldY, widget.getX(), widget.getY()));
        }
        dragged = null;
    }

    private double snap(double position) {
        return state.snapToGridProperty().get()
                ? (double) Math.round(position * GRID_CELLS) / GRID_CELLS
                : position;
    }

    private void addGrid() {
        for (int i = 1; i < GRID_CELLS; i++) {
            double x = getWidth() * i / GRID_CELLS;
            double y = getHeight() * i / GRID_CELLS;
            for (Line line : new Line[]{new Line(x, 0, x, getHeight()), new Line(0, y, getWidth(), y)}) {
                line.getStyleClass().add("overlay-grid-line");
                line.setMouseTransparent(true);
                getChildren().add(line);
            }
        }
    }
}

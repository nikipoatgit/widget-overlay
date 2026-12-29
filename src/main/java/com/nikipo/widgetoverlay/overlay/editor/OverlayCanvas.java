package com.nikipo.widgetoverlay.overlay.editor;

import com.nikipo.widgetoverlay.overlay.WidgetRegistry;
import com.nikipo.widgetoverlay.overlay.editor.command.AddWidgetCommand;
import com.nikipo.widgetoverlay.overlay.editor.command.CommandStack;
import com.nikipo.widgetoverlay.overlay.editor.command.MoveWidgetCommand;
import com.nikipo.widgetoverlay.overlay.model.OverlayDocument;
import com.nikipo.widgetoverlay.overlay.model.WidgetInstance;
import com.nikipo.widgetoverlay.overlay.widget.Placement;
import com.nikipo.widgetoverlay.overlay.widget.StyleInput;
import com.nikipo.widgetoverlay.overlay.widget.WidgetPlacer;
import com.nikipo.widgetoverlay.overlay.widget.WidgetRenderer;
import com.nikipo.widgetoverlay.overlay.widget.WidgetStyle;
import com.nikipo.widgetoverlay.overlay.widget.WidgetType;
import javafx.collections.ListChangeListener;
import javafx.collections.WeakListChangeListener;
import javafx.scene.Cursor;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Shows the widgets over the video and lets the user select and move them. */
public final class OverlayCanvas extends Pane {

    private static final int GRID_CELLS = 20;
    /** How close a widget must be to a line to stop there, in pixels of the screen. */
    private static final double SNAP_DISTANCE = 8;

    private final OverlayDocument document;
    private final EditorState state;
    private final WidgetRegistry registry;
    private final CommandStack commands;
    private final Map<String, WidgetView> views = new HashMap<>();
    private final Map<String, Object> values = new HashMap<>();
    /** The document outlives the editor and holds this only weakly, so that a closed canvas is not kept. */
    private final ListChangeListener<WidgetInstance> widgetsListener = change -> refresh();
    /** Show what a dragged widget is aligned with. */
    private final Line verticalGuide = createLine("overlay-guide-line");
    private final Line horizontalGuide = createLine("overlay-guide-line");
    private WidgetInstance dragged;
    private double pressX;
    private double pressY;
    private double startX;
    private double startY;
    private double oldX;
    private double oldY;

    public OverlayCanvas(OverlayDocument document, EditorState state, WidgetRegistry registry, CommandStack commands) {
        this.document = document;
        this.state = state;
        this.registry = registry;
        this.commands = commands;
        getStyleClass().add("overlay-canvas");
        setFocusTraversable(true);
        // Widgets may be partly outside the video.
        Rectangle video = new Rectangle();
        video.widthProperty().bind(widthProperty());
        video.heightProperty().bind(heightProperty());
        setClip(video);
        hideGuides();
        document.getWidgets().addListener(new WeakListChangeListener<>(widgetsListener));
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
        getChildren().addAll(verticalGuide, horizontalGuide);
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

    /**
     * Adds a widget at its usual place and selects it.
     *
     * @param estimated whether the label should say that nothing measured the value
     */
    public void add(WidgetType type, WidgetStyle style, Object value, boolean estimated) {
        WidgetInstance widget = new WidgetInstance(UUID.randomUUID().toString(), type.capability());
        widget.setStyle(style.id());
        if (estimated) {
            type.styles().stream().flatMap(one -> one.properties().stream())
                    .filter(property -> property.key().equals("label")).findFirst()
                    .ifPresent(label -> widget.setProperty("label", label.defaultValue() + " EST."));
        }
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
        Object value = values.get(widget.getId());
        // Between two messages the video shows nothing, but here the user must be able to move the widget.
        return new StyleInput("".equals(value) ? null : value, widget.getProperties(), document.getUnitSystem());
    }

    private void render(WidgetInstance widget, WidgetView view) {
        view.show(style(widget), input(widget), getWidth(), getHeight());
        // The size may have changed, which moves widgets placed near an edge.
        view.relocate(Placement.start(widget.getX(), view.prefWidth(-1), getWidth()),
                Placement.start(widget.getY(), view.prefHeight(-1), getHeight()));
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
        WidgetView view = views.get(widget.getId());
        startX = view.getLayoutX();
        startY = view.getLayoutY();
        oldX = widget.getX();
        oldY = widget.getY();
    }

    private void drag(WidgetInstance widget, MouseEvent event) {
        event.consume();
        if (dragged != widget) {
            return;
        }
        WidgetView view = views.get(widget.getId());
        double width = view.prefWidth(-1);
        double height = view.prefHeight(-1);
        double x = startX + event.getSceneX() - pressX;
        double y = startY + event.getSceneY() - pressY;

        // What the user sees is aligned, not the transparent room around it.
        WidgetStyle.Size visible = visibleSize(widget);
        double roomX = (width - visible.width()) / 2;
        double roomY = (height - visible.height()) / 2;
        Snapper columns = new Snapper();
        Snapper rows = new Snapper();
        addSnapLines(widget, columns, rows);
        Snapper.Snap column = columns.snap(x + roomX, visible.width(), SNAP_DISTANCE);
        Snapper.Snap row = rows.snap(y + roomY, visible.height(), SNAP_DISTANCE);
        hideGuides();
        if (column != null) {
            showLine(verticalGuide, column.line(), 0, column.line(), getHeight());
        } else if (state.snapToGridProperty().get()) {
            column = snapToGrid(x + roomX, visible.width(), getWidth());
        }
        if (row != null) {
            showLine(horizontalGuide, 0, row.line(), getWidth(), row.line());
        } else if (state.snapToGridProperty().get()) {
            row = snapToGrid(y + roomY, visible.height(), getHeight());
        }
        widget.setX(Placement.position(column == null ? x : column.start() - roomX, width, getWidth()));
        widget.setY(Placement.position(row == null ? y : row.start() - roomY, height, getHeight()));
        render(widget, view);
    }

    private void addSnapLines(WidgetInstance widget, Snapper columns, Snapper rows) {
        if (state.snapToEdgesProperty().get()) {
            columns.addBox(0, getWidth());
            rows.addBox(0, getHeight());
        }
        if (state.snapToWidgetsProperty().get()) {
            for (WidgetInstance other : document.getWidgets()) {
                if (other != widget && other.isVisible()) {
                    WidgetView view = views.get(other.getId());
                    WidgetStyle.Size size = visibleSize(other);
                    columns.addBox(view.getLayoutX() + (view.prefWidth(-1) - size.width()) / 2, size.width());
                    rows.addBox(view.getLayoutY() + (view.prefHeight(-1) - size.height()) / 2, size.height());
                }
            }
        }
    }

    /** Unlike the other lines, the grid always decides the place. */
    private static Snapper.Snap snapToGrid(double start, double size, double surface) {
        Snapper grid = new Snapper();
        for (int i = 0; i <= GRID_CELLS; i++) {
            grid.addEdge(surface * i / GRID_CELLS);
        }
        return grid.snap(start, size, surface / GRID_CELLS / 2);
    }

    private WidgetStyle.Size visibleSize(WidgetInstance widget) {
        return WidgetRenderer.visibleSize(style(widget), input(widget), getWidth(), getHeight());
    }

    private void finishDrag(WidgetInstance widget) {
        if (dragged == widget && (oldX != widget.getX() || oldY != widget.getY())) {
            commands.execute(new MoveWidgetCommand(widget, oldX, oldY, widget.getX(), widget.getY()));
        }
        dragged = null;
        hideGuides();
    }

    private void addGrid() {
        for (int i = 1; i < GRID_CELLS; i++) {
            double x = getWidth() * i / GRID_CELLS;
            double y = getHeight() * i / GRID_CELLS;
            Line vertical = createLine("overlay-grid-line");
            Line horizontal = createLine("overlay-grid-line");
            showLine(vertical, x, 0, x, getHeight());
            showLine(horizontal, 0, y, getWidth(), y);
            getChildren().addAll(vertical, horizontal);
        }
    }

    private void hideGuides() {
        verticalGuide.setVisible(false);
        horizontalGuide.setVisible(false);
    }

    private static Line createLine(String styleClass) {
        Line line = new Line();
        line.getStyleClass().add(styleClass);
        line.setMouseTransparent(true);
        return line;
    }

    private static void showLine(Line line, double startX, double startY, double endX, double endY) {
        line.setStartX(startX);
        line.setStartY(startY);
        line.setEndX(endX);
        line.setEndY(endY);
        line.setVisible(true);
    }
}

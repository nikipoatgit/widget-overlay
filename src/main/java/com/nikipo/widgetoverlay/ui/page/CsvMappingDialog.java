package com.nikipo.widgetoverlay.ui.page;

import com.nikipo.widgetoverlay.telemetry.parser.CsvField;
import com.nikipo.widgetoverlay.telemetry.parser.CsvMapping;
import com.nikipo.widgetoverlay.telemetry.parser.CsvTable;
import com.nikipo.widgetoverlay.telemetry.parser.CsvUnit;
import com.nikipo.widgetoverlay.ui.control.Dialogs;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Lets the user say which column of a CSV file holds which value, and in which unit. */
final class CsvMappingDialog extends Dialog<CsvMapping> {

    private static final String NOT_USED = "Not used";
    private static final ButtonType OPEN = new ButtonType("Open", ButtonData.OK_DONE);

    private final CsvTable table;
    private final List<Row> rows = new ArrayList<>();
    private final Label problem = new Label();

    CsvMappingDialog(Window owner, CsvTable table, CsvMapping initial) {
        this.table = table;
        initOwner(owner);
        setTitle("Match the columns");
        Label title = new Label("Match the columns");
        title.getStyleClass().add("panel-header");
        Label help = new Label("Choose the column and the unit for each value. An example is on the right, "
                + "in metric units.");
        help.getStyleClass().add("secondary-label");
        problem.getStyleClass().add("secondary-label");

        GridPane grid = new GridPane(12, 6);
        for (CsvField field : CsvField.values()) {
            Row row = new Row(field, initial.get(field));
            rows.add(row);
            grid.addRow(grid.getRowCount(), row.name, row.columns, row.units, row.example);
        }
        ScrollPane list = new ScrollPane(grid);
        list.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        list.setPrefViewportHeight(400);

        getDialogPane().setContent(new VBox(12, title, help, list, problem));
        getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, OPEN);
        Dialogs.applyTheme(this);
        setResultConverter(button -> button == OPEN ? createMapping() : null);
        update();
    }

    private void update() {
        String text = findProblem();
        problem.setText(text);
        getDialogPane().lookupButton(OPEN).setDisable(!text.isEmpty());
    }

    /** Says why the file cannot be opened yet, or returns an empty text. */
    private String findProblem() {
        if (rows.getFirst().column() == null) {
            return "Choose the column with the time.";
        }
        for (Row row : rows) {
            if (!row.readable) {
                return row.field + " cannot be read. Choose another column or unit.";
            }
        }
        if (rows.stream().filter(row -> row.column() != null).count() < 2) {
            return "Choose a column for at least one more value.";
        }
        return "";
    }

    private CsvMapping createMapping() {
        CsvMapping mapping = new CsvMapping();
        rows.forEach(row -> mapping.set(row.field, row.column()));
        return mapping;
    }

    /** The controls for one value. */
    private final class Row {
        private final CsvField field;
        private final Label name;
        private final ComboBox<String> columns = new ComboBox<>();
        private final ComboBox<CsvUnit> units = new ComboBox<>();
        private final Label example = new Label();
        private boolean readable;

        Row(CsvField field, CsvMapping.Column initial) {
            this.field = field;
            name = new Label(field.toString());
            name.setMinWidth(150);
            columns.getItems().add(NOT_USED);
            columns.getItems().addAll(table.columns());
            columns.setCellFactory(list -> new ColumnCell());
            columns.setVisibleRowCount(12);
            columns.setPrefWidth(230);
            columns.setAccessibleText("Column for " + field);
            units.getItems().addAll(field.units());
            units.setPrefWidth(130);
            units.setAccessibleText("Unit of " + field);
            example.setPrefWidth(170);
            example.getStyleClass().add("secondary-label");

            columns.getSelectionModel().select(initial == null ? NOT_USED : initial.name());
            units.setValue(initial == null ? null : initial.unit());
            showExample();
            columns.setOnAction(event -> {
                units.setValue(chooseUnit());
                refresh();
            });
            units.setOnAction(event -> refresh());
        }

        private void refresh() {
            showExample();
            update();
        }

        private void showExample() {
            CsvMapping.Column column = column();
            units.setVisible(column != null && units.getItems().size() > 1);
            String text = column == null ? "" : table.example(field, column);
            readable = text != null;
            example.setText(readable ? text : "Cannot read this");
        }

        /** The unit that the column probably has, otherwise the first one that can be read. */
        private CsvUnit chooseUnit() {
            if (columns.getSelectionModel().getSelectedIndex() == 0 || units.getItems().isEmpty()) {
                return null;
            }
            CsvUnit suggested = table.suggestUnit(field, columns.getValue());
            return Stream.concat(Stream.of(suggested), units.getItems().stream())
                    .filter(unit -> table.example(field, new CsvMapping.Column(columns.getValue(), unit)) != null)
                    .findFirst().orElse(suggested);
        }

        /** The chosen column, or null if the value is not used. */
        private CsvMapping.Column column() {
            return columns.getSelectionModel().getSelectedIndex() == 0 ? null
                    : new CsvMapping.Column(columns.getValue(), units.getValue());
        }
    }

    /** A very long name must not make the list wider than the screen. */
    private static final class ColumnCell extends ListCell<String> {
        @Override
        protected void updateItem(String column, boolean empty) {
            super.updateItem(column, empty);
            setText(empty ? null : column);
        }

        @Override
        protected double computePrefWidth(double height) {
            return Math.min(super.computePrefWidth(height), 400);
        }
    }
}

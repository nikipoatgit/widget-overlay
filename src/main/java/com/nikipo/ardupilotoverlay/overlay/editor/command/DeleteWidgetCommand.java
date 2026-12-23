package com.nikipo.ardupilotoverlay.overlay.editor.command;

import com.nikipo.ardupilotoverlay.overlay.model.OverlayDocument;
import com.nikipo.ardupilotoverlay.overlay.model.WidgetInstance;

public final class DeleteWidgetCommand implements Command {
    private final OverlayDocument document;
    private final WidgetInstance widget;
    private int index;
    public DeleteWidgetCommand(OverlayDocument document, WidgetInstance widget) {
        this.document = document;
        this.widget = widget;
    }
    @Override
    public void execute() {
        index = document.getWidgets().indexOf(widget);
        if (index >= 0)
            document.getWidgets().remove(index);
    }
    @Override
    public void undo() {
        if (index >= 0)
            document.getWidgets().add(index, widget);
    }
}

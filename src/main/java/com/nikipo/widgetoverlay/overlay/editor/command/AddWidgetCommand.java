package com.nikipo.widgetoverlay.overlay.editor.command;

import com.nikipo.widgetoverlay.overlay.model.OverlayDocument;
import com.nikipo.widgetoverlay.overlay.model.WidgetInstance;

public record AddWidgetCommand(OverlayDocument document, WidgetInstance widget) implements Command {
    @Override
    public void execute() { document.addTop(widget); }
    @Override
    public void undo() { document.getWidgets().remove(widget); }
}

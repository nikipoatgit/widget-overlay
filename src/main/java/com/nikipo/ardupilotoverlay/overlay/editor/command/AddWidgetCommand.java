package com.nikipo.ardupilotoverlay.overlay.editor.command;

import com.nikipo.ardupilotoverlay.overlay.model.OverlayDocument;
import com.nikipo.ardupilotoverlay.overlay.model.WidgetInstance;

public record AddWidgetCommand(OverlayDocument document, WidgetInstance widget) implements Command {
    @Override
    public void execute() { document.addTop(widget); }
    @Override
    public void undo() { document.getWidgets().remove(widget); }
}

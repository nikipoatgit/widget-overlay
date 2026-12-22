package com.nikipo.ardupilotoverlay.overlay.command;
import com.nikipo.ardupilotoverlay.overlay.model.*;
public record AddWidgetCommand(OverlayDocument document, WidgetInstance widget) implements Command {
    public void execute() { document.addTop(widget); }
    public void undo() { document.getWidgets().remove(widget); }
}

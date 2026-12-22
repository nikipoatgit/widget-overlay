package com.nikipo.ardupilotoverlay.overlay.command;
import com.nikipo.ardupilotoverlay.overlay.model.*;
public final class DeleteWidgetCommand implements Command {
    private final OverlayDocument document; private final WidgetInstance widget; private int index;
    public DeleteWidgetCommand(OverlayDocument document, WidgetInstance widget) { this.document=document; this.widget=widget; }
    public void execute() { index=document.getWidgets().indexOf(widget); if (index >= 0) document.getWidgets().remove(index); }
    public void undo() { if (index >= 0) document.getWidgets().add(index, widget); }
}

package com.nikipo.ardupilotoverlay.overlay.editor.command;

import com.nikipo.ardupilotoverlay.overlay.model.WidgetInstance;

public record MoveWidgetCommand(WidgetInstance widget, double oldX, double oldY, double newX, double newY)
        implements Command {
    @Override
    public void execute() { widget.setX(newX); widget.setY(newY); }
    @Override
    public void undo() { widget.setX(oldX); widget.setY(oldY); }
}

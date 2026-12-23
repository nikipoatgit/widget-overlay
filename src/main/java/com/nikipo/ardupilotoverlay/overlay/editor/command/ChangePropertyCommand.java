package com.nikipo.ardupilotoverlay.overlay.editor.command;

import java.util.function.Consumer;

public record ChangePropertyCommand<T>(Consumer<T> setter, T oldValue, T newValue) implements Command {
    @Override
    public void execute() { setter.accept(newValue); }
    @Override
    public void undo() { setter.accept(oldValue); }
}

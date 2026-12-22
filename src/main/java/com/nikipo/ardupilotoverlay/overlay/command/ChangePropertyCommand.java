package com.nikipo.ardupilotoverlay.overlay.command;

import java.util.function.Consumer;

public record ChangePropertyCommand<T>(Consumer<T> setter, T oldValue, T newValue) implements Command {
    public void execute() { setter.accept(newValue); }
    public void undo() { setter.accept(oldValue); }
}

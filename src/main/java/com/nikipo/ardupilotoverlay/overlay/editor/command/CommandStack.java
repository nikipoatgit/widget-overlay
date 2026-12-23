package com.nikipo.ardupilotoverlay.overlay.editor.command;

import java.util.ArrayDeque;
import java.util.Deque;

public final class CommandStack {
    private final Deque<Command> undo = new ArrayDeque<>();
    private final Deque<Command> redo = new ArrayDeque<>();
    public void execute(Command command) {
        command.execute();
        undo.push(command);
        // A new edit creates a different history branch, so previously undone
        // commands must not be reapplied to the new document state.
        redo.clear();
    }
    public void undo() { if (!undo.isEmpty()) { Command c = undo.pop(); c.undo(); redo.push(c); } }
    public void redo() { if (!redo.isEmpty()) { Command c = redo.pop(); c.execute(); undo.push(c); } }
}

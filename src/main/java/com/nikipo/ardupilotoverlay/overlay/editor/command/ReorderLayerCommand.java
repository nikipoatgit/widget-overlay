package com.nikipo.ardupilotoverlay.overlay.editor.command;

import com.nikipo.ardupilotoverlay.overlay.model.OverlayDocument;
import com.nikipo.ardupilotoverlay.overlay.model.WidgetInstance;

public record ReorderLayerCommand(OverlayDocument document, WidgetInstance widget, int from, int to)
        implements Command {
    @Override
    public void execute() { move(from, to); }
    @Override
    public void undo() { move(to, from); }
    private void move(int source, int target) {
        if (source >= 0 && target >= 0 && source < document.getWidgets().size()
                && target < document.getWidgets().size())
            document.getWidgets().add(target, document.getWidgets().remove(source));
    }
}

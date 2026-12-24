package com.nikipo.widgetoverlay.overlay.editor.command;

import com.nikipo.widgetoverlay.overlay.model.OverlayDocument;
import com.nikipo.widgetoverlay.overlay.model.UnitSystem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommandStackTest {

    private final OverlayDocument document = new OverlayDocument();
    private final CommandStack commands = new CommandStack();

    @Test
    void undoesAndRepeatsSyncAndUnitsInOrder() {
        document.setSyncOffsetMs(1200);
        changeOffset(5000);
        commands.execute(new ChangePropertyCommand<>(
                document::setUnitSystem, document.getUnitSystem(), UnitSystem.IMPERIAL));

        commands.undo();
        assertEquals(UnitSystem.METRIC, document.getUnitSystem());
        assertEquals(5000, document.getSyncOffsetMs());
        commands.undo();
        assertEquals(1200, document.getSyncOffsetMs());

        commands.redo();
        commands.redo();
        assertEquals(5000, document.getSyncOffsetMs());
        assertEquals(UnitSystem.IMPERIAL, document.getUnitSystem());
    }

    @Test
    void aNewChangeEndsRedo() {
        changeOffset(5000);
        commands.undo();
        changeOffset(7000);
        commands.redo();
        assertEquals(7000, document.getSyncOffsetMs());
    }

    private void changeOffset(long offsetMs) {
        commands.execute(new ChangePropertyCommand<>(
                document::setSyncOffsetMs, document.getSyncOffsetMs(), offsetMs));
    }
}

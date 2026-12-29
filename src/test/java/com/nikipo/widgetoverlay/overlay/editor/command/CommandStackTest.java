package com.nikipo.widgetoverlay.overlay.editor.command;

import com.nikipo.widgetoverlay.overlay.model.LogSync;
import com.nikipo.widgetoverlay.overlay.model.OverlayDocument;
import com.nikipo.widgetoverlay.overlay.model.UnitSystem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommandStackTest {

    private final OverlayDocument document = new OverlayDocument();
    private final CommandStack commands = new CommandStack();

    @Test
    void undoesAndRepeatsSyncAndUnitsInOrder() {
        document.setSync(LogSync.NONE.matching(1.2, 0));
        changeOffset(5);
        commands.execute(new ChangePropertyCommand<>(
                document::setUnitSystem, document.getUnitSystem(), UnitSystem.IMPERIAL));

        commands.undo();
        assertEquals(UnitSystem.METRIC, document.getUnitSystem());
        assertEquals(5.0, document.getSync().offsetSeconds());
        commands.undo();
        assertEquals(1.2, document.getSync().offsetSeconds());

        commands.redo();
        commands.redo();
        assertEquals(5.0, document.getSync().offsetSeconds());
        assertEquals(UnitSystem.IMPERIAL, document.getUnitSystem());
    }

    @Test
    void aNewChangeEndsRedo() {
        changeOffset(5);
        commands.undo();
        changeOffset(7);
        commands.redo();
        assertEquals(7.0, document.getSync().offsetSeconds());
    }

    private void changeOffset(double seconds) {
        commands.execute(new ChangePropertyCommand<>(
                document::setSync, document.getSync(), document.getSync().matching(seconds, 0)));
    }
}

package com.nikipo.widgetoverlay.overlay.widget;

import java.io.IOException;

/** Where downloaded widgets are kept. All methods are slow and must not be used on the JavaFX thread. */
public interface WidgetStore {

    /** Reads the saved widgets again, so that they can be used. */
    void load();

    /** Whether this app can use the widget and does not have it in this or a newer version. */
    boolean wants(String id, int version, int format);

    /**
     * Checks a widget file and saves it. A widget that was saved before stays as it was if this fails.
     *
     * @throws IllegalArgumentException if the file is not a correct widget with this id and version
     */
    void save(String id, int version, byte[] content) throws IOException;
}

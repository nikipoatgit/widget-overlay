package com.nikipo.ardupilotoverlay.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

/** The version of the app. It is set in build.gradle.kts and nowhere else. */
public final class AppVersion {

    public static final String CURRENT = read();

    private AppVersion() {
    }

    private static String read() {
        try (InputStream file = AppVersion.class.getResourceAsStream("/version.properties")) {
            Properties properties = new Properties();
            properties.load(file);
            return properties.getProperty("version");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

package com.nikipo.ardupilotoverlay;

import com.nikipo.ardupilotoverlay.export.VaapiDevice;
import com.nikipo.ardupilotoverlay.media.FFmpegLog;
import com.nikipo.ardupilotoverlay.ui.MainApplication;
import com.nikipo.ardupilotoverlay.util.AppVersion;
import javafx.application.Application;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

public final class Main {

    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    private static String lastUnexpected;

    private Main() {
    }

    public static void main(String[] args) {
        logger.info("Version {} on {} {} ({}), Java {}", AppVersion.CURRENT, System.getProperty("os.name"),
                System.getProperty("os.version"), System.getProperty("os.arch"), System.getProperty("java.version"));
        // An installed app has no console, so everything that would be printed there goes to the log.
        Thread.setDefaultUncaughtExceptionHandler(Main::logUnexpected);
        VaapiDevice.loadSystemLibrary();
        FFmpegLog.start();
        Application.launch(MainApplication.class, args);
    }

    /** An error while drawing comes back with every picture, so the same one is only logged once in a row. */
    private static synchronized void logUnexpected(Thread thread, Throwable error) {
        String description = error + Arrays.toString(error.getStackTrace());
        if (!description.equals(lastUnexpected)) {
            lastUnexpected = description;
            logger.error("Unexpected error in {}", thread.getName(), error);
        }
    }
}

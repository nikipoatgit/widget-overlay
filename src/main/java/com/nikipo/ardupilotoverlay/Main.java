package com.nikipo.ardupilotoverlay;

import com.nikipo.ardupilotoverlay.export.VaapiDevice;
import com.nikipo.ardupilotoverlay.ui.MainApplication;
import com.nikipo.ardupilotoverlay.util.AppVersion;
import javafx.application.Application;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Main {

    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    private Main() {
    }

    public static void main(String[] args) {
        logger.info("Version {} on {} {}", AppVersion.CURRENT,
                System.getProperty("os.name"), System.getProperty("os.version"));
        // An installed app has no console, so unexpected errors would be lost.
        Thread.setDefaultUncaughtExceptionHandler(
                (thread, error) -> logger.error("Unexpected error in {}", thread.getName(), error));
        VaapiDevice.loadSystemLibrary();
        Application.launch(MainApplication.class, args);
    }
}

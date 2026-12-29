package com.nikipo.widgetoverlay.ui;

import javafx.application.Application;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class MainApplication extends Application {

    private static final Logger logger = LoggerFactory.getLogger(MainApplication.class);

    @Override
    public void start(Stage stage) {

        FontLoader.loadFonts();

        try {
            MainWindow window = new MainWindow(stage);
            window.show();
            // The test of the installers waits for this line, see src/packaging/smoke-test.sh.
            logger.info("The window is open");
            window.lookForUpdates(getHostServices());

        } catch (IOException e) {
            logger.error("Failed to initialize main window.", e);
            System.exit(1);
        }

    }
}
